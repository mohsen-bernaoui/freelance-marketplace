package io.github.mohsenbernaoui.marketplace.subscription;

import io.github.mohsenbernaoui.marketplace.common.CurrentUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Clock;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
class SubscriptionController {

    record PlanView(Plan plan, int months, int priceCents) {
    }

    record Mine(boolean active, Plan plan, Instant expiresAt) {
    }

    record Activate(@NotBlank String userId, @NotNull Plan plan, @NotBlank @Size(max = 64) String paymentId) {
    }

    private final SubscriptionRepository subscriptions;
    private final ActivationRepository activations;
    private final Clock clock = Clock.systemUTC();

    SubscriptionController(SubscriptionRepository subscriptions, ActivationRepository activations) {
        this.subscriptions = subscriptions;
        this.activations = activations;
    }

    @GetMapping("/subscriptions/plans")
    List<PlanView> plans() {
        return Arrays.stream(Plan.values())
                .map(plan -> new PlanView(plan, plan.months, plan.priceCents))
                .toList();
    }

    @GetMapping("/subscriptions/me")
    Mine mine(@AuthenticationPrincipal Jwt jwt) {
        return subscriptions.findById(CurrentUser.of(jwt).id())
                .map(found -> new Mine(found.activeAt(clock.instant()), found.plan(), found.expiresAt()))
                .orElse(new Mine(false, null, null));
    }

    /** Used to show the Pro badge: says nothing beyond who has a running plan. */
    @GetMapping("/subscriptions/pro")
    Set<String> pro(@RequestParam List<String> userIds) {
        return subscriptions.findByUserIdInAndExpiresAtAfter(userIds, clock.instant()).stream()
                .map(Subscription::userId)
                .collect(Collectors.toSet());
    }

    @PostMapping("/internal/subscriptions")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void activate(@Valid @RequestBody Activate request) {
        if (activations.existsById(request.paymentId())) {
            return;
        }
        Instant now = clock.instant();
        activations.save(new Activation(request.paymentId(), request.userId(), request.plan(), now));
        Subscription subscription = subscriptions.findById(request.userId())
                .orElseGet(() -> new Subscription(request.userId()));
        subscription.extend(request.plan(), now);
        subscriptions.save(subscription);
    }
}
