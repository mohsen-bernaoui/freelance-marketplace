package io.github.mohsenbernaoui.marketplace.order;

import static io.github.mohsenbernaoui.marketplace.order.OrderStatus.AWAITING_PAYMENT;
import static io.github.mohsenbernaoui.marketplace.order.OrderStatus.CANCELLED;
import static io.github.mohsenbernaoui.marketplace.order.OrderStatus.COMPLETED;
import static io.github.mohsenbernaoui.marketplace.order.OrderStatus.DELIVERED;
import static io.github.mohsenbernaoui.marketplace.order.OrderStatus.IN_PROGRESS;
import static io.github.mohsenbernaoui.marketplace.order.OrderStatus.PAID;

import java.util.Arrays;
import java.util.List;
import java.util.Set;

/** The whole order lifecycle: who may do what, from where, and where it leads. */
enum OrderAction {
    PAY(Party.PAYMENTS, IN(AWAITING_PAYMENT), PAID, false),
    ACCEPT(Party.SELLER, IN(PAID), IN_PROGRESS, false),
    DECLINE(Party.SELLER, IN(PAID), CANCELLED, false),
    CANCEL(Party.BUYER, IN(AWAITING_PAYMENT, PAID), CANCELLED, false),
    DELIVER(Party.SELLER, IN(IN_PROGRESS), DELIVERED, true),
    REVISE(Party.BUYER, IN(DELIVERED), IN_PROGRESS, true),
    COMPLETE(Party.BUYER, IN(DELIVERED), COMPLETED, false);

    enum Party {
        BUYER, SELLER, PAYMENTS
    }

    final Party by;
    final Set<OrderStatus> from;
    final OrderStatus to;
    final boolean needsNote;

    OrderAction(Party by, Set<OrderStatus> from, OrderStatus to, boolean needsNote) {
        this.by = by;
        this.from = from;
        this.to = to;
        this.needsNote = needsNote;
    }

    static List<OrderAction> openTo(Party party, OrderStatus status) {
        return Arrays.stream(values())
                .filter(action -> action.by == party && action.from.contains(status))
                .toList();
    }

    private static Set<OrderStatus> IN(OrderStatus... statuses) {
        return Set.of(statuses);
    }
}
