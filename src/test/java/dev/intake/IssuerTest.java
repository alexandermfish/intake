package dev.intake;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@ActiveProfiles("test")
abstract class IssuerTest {
    static final String ISSUER = "https://localhost:9443/auth";
    static final String PASSWORD = UUID.randomUUID().toString();
    static final Path TLS = generate("localhost");
    static final Path SIGNING = generate("signing");

    static {
        try {
            var trust = java.security.KeyStore.getInstance("PKCS12");
            trust.load(null, null);
            var tls = java.security.KeyStore.getInstance(TLS.toFile(), PASSWORD.toCharArray());
            trust.setCertificateEntry("localhost", tls.getCertificate("localhost"));
            Path path = TLS.resolveSibling("trust.p12");
            path.toFile().deleteOnExit();
            try (var out = Files.newOutputStream(path)) {
                trust.store(out, PASSWORD.toCharArray());
            }
            System.setProperty("javax.net.ssl.trustStore", path.toString());
        } catch (Exception e) {
            throw new ExceptionInInitializerError(e);
        }
        System.setProperty("javax.net.ssl.trustStorePassword", PASSWORD);
    }

    private static Path generate(String alias) {
        try {
            Path path = Files.createTempDirectory("intake-").resolve(alias + ".p12");
            path.getParent().toFile().deleteOnExit();
            path.toFile().deleteOnExit();
            var command = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "keytool").toString(),
                    "-genkeypair", "-keyalg", "RSA", "-alias", alias, "-storetype", "PKCS12",
                    "-keystore", path.toString(), "-storepass:env", "TEST_PASSWORD",
                    "-dname", "CN=localhost", "-ext", "SAN=dns:localhost");
            command.environment().put("TEST_PASSWORD", PASSWORD);
            if (command.inheritIO().start().waitFor() != 0) throw new IllegalStateException("keytool failed");
            return path;
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    @DynamicPropertySource
    static void configure(DynamicPropertyRegistry properties) {
        properties.add("intake.issuer", () -> ISSUER);
        properties.add("intake.keystore", SIGNING::toString);
        properties.add("intake.password", () -> PASSWORD);
        properties.add("server.port", () -> 9443);
        properties.add("server.address", () -> "127.0.0.1");
        properties.add("server.ssl.key-store", () -> TLS.toUri().toString());
        properties.add("server.ssl.key-store-password", () -> PASSWORD);
    }
}
