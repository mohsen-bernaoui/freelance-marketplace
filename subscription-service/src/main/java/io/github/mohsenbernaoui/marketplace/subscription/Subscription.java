package io.github.mohsenbernaoui.marketplace.subscription;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Version;
import java.time.Instant;
import java.time.ZoneOffset;

@Entity
class Subscription {

    @Id
    private String userId;
    @Enumerated(EnumType.STRING)
    @Column(columnDefinition = "varchar(20)")
    private Plan plan;
    private Instant expiresAt;
    @Version
    private Long version;

    protected Subscription() {
    }

    Subscription(String userId) {
        this.userId = userId;
    }

    /** New time is added after whatever is left, so renewing early loses nothing. */
    void extend(Plan bought, Instant now) {
        Instant from = activeAt(now) ? expiresAt : now;
        this.plan = bought;
        this.expiresAt = from.atZone(ZoneOffset.UTC).plusMonths(bought.months).toInstant();
    }

    boolean activeAt(Instant now) {
        return expiresAt != null && expiresAt.isAfter(now);
    }

    String userId() {
        return userId;
    }

    Plan plan() {
        return plan;
    }

    Instant expiresAt() {
        return expiresAt;
    }
}
