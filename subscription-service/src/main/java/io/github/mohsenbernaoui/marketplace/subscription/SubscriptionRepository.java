package io.github.mohsenbernaoui.marketplace.subscription;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

interface SubscriptionRepository extends JpaRepository<Subscription, String> {

    List<Subscription> findByUserIdInAndExpiresAtAfter(Collection<String> userIds, Instant now);
}
