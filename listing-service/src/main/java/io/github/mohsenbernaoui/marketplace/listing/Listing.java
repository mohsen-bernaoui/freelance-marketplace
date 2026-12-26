package io.github.mohsenbernaoui.marketplace.listing;

import io.github.mohsenbernaoui.marketplace.common.CurrentUser;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Version;
import java.time.Instant;

/** Something a freelancer offers at a fixed price. */
@Entity
class Listing {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String sellerId;
    private String sellerName;
    private Long categoryId;
    private String title;
    private String description;
    private int priceCents;
    private int deliveryDays;
    private boolean active;
    private Instant createdAt;
    @Version
    private long version;

    protected Listing() {
    }

    Listing(CurrentUser seller, ListingDraft draft, Instant now) {
        this.sellerId = seller.id();
        this.sellerName = seller.name();
        this.active = true;
        this.createdAt = now;
        edit(draft);
    }

    final void edit(ListingDraft draft) {
        this.categoryId = draft.categoryId();
        this.title = draft.title().strip();
        this.description = draft.description().strip();
        this.priceCents = draft.priceCents();
        this.deliveryDays = draft.deliveryDays();
    }

    boolean ownedBy(CurrentUser user) {
        return user != null && user.is(sellerId);
    }

    void setActive(boolean active) {
        this.active = active;
    }

    Long id() {
        return id;
    }

    String sellerId() {
        return sellerId;
    }

    String sellerName() {
        return sellerName;
    }

    Long categoryId() {
        return categoryId;
    }

    String title() {
        return title;
    }

    String description() {
        return description;
    }

    int priceCents() {
        return priceCents;
    }

    int deliveryDays() {
        return deliveryDays;
    }

    boolean active() {
        return active;
    }

    Instant createdAt() {
        return createdAt;
    }
}
