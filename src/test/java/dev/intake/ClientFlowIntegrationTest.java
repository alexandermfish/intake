package dev.intake;

import java.net.CookieManager;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Instant;
import java.util.UUID;

import com.nimbusds.jose.jwk.source.JWKSource;
import com.nimbusds.jose.proc.SecurityContext;
import dev.fixture.BrowserClient.Registration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.client.oidc.authentication.OidcIdTokenDecoderFactory;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.web.util.UriComponentsBuilder;

import static org.assertj.core.api.Assertions.*;
import static dev.intake.TestClients.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.DEFINED_PORT)
@Import(TestClients.class)
@DirtiesContext
class ClientFlowIntegrationTest extends IssuerTest {
    @Autowired JWKSource<SecurityContext> keys;

    @Test
    void confidentialClientsValidateRequestsAndAudience() throws Exception {
        try (var web = start(WEB); var qm = start(QM)) {
            checkRedirects(WEB);
            checkRedirects(QM);
            var now = Instant.now();
            var claims = JwtClaimsSet.builder().issuer(ISSUER).subject(UUID.randomUUID().toString())
                    .audience(java.util.List.of(WEB.id())).issuedAt(now).expiresAt(now.plusSeconds(300)).build();
            var token = new NimbusJwtEncoder(keys).encode(JwtEncoderParameters.from(claims)).getTokenValue();
            assertThat(decoder(web, WEB).decode(token).getSubject()).isEqualTo(claims.getSubject());
            assertThatThrownBy(() -> decoder(qm, QM).decode(token)).isInstanceOf(JwtValidationException.class);
        }
    }

    private JwtDecoder decoder(ApplicationContext context, Registration app) {
        var client = context.getBean(ClientRegistrationRepository.class).findByRegistrationId(app.id());
        return new OidcIdTokenDecoderFactory().createDecoder(client);
    }

    private void checkRedirects(Registration app) throws Exception {
        try (var http = HttpClient.newBuilder().cookieHandler(new CookieManager()).build()) {
            var response = get(http, app.origin() + "/oauth2/authorization/" + app.id());
            assertThat(response.statusCode()).isEqualTo(302);
            var location = response.headers().firstValue("Location").orElseThrow();
            assertThat(location).startsWith(ISSUER + "/oauth2/authorize?");
            var request = UriComponentsBuilder.fromUriString(location);
            var params = request.build(true).getQueryParams();
            for (var name : new String[]{"state", "nonce", "code_challenge"}) {
                assertThat(params.getFirst(name)).isNotBlank();
            }
            assertThat(params.getFirst("code_challenge_method")).isEqualTo("S256");
            assertThat(get(http, location).headers().firstValue("Location").orElse(""))
                    .startsWith(ISSUER + "/login");
            var plain = request.cloneBuilder().replaceQueryParam("code_challenge_method", "plain")
                    .build(true).toUriString();
            assertThat(get(http, plain).headers().firstValue("Location").orElse(""))
                    .contains("error=invalid_request");
            var wrongUri = request.cloneBuilder().replaceQueryParam("redirect_uri", "https://wrong.example/")
                    .build(true).toUriString();
            assertThat(get(http, wrongUri).statusCode()).isEqualTo(400);
            var noPkce = request.replaceQueryParam("code_challenge").replaceQueryParam("code_challenge_method")
                    .build(true).toUriString();
            assertThat(get(http, noPkce).headers().firstValue("Location").orElse(""))
                    .contains("error=invalid_request");
            var badState = get(http, app.callback() + "?code=test&state=wrong");
            assertThat(badState.headers().firstValue("Location").orElse("")).contains("error");
            assertThat(get(http, app.origin() + "/whoami").statusCode()).isEqualTo(302);
        }
    }

    private HttpResponse<Void> get(HttpClient http, String url) throws Exception {
        return http.send(HttpRequest.newBuilder(URI.create(url)).header("Accept", "text/html").build(),
                HttpResponse.BodyHandlers.discarding());
    }
}
