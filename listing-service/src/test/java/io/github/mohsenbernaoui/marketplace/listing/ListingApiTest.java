package io.github.mohsenbernaoui.marketplace.listing;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.github.mohsenbernaoui.marketplace.testing.ServiceTest;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.ResultActions;

class ListingApiTest extends ServiceTest {

    @Autowired
    ListingRepository listings;

    @MockitoBean
    CategoryClient categories;

    @MockitoBean
    SubscriptionClient subscriptions;

    @BeforeEach
    void emptyShop() {
        listings.deleteAll();
        when(categories.exists(any())).thenReturn(true);
        when(subscriptions.proAmong(any())).thenReturn(Set.of());
    }

    private static String draft(String title, int priceCents) {
        return "{\"categoryId\":1,\"title\":\"%s\",\"description\":\"Details\",\"priceCents\":%d,\"deliveryDays\":3}"
                .formatted(title, priceCents);
    }

    private ResultActions publish(String seller, String title, int priceCents) throws Exception {
        return mvc.perform(post("/listings").with(as(seller)).contentType(MediaType.APPLICATION_JSON)
                .content(draft(title, priceCents)));
    }

    @Test
    void theSellerComesFromTheTokenAndNobodyElseMayEdit() throws Exception {
        publish("ann", "Logo design", 4000)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.sellerId").value("ann"));
        Long id = listings.findAll().get(0).id();

        mvc.perform(put("/listings/{id}", id).with(as("bob")).contentType(MediaType.APPLICATION_JSON)
                .content(draft("Stolen", 500))).andExpect(status().isForbidden());
        mvc.perform(delete("/listings/{id}", id).with(as("bob"))).andExpect(status().isForbidden());
        mvc.perform(delete("/listings/{id}", id).with(admin())).andExpect(status().isNoContent());
    }

    @Test
    void aHiddenListingLeavesTheShopButItsSellerStillSeesIt() throws Exception {
        publish("ann", "Logo design", 4000);
        Long id = listings.findAll().get(0).id();
        mvc.perform(delete("/listings/{id}", id).with(as("ann"))).andExpect(status().isNoContent());

        mvc.perform(get("/listings")).andExpect(jsonPath("$.total").value(0));
        mvc.perform(get("/listings/{id}", id)).andExpect(status().isNotFound());
        mvc.perform(get("/listings/{id}", id).with(as("ann"))).andExpect(status().isOk());
        mvc.perform(get("/listings/mine").with(as("ann"))).andExpect(jsonPath("$[0].active").value(false));
    }

    @Test
    void theFreePlanStopsAtThreeAndProDoesNot() throws Exception {
        for (int i = 1; i <= ListingService.FREE_LIMIT; i++) {
            publish("ann", "Offer " + i, 1000).andExpect(status().isCreated());
        }
        publish("ann", "One too many", 1000).andExpect(status().isForbidden());

        when(subscriptions.proAmong(any())).thenReturn(Set.of("ann"));
        publish("ann", "Now allowed", 1000).andExpect(status().isCreated());
    }

    @Test
    void searchTreatsWildcardsAsTextAndSortsByPrice() throws Exception {
        publish("ann", "Save 50% on copy", 3000);
        publish("ann", "Logo design", 1000);

        mvc.perform(get("/listings").param("q", "%"))
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.items[0].title").value("Save 50% on copy"));
        mvc.perform(get("/listings").param("sort", "price_asc"))
                .andExpect(jsonPath("$.items[0].title").value("Logo design"));
    }

    @Test
    void browsingSurvivesASubscriptionOutage() throws Exception {
        publish("ann", "Logo design", 4000);
        when(subscriptions.proAmong(any())).thenThrow(new IllegalStateException("down"));

        mvc.perform(get("/listings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].sellerPro").value(false));
    }

    @Test
    void rejectsAPriceBelowTheMinimum() throws Exception {
        publish("ann", "Too cheap", 100).andExpect(status().isBadRequest());
    }
}
