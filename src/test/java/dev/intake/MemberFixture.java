package dev.intake;

import java.sql.Timestamp;
import java.time.Clock;
import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;

record MemberFixture(UUID id, String email, String password) {
    static MemberFixture create(JdbcTemplate jdbc, PasswordEncoder encoder, Clock clock) {
        var member = new MemberFixture(UUID.randomUUID(), "TestMember@example.com", UUID.randomUUID().toString());
        var now = Timestamp.from(clock.instant());
        jdbc.update("""
                INSERT INTO account (id, email, display_name, status, created_at)
                VALUES (?, ?, 'Test member', 'ACTIVE', ?)
                """, member.id(), MemberService.normaliseEmail(member.email()), now);
        jdbc.update("""
                INSERT INTO credential (account_id, password_hash, changed_at) VALUES (?, ?, ?)
                """, member.id(), encoder.encode(member.password()), now);
        return member;
    }

    @Override
    public String toString() {
        return "MemberFixture[" + id + "]";
    }
}
