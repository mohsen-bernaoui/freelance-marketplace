package io.github.mohsenbernaoui.marketplace.complaint;

import io.github.mohsenbernaoui.marketplace.common.Problem;
import io.github.mohsenbernaoui.marketplace.common.Services;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;

@Component
class OrderClient {

    record Order(Long id, String buyerId, String sellerId) {
    }

    private final Services services;

    OrderClient(Services services) {
        this.services = services;
    }

    /** Asked with the caller's token: the order service answers only for the two parties and admins. */
    Order get(Long id) {
        try {
            return services.asCaller("order-service").get().uri("/orders/{id}", id).retrieve().body(Order.class);
        } catch (HttpClientErrorException.NotFound missing) {
            throw Problem.notFound("Order");
        }
    }
}
