package io.github.mohsenbernaoui.marketplace.order;

import io.github.mohsenbernaoui.marketplace.common.Problem;
import io.github.mohsenbernaoui.marketplace.common.Services;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;

@Component
class ListingClient {

    record Listing(Long id, String sellerId, String sellerName, String title, int priceCents, int deliveryDays,
            boolean active) {
    }

    private final Services services;

    ListingClient(Services services) {
        this.services = services;
    }

    Listing get(Long id) {
        try {
            return services.asCaller("listing-service").get().uri("/listings/{id}", id)
                    .retrieve().body(Listing.class);
        } catch (HttpClientErrorException.NotFound missing) {
            throw Problem.notFound("Listing");
        }
    }
}
