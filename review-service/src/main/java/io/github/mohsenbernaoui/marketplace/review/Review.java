package io.github.mohsenbernaoui.marketplace.review;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import java.time.Instant;

@Entity
class Review {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long orderId;
    private Long listingId;
    private String authorId;
    private String authorName;
    private int rating;
    private String comment;
    private Instant createdAt;

    protected Review() {
    }

    Review(Long orderId, Long listingId, String authorId, String authorName, int rating, String comment,
            Instant createdAt) {
        this.orderId = orderId;
        this.listingId = listingId;
        this.authorId = authorId;
        this.authorName = authorName;
        this.rating = rating;
        this.comment = comment.strip();
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public Long getOrderId() {
        return orderId;
    }

    public Long getListingId() {
        return listingId;
    }

    public String getAuthorId() {
        return authorId;
    }

    public String getAuthorName() {
        return authorName;
    }

    public int getRating() {
        return rating;
    }

    public String getComment() {
        return comment;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
