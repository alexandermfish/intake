package dev.fixture;

import java.util.Map;
import java.util.UUID;

import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.client.registration.ClientRegistration.ClientSettings;
import org.springframework.security.oauth2.client.registration.ClientRegistrations;
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import static org.springframework.security.config.Customizer.withDefaults;

@RestController
@EnableAutoConfiguration(exclude = DataSourceAutoConfiguration.class)
public class BrowserClient {
    private final Registration registration;

    public record Registration(String id, int port, String scope, String secret) {
        public String origin() {
            return "https://localhost:" + port;
        }

        public String callback() {
            return origin() + "/login/oauth2/code/" + id;
        }
    }

    public BrowserClient(Registration registration) {
        this.registration = registration;
    }

    @Bean
    InMemoryClientRegistrationRepository registrations(String issuerUrl) {
        var client = ClientRegistrations.fromOidcIssuerLocation(issuerUrl)
                .registrationId(registration.id())
                .clientId(registration.id())
                .clientSecret(registration.secret())
                .redirectUri(registration.callback())
                .scope("openid", "profile", registration.scope())
                .clientSettings(ClientSettings.builder().requireProofKey(true).build())
                .build();
        return new InMemoryClientRegistrationRepository(client);
    }

    @Bean
    SecurityFilterChain security(HttpSecurity http) {
        return http.authorizeHttpRequests(auth -> auth.anyRequest().authenticated())
                .oauth2Login(withDefaults()).build();
    }

    @GetMapping("/whoami")
    Map<String, String> whoami(@AuthenticationPrincipal OidcUser user) {
        var token = user.getIdToken();
        return Map.of("iss", token.getIssuer().toString(), "sub", UUID.fromString(token.getSubject()).toString(),
                "clientId", registration.id());
    }
}
