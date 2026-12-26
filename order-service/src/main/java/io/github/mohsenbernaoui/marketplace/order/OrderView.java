package io.github.mohsenbernaoui.marketplace.order;

import io.github.mohsenbernaoui.marketplace.common.CurrentUser;
import java.time.Instant;
import java.util.List;

/**
 * @param actions what the person asking may do next, so the screen never has to repeat the rules
 */
record OrderView(Long id, Long listingId, String listingTitle, String sellerId, String sellerName, String buyerId,
        String buyerName, int priceCents, int deliveryDays, String brief, OrderStatus status, boolean refundPending,
        Instant createdAt, Instant dueAt, List<OrderEvent> events, List<OrderAction> actions) {

    static OrderView of(Order order, CurrentUser viewer) {
        OrderAction.Party party = order.partyOf(viewer);
        List<OrderAction> actions = party == null ? List.of() : OrderAction.openTo(party, order.status());
        return new OrderView(order.id(), order.listingId(), order.listingTitle(), order.sellerId(),
                order.sellerName(), order.buyerId(), order.buyerName(), order.priceCents(), order.deliveryDays(),
                order.brief(), order.status(), order.refundPending(), order.createdAt(), order.dueAt(),
                order.events(), actions);
    }
}
