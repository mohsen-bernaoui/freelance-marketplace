package io.github.mohsenbernaoui.marketplace.listing;

import java.time.Instant;

record ListingView(Long id, String sellerId, String sellerName, boolean sellerPro, Long categoryId, String title,
        String description, int priceCents, int deliveryDays, boolean active, Instant createdAt) {

    static ListingView of(Listing listing, boolean sellerPro) {
        return new ListingView(listing.id(), listing.sellerId(), listing.sellerName(), sellerPro,
                listing.categoryId(), listing.title(), listing.description(), listing.priceCents(),
                listing.deliveryDays(), listing.active(), listing.createdAt());
    }
}
