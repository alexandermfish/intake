package dev.intake;

import java.util.Locale;

import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
class MemberService implements UserDetailsService {
    private final MemberRepository members;

    MemberService(MemberRepository members) {
        this.members = members;
    }

    static String normaliseLogin(String login) {
        return login.strip().toLowerCase(Locale.ROOT);
    }

    @Override
    public UserDetails loadUserByUsername(String login) {
        var member = members.findByNormalisedLogin(normaliseLogin(login))
                .filter(account -> account.passwordHash() != null)
                .orElseThrow(() -> new UsernameNotFoundException("Member not found"));
        return User.withUsername(member.id().toString())
                .password(member.passwordHash())
                .disabled(member.status() != Member.Status.ACTIVE)
                .build();
    }
}
