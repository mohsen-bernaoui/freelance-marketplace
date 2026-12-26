package io.github.mohsenbernaoui.marketplace.category;

import io.github.mohsenbernaoui.marketplace.common.Services;
import org.springframework.stereotype.Component;

@Component
class ListingClient {

    private final Services services;

    ListingClient(Services services) {
        this.services = services;
    }

    long countInCategory(Long categoryId) {
        Long count = services.asCaller("listing-service").get()
                .uri("/listings/count?categoryId={id}", categoryId)
                .retrieve().body(Long.class);
        return count == null ? 0 : count;
    }
}
