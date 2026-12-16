package dev.intake;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.SecondaryTable;
import jakarta.persistence.Table;

@Entity
@Table(name = "account")
@SecondaryTable(name = "credential", pkJoinColumns = @PrimaryKeyJoinColumn(name = "account_id"))
class Member {
    enum Status { ACTIVE, DISABLED }

    @Id
    private UUID id;
    private String normalisedLogin;
    private String displayName;

    @Enumerated(EnumType.STRING)
    private Status status;
    private Instant createdAt;
    private Instant disabledAt;

    @Column(table = "credential")
    private String passwordHash;

    @Column(table = "credential")
    private Instant changedAt;

    protected Member() {}

    UUID id() {
        return id;
    }

    Status status() {
        return status;
    }

    String passwordHash() {
        return passwordHash;
    }
}
