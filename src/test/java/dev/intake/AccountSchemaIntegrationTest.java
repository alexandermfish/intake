package dev.intake;

import java.util.UUID;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
class AccountSchemaIntegrationTest extends IssuerTest {
    @Autowired JdbcTemplate jdbc;
    @Autowired Flyway flyway;

    private void insertAccount(UUID id, String email) {
        jdbc.update("""
                INSERT INTO account (id, email, display_name, status, created_at)
                VALUES (?, ?, 'Test member', 'ACTIVE', now())
                """, id, email);
    }

    @Test
    void rerunningMigrationsPreservesAccountAndCredential() {
        UUID id = UUID.randomUUID();
        insertAccount(id, id + "@example.com");
        try {
            jdbc.update("""
                    INSERT INTO credential (account_id, password_hash, changed_at)
                    VALUES (?, 'test-hash', now())
                    """, id);
            String query = """
                    SELECT a.*, c.* FROM account a
                    JOIN credential c ON c.account_id = a.id
                    WHERE a.id = ?
                    """;
            var before = jdbc.queryForMap(query, id);

            assertThat(flyway.migrate().migrationsExecuted).isZero();
            assertThat(jdbc.queryForMap(query, id)).isEqualTo(before);
        } finally {
            jdbc.update("DELETE FROM credential WHERE account_id = ?", id);
            jdbc.update("DELETE FROM account WHERE id = ?", id);
        }
    }

    @Test
    @Transactional
    void rejectsUsernameWithoutEmailDomain() {
        assertThatThrownBy(() -> insertAccount(UUID.randomUUID(), "member"))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @Transactional
    void rejectsDuplicateEmail() {
        insertAccount(UUID.randomUUID(), "member@example.com");
        assertThatThrownBy(() -> insertAccount(UUID.randomUUID(), "member@example.com"))
                .isInstanceOf(DuplicateKeyException.class);
    }

    @Test
    @Transactional
    void rejectsOrphanCredential() {
        assertThatThrownBy(() -> jdbc.update("""
                INSERT INTO credential (account_id, password_hash, changed_at)
                VALUES (?, 'test-hash', now())
                """, UUID.randomUUID()))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
