package io.github.mohsenbernaoui.marketplace.listing;

import io.github.mohsenbernaoui.marketplace.common.Services;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;

@Component
class CategoryClient {

    private final Services services;

    CategoryClient(Services services) {
        this.services = services;
    }

    boolean exists(Long id) {
        try {
            services.asCaller("category-service").get().uri("/categories/{id}", id).retrieve().toBodilessEntity();
            return true;
        } catch (HttpClientErrorException.NotFound missing) {
            return false;
        }
    }
}
