package io.github.mohsenbernaoui.marketplace.review;

import io.github.mohsenbernaoui.marketplace.common.CurrentUser;
import io.github.mohsenbernaoui.marketplace.common.Problem;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/reviews")
class ReviewController {

    record NewReview(@NotNull Long orderId, @Min(1) @Max(5) int rating, @NotBlank @Size(max = 1000) String comment) {
    }

    private final ReviewRepository reviews;
    private final OrderClient orders;

    ReviewController(ReviewRepository reviews, OrderClient orders) {
        this.reviews = reviews;
        this.orders = orders;
    }

    @GetMapping
    List<Review> forListing(@RequestParam Long listingId) {
        return reviews.findByListingIdOrderByCreatedAtDesc(listingId);
    }

    @GetMapping("/summary")
    List<ReviewRepository.Summary> summary(@RequestParam List<Long> listingIds) {
        return reviews.summarise(listingIds);
    }

    /** Only the buyer of a finished order may review it, and only once. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    Review add(@Valid @RequestBody NewReview review, @AuthenticationPrincipal Jwt jwt) {
        CurrentUser author = CurrentUser.of(jwt);
        OrderClient.Order order = orders.get(review.orderId());
        if (!author.is(order.buyerId())) {
            throw Problem.forbidden("Only the buyer can review an order.");
        }
        if (!"COMPLETED".equals(order.status())) {
            throw Problem.conflict("You can review once the order is completed.");
        }
        return reviews.save(new Review(order.id(), order.listingId(), author.id(), author.name(), review.rating(),
                review.comment(), Instant.now()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void remove(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        CurrentUser user = CurrentUser.of(jwt);
        Review review = reviews.findById(id).orElseThrow(() -> Problem.notFound("Review"));
        if (!user.is(review.getAuthorId()) && !user.admin()) {
            throw Problem.forbidden("Only its author can remove this review.");
        }
        reviews.delete(review);
    }
}
