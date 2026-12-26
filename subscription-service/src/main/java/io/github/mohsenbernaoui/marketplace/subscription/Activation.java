package io.github.mohsenbernaoui.marketplace.subscription;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import java.time.Instant;
import org.springframework.data.domain.Persistable;

@Entity
class Activation implements Persistable<String> {

    @Id
    private String paymentId;
    private String userId;
    @Enumerated(EnumType.STRING)
    @Column(columnDefinition = "varchar(20)")
    private Plan plan;
    @Column(name = "happened")
    private Instant at;

    protected Activation() {
    }

    Activation(String paymentId, String userId, Plan plan, Instant at) {
        this.paymentId = paymentId;
        this.userId = userId;
        this.plan = plan;
        this.at = at;
    }

    @Override
    public String getId() {
        return paymentId;
    }

    /** Always inserted, never merged: a second row for one payment must fail. */
    @Override
    public boolean isNew() {
        return true;
    }
}
