package dev.intake;

import java.time.Duration;
import java.util.UUID;

import dev.fixture.BrowserClient;
import dev.fixture.BrowserClient.Registration;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClient;
import org.springframework.security.oauth2.server.authorization.settings.ClientSettings;
import org.springframework.security.oauth2.server.authorization.settings.TokenSettings;

@TestConfiguration(proxyBeanMethods = false)
class TestClients {
    static final Registration WEB = new Registration("viceroy-web", 9444, "account:read", UUID.randomUUID().toString());
    static final Registration QM = new Registration("qm-admin", 9445, "qm:admin", UUID.randomUUID().toString());

    @Bean
    RegisteredClient web(PasswordEncoder encoder) {
        return register(WEB, encoder);
    }

    @Bean
    RegisteredClient qm(PasswordEncoder encoder) {
        return register(QM, encoder);
    }

    private RegisteredClient register(Registration app, PasswordEncoder encoder) {
        return RegisteredClient.withId(app.id()).clientId(app.id())
                .clientSecret(encoder.encode(app.secret()))
                .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_BASIC)
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .redirectUri(app.callback())
                .scope("openid").scope("profile").scope(app.scope())
                .clientSettings(ClientSettings.builder().requireProofKey(true).build())
                .tokenSettings(TokenSettings.builder().accessTokenTimeToLive(Duration.ofMinutes(5)).build())
                .build();
    }

    static ConfigurableApplicationContext start(Registration app) {
        return new SpringApplicationBuilder(BrowserClient.class)
                .initializers(context -> {
                    context.getBeanFactory().registerSingleton("registration", app);
                    context.getBeanFactory().registerSingleton("issuerUrl", IssuerTest.ISSUER);
                })
                .properties("spring.config.name=browser-client", "server.address=127.0.0.1",
                        "server.port=" + app.port(), "server.ssl.key-store=" + IssuerTest.TLS.toUri(),
                        "server.ssl.key-store-password=" + IssuerTest.PASSWORD,
                        "server.servlet.session.cookie.name=" + app.id() + "-session",
                        "server.servlet.session.cookie.http-only=true", "server.servlet.session.cookie.secure=true",
                        "server.servlet.session.cookie.same-site=lax")
                .run();
    }
}
