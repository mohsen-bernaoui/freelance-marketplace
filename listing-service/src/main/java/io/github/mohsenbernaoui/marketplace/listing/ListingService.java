package io.github.mohsenbernaoui.marketplace.listing;

import io.github.mohsenbernaoui.marketplace.common.CurrentUser;
import io.github.mohsenbernaoui.marketplace.common.Problem;
import java.time.Clock;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class ListingService {

    /** How many listings can be live at once without a Pro plan. */
    static final int FREE_LIMIT = 3;

    private static final Logger log = LoggerFactory.getLogger(ListingService.class);

    private final ListingRepository listings;
    private final CategoryClient categories;
    private final SubscriptionClient subscriptions;
    private final Clock clock = Clock.systemUTC();

    ListingService(ListingRepository listings, CategoryClient categories, SubscriptionClient subscriptions) {
        this.listings = listings;
        this.categories = categories;
        this.subscriptions = subscriptions;
    }

    record Results(List<ListingView> items, long total, int page, int size) {
    }

    Results search(String text, Long categoryId, String order, int page, int size) {
        Sort sort = switch (order) {
            case "price_asc" -> Sort.by("priceCents").ascending();
            case "price_desc" -> Sort.by("priceCents").descending();
            default -> Sort.by("createdAt").descending();
        };
        Page<Listing> found = listings.search(likeText(text), categoryId,
                PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 48), sort.and(Sort.by("id"))));
        return new Results(views(found.getContent()), found.getTotalElements(), found.getNumber(), found.getSize());
    }

    List<ListingView> ownedBy(CurrentUser seller) {
        return views(listings.findBySellerIdOrderByCreatedAtDesc(seller.id()));
    }

    /** A hidden listing is only visible to its seller and to admins. */
    ListingView find(Long id, CurrentUser viewer) {
        Listing listing = listings.findById(id)
                .filter(found -> found.active() || found.ownedBy(viewer) || viewer != null && viewer.admin())
                .orElseThrow(() -> Problem.notFound("Listing"));
        return views(List.of(listing)).get(0);
    }

    ListingView publish(CurrentUser seller, ListingDraft draft) {
        requireCategory(draft.categoryId());
        requireRoom(seller);
        return ListingView.of(listings.save(new Listing(seller, draft, clock.instant())), false);
    }

    @Transactional
    public ListingView edit(Long id, CurrentUser user, ListingDraft draft) {
        Listing listing = editable(id, user);
        requireCategory(draft.categoryId());
        listing.edit(draft);
        return ListingView.of(listing, false);
    }

    @Transactional
    public void setActive(Long id, CurrentUser user, boolean active) {
        Listing listing = editable(id, user);
        if (active && !listing.active()) {
            requireRoom(user);
        }
        // Orders keep pointing at the listing, so it is hidden instead of deleted.
        listing.setActive(active);
    }

    private Listing editable(Long id, CurrentUser user) {
        Listing listing = listings.findById(id).orElseThrow(() -> Problem.notFound("Listing"));
        if (!listing.ownedBy(user) && !user.admin()) {
            throw Problem.forbidden("Only the seller can change this listing.");
        }
        return listing;
    }

    private void requireCategory(Long categoryId) {
        if (!categories.exists(categoryId)) {
            throw Problem.badRequest("That category does not exist.");
        }
    }

    private void requireRoom(CurrentUser seller) {
        if (listings.countBySellerIdAndActiveTrue(seller.id()) >= FREE_LIMIT
                && !subscriptions.proAmong(Set.of(seller.id())).contains(seller.id())) {
            throw Problem.forbidden("The free plan allows " + FREE_LIMIT
                    + " live listings. Hide one or upgrade to Pro.");
        }
    }

    private List<ListingView> views(List<Listing> found) {
        Set<String> pro = proBadges(found.stream().map(Listing::sellerId).collect(Collectors.toSet()));
        return found.stream().map(listing -> ListingView.of(listing, pro.contains(listing.sellerId()))).toList();
    }

    /** The badge is decoration: browsing keeps working when the subscription service does not. */
    private Set<String> proBadges(Set<String> sellers) {
        try {
            return subscriptions.proAmong(sellers);
        } catch (RuntimeException unavailable) {
            log.warn("Listing results shown without Pro badges: {}", unavailable.getMessage());
            return Set.of();
        }
    }

    /** What the buyer typed is text to find, not a pattern. */
    private static String likeText(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        return text.strip().replace("!", "!!").replace("%", "!%").replace("_", "!_");
    }
}
