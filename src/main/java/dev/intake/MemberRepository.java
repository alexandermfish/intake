package dev.intake;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.repository.Repository;

interface MemberRepository extends Repository<Member, UUID> {
    Optional<Member> findByNormalisedLogin(String normalisedLogin);
}
