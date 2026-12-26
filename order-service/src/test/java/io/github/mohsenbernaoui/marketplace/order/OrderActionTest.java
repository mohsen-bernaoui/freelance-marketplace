package io.github.mohsenbernaoui.marketplace.order;

import static io.github.mohsenbernaoui.marketplace.order.OrderAction.Party.BUYER;
import static io.github.mohsenbernaoui.marketplace.order.OrderAction.Party.SELLER;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class OrderActionTest {

    @Test
    void eachSideSeesOnlyItsOwnMoves() {
        assertThat(OrderAction.openTo(BUYER, OrderStatus.AWAITING_PAYMENT)).containsExactly(OrderAction.CANCEL);
        assertThat(OrderAction.openTo(SELLER, OrderStatus.AWAITING_PAYMENT)).isEmpty();
        assertThat(OrderAction.openTo(SELLER, OrderStatus.PAID))
                .containsExactly(OrderAction.ACCEPT, OrderAction.DECLINE);
        assertThat(OrderAction.openTo(BUYER, OrderStatus.IN_PROGRESS)).isEmpty();
        assertThat(OrderAction.openTo(BUYER, OrderStatus.DELIVERED))
                .containsExactly(OrderAction.REVISE, OrderAction.COMPLETE);
    }

    @Test
    void finishedOrdersStayFinished() {
        for (OrderAction.Party party : OrderAction.Party.values()) {
            assertThat(OrderAction.openTo(party, OrderStatus.COMPLETED)).isEmpty();
            assertThat(OrderAction.openTo(party, OrderStatus.CANCELLED)).isEmpty();
        }
    }
}
