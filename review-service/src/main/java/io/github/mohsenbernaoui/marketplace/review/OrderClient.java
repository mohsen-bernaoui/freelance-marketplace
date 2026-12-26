package io.github.mohsenbernaoui.marketplace.review;

import io.github.mohsenbernaoui.marketplace.common.Problem;
import io.github.mohsenbernaoui.marketplace.common.Services;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;

@Component
class OrderClient {

    record Order(Long id, Long listingId, String buyerId, String status) {
    }

    private final Services services;

    OrderClient(Services services) {
        this.services = services;
    }

    /** Asked with the caller's token, so the order service decides whether they may see it. */
    Order get(Long id) {
        try {
            return services.asCaller("order-service").get().uri("/orders/{id}", id).retrieve().body(Order.class);
        } catch (HttpClientErrorException.NotFound missing) {
            throw Problem.notFound("Order");
        }
    }
}
