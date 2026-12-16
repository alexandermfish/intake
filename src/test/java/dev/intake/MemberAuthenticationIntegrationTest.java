package dev.intake;

import java.time.Clock;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
class MemberAuthenticationIntegrationTest {
    @Autowired JdbcTemplate jdbc;
    @Autowired DaoAuthenticationProvider provider;
    @Autowired PasswordEncoder encoder;
    @Autowired Clock clock;

    private String signIn(String login, String password) {
        var request = UsernamePasswordAuthenticationToken.unauthenticated(login, password);
        return provider.authenticate(request).getName();
    }

    @Test
    void startupDoesNotSeedAccounts() {
        assertThat(jdbc.queryForObject("SELECT count(*) FROM account", Long.class)).isZero();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM credential", Long.class)).isZero();
    }

    @Test
    void normalisedLoginResolvesToStableSubject() {
        var member = MemberFixture.create(jdbc, encoder, clock);
        String hash = jdbc.queryForObject("SELECT password_hash FROM credential WHERE account_id = ?",
                String.class, member.id());
        assertThat(hash).isNotEqualTo(member.password());
        assertThat(encoder.matches(member.password(), hash)).isTrue();
        assertThat(signIn("  TESTmember  ", member.password())).isEqualTo(member.id().toString());
        assertThat(signIn(member.login(), member.password())).isEqualTo(member.id().toString());
    }

    @Test
    void rejectsAccountWithoutCredential() {
        var member = MemberFixture.create(jdbc, encoder, clock);
        jdbc.update("DELETE FROM credential WHERE account_id = ?", member.id());
        assertThatThrownBy(() -> signIn(member.login(), member.password()))
                .isInstanceOf(BadCredentialsException.class);
    }

    @Test
    void rejectsInvalidCredentials() {
        var member = MemberFixture.create(jdbc, encoder, clock);
        assertThatThrownBy(() -> signIn("unknown", member.password()))
                .isInstanceOf(BadCredentialsException.class);
        assertThatThrownBy(() -> signIn(member.login(), "wrong"))
                .isInstanceOf(BadCredentialsException.class);

    }

    @Test
    void rejectsDisabledMembers() {
        var member = MemberFixture.create(jdbc, encoder, clock);
        jdbc.update("UPDATE account SET status = 'DISABLED', disabled_at = now() WHERE id = ?", member.id());
        assertThatThrownBy(() -> signIn(member.login(), member.password()))
                .isInstanceOf(DisabledException.class);
    }
}
