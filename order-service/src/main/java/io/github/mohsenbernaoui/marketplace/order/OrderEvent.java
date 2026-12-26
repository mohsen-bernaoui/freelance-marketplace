package io.github.mohsenbernaoui.marketplace.order;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import java.time.Instant;

@Embeddable
record OrderEvent(
        @Enumerated(EnumType.STRING) @Column(columnDefinition = "varchar(20)") OrderStatus status,
        String actor,
        String note,
        @Column(name = "happened") Instant at) {
}
