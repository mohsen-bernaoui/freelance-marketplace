package io.github.mohsenbernaoui.marketplace.order;

import io.github.mohsenbernaoui.marketplace.common.CurrentUser;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Entity
@Table(name = "order_message")
class Message {

    /** A message as one reader sees it. The sender's account id stays on the server. */
    record View(Long id, String senderName, boolean mine, String body, Instant sentAt) {
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long orderId;
    private String senderId;
    private String senderName;
    private String body;
    private Instant sentAt;

    protected Message() {
    }

    Message(Long orderId, CurrentUser sender, String body, Instant now) {
        this.orderId = orderId;
        this.senderId = sender.id();
        this.senderName = sender.name();
        this.body = body.strip();
        this.sentAt = now.truncatedTo(ChronoUnit.MICROS);
    }

    View viewedBy(CurrentUser reader) {
        return new View(id, senderName, reader.is(senderId), body, sentAt);
    }
}
