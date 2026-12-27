package io.github.mohsenbernaoui.marketplace.order;

import io.github.mohsenbernaoui.marketplace.common.CurrentUser;
import io.github.mohsenbernaoui.marketplace.common.Problem;
import java.time.Clock;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);

    private final OrderRepository orders;
    private final MessageRepository messages;
    private final ListingClient listings;
    private final PaymentClient payments;
    private final TransactionTemplate transaction;
    private final Clock clock = Clock.systemUTC();

    OrderService(OrderRepository orders, MessageRepository messages, ListingClient listings, PaymentClient payments,
            TransactionTemplate transaction) {
        this.orders = orders;
        this.messages = messages;
        this.listings = listings;
        this.payments = payments;
        this.transaction = transaction;
    }

    OrderView place(CurrentUser buyer, Long listingId, String brief) {
        ListingClient.Listing listing = listings.get(listingId);
        if (!listing.active()) {
            throw Problem.conflict("This listing is no longer offered.");
        }
        if (buyer.is(listing.sellerId())) {
            throw Problem.forbidden("You cannot order your own listing.");
        }
        return OrderView.of(orders.save(new Order(listing, buyer, brief, clock.instant())), buyer);
    }

    List<OrderView> list(CurrentUser user, boolean selling) {
        List<Order> found = selling ? orders.findBySellerIdOrderByCreatedAtDesc(user.id())
                : orders.findByBuyerIdOrderByCreatedAtDesc(user.id());
        return found.stream().map(order -> OrderView.of(order, user)).toList();
    }

    OrderView find(Long id, CurrentUser viewer) {
        return OrderView.of(visible(id, viewer), viewer);
    }

    /** Admins read the thread to settle complaints. */
    List<Message.View> messages(Long id, CurrentUser viewer) {
        visible(id, viewer);
        return messages.findByOrderIdOrderById(id).stream().map(message -> message.viewedBy(viewer)).toList();
    }

    Message.View say(Long id, CurrentUser sender, String body) {
        if (visible(id, sender).partyOf(sender) == null) {
            throw Problem.forbidden("Only the buyer and the seller can write here.");
        }
        return messages.save(new Message(id, sender, body, clock.instant())).viewedBy(sender);
    }

    /** Only the two parties and admins learn that an order exists. */
    private Order visible(Long id, CurrentUser viewer) {
        return orders.findById(id)
                .filter(found -> found.partyOf(viewer) != null || viewer.admin())
                .orElseThrow(() -> Problem.notFound("Order"));
    }

    OrderView act(Long id, CurrentUser user, OrderAction action, String note) {
        transaction.executeWithoutResult(status -> {
            Order order = orders.findById(id)
                    .filter(found -> found.partyOf(user) != null)
                    .orElseThrow(() -> Problem.notFound("Order"));
            if (order.partyOf(user) != action.by) {
                throw Problem.forbidden("Only the " + action.by.name().toLowerCase() + " can do that.");
            }
            order.apply(action, user.name(), note, clock.instant());
        });
        // The change is committed first. If someone else changed the order meanwhile, nothing was refunded.
        orders.findById(id).filter(Order::refundPending).ifPresent(this::refund);
        return find(id, user);
    }

    /** Called by the payment service once money has arrived. Repeating the call changes nothing. */
    void markPaid(Long id, String paymentId) {
        transaction.executeWithoutResult(status -> {
            Order order = orders.findById(id).orElseThrow(() -> Problem.notFound("Order"));
            if (paymentId.equals(order.paymentId()) && order.status() != OrderStatus.CANCELLED) {
                return;
            }
            order.apply(OrderAction.PAY, "Payments", null, clock.instant());
            order.paidWith(paymentId);
        });
    }

    @Scheduled(fixedDelayString = "PT30S")
    void retryRefunds() {
        orders.findByRefundPendingTrue().forEach(this::refund);
    }

    private void refund(Order order) {
        try {
            payments.refund(order.id());
        } catch (RuntimeException failed) {
            log.warn("Refund for order {} failed and will be retried: {}", order.id(), failed.getMessage());
            return;
        }
        transaction.executeWithoutResult(status ->
                orders.findById(order.id()).ifPresent(Order::refunded));
    }
}
