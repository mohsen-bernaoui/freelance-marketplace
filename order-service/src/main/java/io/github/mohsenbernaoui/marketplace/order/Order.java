package io.github.mohsenbernaoui.marketplace.order;

import io.github.mohsenbernaoui.marketplace.common.CurrentUser;
import io.github.mohsenbernaoui.marketplace.common.Problem;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/** One purchase of one listing. The title and price are copied, so later edits do not rewrite history. */
@Entity(name = "PurchaseOrder")
@Table(name = "orders")
class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long listingId;
    private String listingTitle;
    private String sellerId;
    private String sellerName;
    private String buyerId;
    private String buyerName;
    private int priceCents;
    private int deliveryDays;
    private String brief;
    @Enumerated(EnumType.STRING)
    @Column(columnDefinition = "varchar(20)")
    private OrderStatus status;
    private String paymentId;
    private boolean refundPending;
    private Instant createdAt;
    private Instant dueAt;
    @Version
    private long version;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "order_event", joinColumns = @JoinColumn(name = "order_id"))
    @OrderBy("at")
    private List<OrderEvent> events = new ArrayList<>();

    protected Order() {
    }

    Order(ListingClient.Listing listing, CurrentUser buyer, String brief, Instant now) {
        this.listingId = listing.id();
        this.listingTitle = listing.title();
        this.sellerId = listing.sellerId();
        this.sellerName = listing.sellerName();
        this.buyerId = buyer.id();
        this.buyerName = buyer.name();
        this.priceCents = listing.priceCents();
        this.deliveryDays = listing.deliveryDays();
        this.brief = brief.strip();
        this.status = OrderStatus.AWAITING_PAYMENT;
        this.createdAt = now;
        events.add(new OrderEvent(status, buyer.name(), null, now));
    }

    /** The only way an order changes state. */
    void apply(OrderAction action, String actor, String note, Instant now) {
        if (!action.from.contains(status)) {
            throw Problem.conflict("This order is " + status.name().toLowerCase().replace('_', ' ')
                    + ", so that is no longer possible.");
        }
        String text = note == null || note.isBlank() ? null : note.strip();
        if (action.needsNote && text == null) {
            throw Problem.badRequest("Add a short note for the other person.");
        }
        if (action.to == OrderStatus.CANCELLED && status == OrderStatus.PAID) {
            refundPending = true;
        }
        if (action == OrderAction.ACCEPT) {
            dueAt = now.plus(deliveryDays, ChronoUnit.DAYS);
        }
        status = action.to;
        events.add(new OrderEvent(status, actor, text, now));
    }

    /** Which side of the order this person is on; strangers are on neither. */
    OrderAction.Party partyOf(CurrentUser user) {
        if (user.is(buyerId)) {
            return OrderAction.Party.BUYER;
        }
        return user.is(sellerId) ? OrderAction.Party.SELLER : null;
    }

    void paidWith(String paymentId) {
        this.paymentId = paymentId;
    }

    void refunded() {
        this.refundPending = false;
    }

    Long id() {
        return id;
    }

    Long listingId() {
        return listingId;
    }

    String listingTitle() {
        return listingTitle;
    }

    String sellerId() {
        return sellerId;
    }

    String sellerName() {
        return sellerName;
    }

    String buyerId() {
        return buyerId;
    }

    String buyerName() {
        return buyerName;
    }

    int priceCents() {
        return priceCents;
    }

    int deliveryDays() {
        return deliveryDays;
    }

    String brief() {
        return brief;
    }

    OrderStatus status() {
        return status;
    }

    String paymentId() {
        return paymentId;
    }

    boolean refundPending() {
        return refundPending;
    }

    Instant createdAt() {
        return createdAt;
    }

    Instant dueAt() {
        return dueAt;
    }

    List<OrderEvent> events() {
        return List.copyOf(events);
    }
}
