package io.github.mohsenbernaoui.marketplace.listing;

import io.github.mohsenbernaoui.marketplace.common.Services;
import java.util.Collection;
import java.util.Set;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;

@Component
class SubscriptionClient {

    private final Services services;

    SubscriptionClient(Services services) {
        this.services = services;
    }

    /** Which of these sellers have a running Pro plan. */
    Set<String> proAmong(Collection<String> userIds) {
        if (userIds.isEmpty()) {
            return Set.of();
        }
        Set<String> pro = services.asCaller("subscription-service").get()
                .uri(uri -> uri.path("/subscriptions/pro").queryParam("userIds", userIds.toArray()).build())
                .retrieve().body(new ParameterizedTypeReference<Set<String>>() {
                });
        return pro == null ? Set.of() : pro;
    }
}
