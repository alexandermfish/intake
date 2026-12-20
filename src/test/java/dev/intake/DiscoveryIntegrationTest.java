package dev.intake;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.file.NoSuchFileException;

import com.nimbusds.jose.jwk.JWKSet;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClientRepository;
import org.springframework.test.annotation.DirtiesContext;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.DEFINED_PORT)
@DirtiesContext
class DiscoveryIntegrationTest extends IssuerTest {
    @Autowired RegisteredClientRepository clients;
    private final HttpClient http = HttpClient.newHttpClient();

    @Test
    void discoveryIsPinnedAndPublishesOnlyPublicKeys() throws Exception {
        var request = HttpRequest.newBuilder(URI.create(ISSUER + "/.well-known/openid-configuration"))
                .header("X-Forwarded-Host", "wrong.example").build();
        var response = http.send(request, BodyHandlers.ofString());
        assertThat(response.statusCode()).isEqualTo(200);
        var metadata = new JsonMapper().readTree(response.body());
        assertThat(metadata.get("issuer").asString()).isEqualTo(ISSUER);
        for (String name : new String[]{"authorization_endpoint", "token_endpoint", "jwks_uri",
                "end_session_endpoint", "revocation_endpoint"}) {
            assertThat(metadata.get(name).asString()).startsWith(ISSUER + "/").doesNotContain("/auth/auth/");
        }
        var keys = HttpRequest.newBuilder(URI.create(metadata.get("jwks_uri").asString())).build();
        var jwks = JWKSet.parse(http.send(keys, BodyHandlers.ofString()).body());
        assertThat(jwks.getKeys()).singleElement().satisfies(key -> {
            assertThat(key.isPrivate()).isFalse();
            assertThat(key.getKeyID()).isEqualTo(key.computeThumbprint().toString());
        });
    }

    @Test
    void noDefaultClientsOrSigningFallback() {
        assertThat(clients.findByClientId("viceroy-web")).isNull();
        assertThat(clients.findByClientId("qm-admin")).isNull();
        new ApplicationContextRunner().withUserConfiguration(IssuerConfiguration.class)
                .withPropertyValues("intake.issuer=" + ISSUER, "intake.password=" + PASSWORD,
                        "intake.keystore=" + SIGNING.resolveSibling("missing.p12"))
                .run(context -> assertThat(context.getStartupFailure()).hasRootCauseInstanceOf(NoSuchFileException.class));
    }

    @Test
    void loginRequiresCsrf() throws Exception {
        var post = HttpRequest.newBuilder(URI.create(ISSUER + "/login"))
                .POST(HttpRequest.BodyPublishers.noBody()).build();
        assertThat(http.send(post, BodyHandlers.discarding()).statusCode()).isEqualTo(403);
    }
}
