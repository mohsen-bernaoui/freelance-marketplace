package io.github.mohsenbernaoui.marketplace.subscription;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.github.mohsenbernaoui.marketplace.testing.ServiceTest;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

class SubscriptionApiTest extends ServiceTest {

    @Autowired
    SubscriptionRepository subscriptions;

    private ResultActions activate(String user, Plan plan, String paymentId) throws Exception {
        return mvc.perform(post("/internal/subscriptions").with(service()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"userId\":\"%s\",\"plan\":\"%s\",\"paymentId\":\"%s\"}".formatted(user, plan, paymentId)));
    }

    private Instant expiry(String user) {
        return subscriptions.findById(user).orElseThrow().expiresAt();
    }

    @Test
    void onePaymentBuysTimeOnce() throws Exception {
        activate("ann", Plan.MONTHLY, "p1").andExpect(status().isNoContent());
        Instant first = expiry("ann");

        activate("ann", Plan.MONTHLY, "p1").andExpect(status().isNoContent());
        assertThat(expiry("ann")).isEqualTo(first);

        activate("ann", Plan.MONTHLY, "p2");
        assertThat(expiry("ann")).isAfter(first.plus(27, ChronoUnit.DAYS));
    }

    @Test
    void usersCannotGiveThemselvesAPlan() throws Exception {
        mvc.perform(post("/internal/subscriptions").with(as("ann")).contentType(MediaType.APPLICATION_JSON)
                .content("{\"userId\":\"ann\",\"plan\":\"ANNUAL\",\"paymentId\":\"free\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void plansArePublicAndProListsOnlyRunningOnes() throws Exception {
        activate("bea", Plan.ANNUAL, "p3");

        mvc.perform(get("/subscriptions/plans")).andExpect(jsonPath("$[0].priceCents").value(1200));
        mvc.perform(get("/subscriptions/pro").param("userIds", "bea", "nobody"))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0]").value("bea"));
        mvc.perform(get("/subscriptions/me").with(as("bea"))).andExpect(jsonPath("$.active").value(true));
        mvc.perform(get("/subscriptions/me").with(as("nobody"))).andExpect(jsonPath("$.active").value(false));
    }
}
