package io.github.mohsenbernaoui.marketplace.complaint;

import io.github.mohsenbernaoui.marketplace.common.CurrentUser;
import io.github.mohsenbernaoui.marketplace.common.Problem;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Version;
import java.time.Instant;

@Entity
class Complaint {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long orderId;
    private String authorId;
    private String authorName;
    private String subject;
    private String description;
    @Enumerated(EnumType.STRING)
    @Column(columnDefinition = "varchar(20)")
    private ComplaintStatus status;
    private String response;
    private Instant createdAt;
    private Instant updatedAt;
    @Version
    private long version;

    protected Complaint() {
    }

    Complaint(Long orderId, CurrentUser author, String subject, String description, Instant now) {
        this.orderId = orderId;
        this.authorId = author.id();
        this.authorName = author.name();
        this.subject = subject.strip();
        this.description = description.strip();
        this.status = ComplaintStatus.OPEN;
        this.createdAt = now;
        this.updatedAt = now;
    }

    /** An admin takes it on or closes it. A closed complaint stays closed, and closing needs an answer. */
    void handle(ComplaintStatus next, String answer, Instant now) {
        if (status.closed()) {
            throw Problem.conflict("This complaint is already closed.");
        }
        if (next == ComplaintStatus.OPEN) {
            throw Problem.badRequest("Choose in review, resolved or rejected.");
        }
        String text = answer == null || answer.isBlank() ? null : answer.strip();
        if (next.closed() && text == null) {
            throw Problem.badRequest("Write an answer before closing.");
        }
        status = next;
        response = text;
        updatedAt = now;
    }

    public Long getId() {
        return id;
    }

    public Long getOrderId() {
        return orderId;
    }

    public String getAuthorId() {
        return authorId;
    }

    public String getAuthorName() {
        return authorName;
    }

    public String getSubject() {
        return subject;
    }

    public String getDescription() {
        return description;
    }

    public ComplaintStatus getStatus() {
        return status;
    }

    public String getResponse() {
        return response;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
