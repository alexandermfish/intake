package dev.intake;

import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyStore;
import java.util.List;

import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import com.nimbusds.jose.jwk.source.JWKSource;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.proc.SecurityContext;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.oauth2.server.authorization.client.InMemoryRegisteredClientRepository;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClient;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClientRepository;
import org.springframework.security.oauth2.server.authorization.settings.AuthorizationServerSettings;
import org.springframework.security.web.SecurityFilterChain;

import static org.springframework.security.config.Customizer.withDefaults;

@Configuration(proxyBeanMethods = false)
class IssuerConfiguration {
    @Bean
    AuthorizationServerSettings settings(@Value("${intake.issuer}") URI issuer) {
        if (!"https".equals(issuer.getScheme()) || issuer.getHost() == null
                || issuer.getUserInfo() != null || issuer.getQuery() != null
                || issuer.getFragment() != null || !"/auth".equals(issuer.getRawPath())) {
            throw new IllegalArgumentException("Expected an HTTPS issuer with path /auth");
        }
        return AuthorizationServerSettings.builder().issuer(issuer.toString()).build();
    }

    @Bean
    JWKSource<SecurityContext> signingKeys(@Value("${intake.keystore}") Path path,
            @Value("${intake.password}") char[] password) throws Exception {
        var store = KeyStore.getInstance("PKCS12");
        try (var input = Files.newInputStream(path)) {
            store.load(input, password);
        }
        var key = RSAKey.load(store, "signing", password);
        if (key == null || !key.isPrivate() || key.size() < 2048) {
            throw new IllegalStateException("Missing or invalid RSA signing key");
        }
        var signer = new RSAKey.Builder(key).keyIDFromThumbprint().build();
        return new ImmutableJWKSet<>(new JWKSet(signer));
    }

    @Bean
    RegisteredClientRepository clients(List<RegisteredClient> registrations) {
        if (!registrations.isEmpty()) {
            return new InMemoryRegisteredClientRepository(registrations);
        }
        return new RegisteredClientRepository() {
            public RegisteredClient findById(String id) { return null; }
            public RegisteredClient findByClientId(String id) { return null; }
            public void save(RegisteredClient client) { throw new UnsupportedOperationException(); }
        };
    }

    @Bean
    SecurityFilterChain security(HttpSecurity http) {
        return http.oauth2AuthorizationServer(server -> server.oidc(withDefaults()))
                .authorizeHttpRequests(auth -> auth
                        .dispatcherTypeMatchers(jakarta.servlet.DispatcherType.ERROR).permitAll()
                        .anyRequest().authenticated())
                .formLogin(withDefaults())
                .build();
    }
}
