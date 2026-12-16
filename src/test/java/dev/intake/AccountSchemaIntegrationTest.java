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
class AccountSchemaIntegrationTest {
    @Autowired JdbcTemplate jdbc;
    @Autowired Flyway flyway;

    private void insertAccount(UUID id, String login) {
        jdbc.update("""
                INSERT INTO account (id, normalised_login, display_name, status, created_at)
                VALUES (?, ?, 'Test member', 'ACTIVE', now())
                """, id, login);
    }

    @Test
    void migrationsPreserveExistingAccount() {
        UUID id = UUID.randomUUID();
        insertAccount(id, id.toString());
        try {
            assertThat(flyway.migrate().migrationsExecuted).isZero();
            assertThat(jdbc.queryForObject("SELECT id FROM account WHERE id = ?", UUID.class, id))
                    .isEqualTo(id);
        } finally {
            jdbc.update("DELETE FROM account WHERE id = ?", id);
        }
    }

    @Test
    @Transactional
    void rejectsDuplicateLogin() {
        insertAccount(UUID.randomUUID(), "member");
        assertThatThrownBy(() -> insertAccount(UUID.randomUUID(), "member"))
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
