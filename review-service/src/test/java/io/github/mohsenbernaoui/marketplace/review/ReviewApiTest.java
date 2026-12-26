package io.github.mohsenbernaoui.marketplace.review;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.github.mohsenbernaoui.marketplace.testing.ServiceTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.ResultActions;

class ReviewApiTest extends ServiceTest {

    @MockitoBean
    OrderClient orders;

    private ResultActions review(String user, long orderId, int rating) throws Exception {
        return mvc.perform(post("/reviews").with(as(user)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"orderId\":%d,\"rating\":%d,\"comment\":\"Good work\"}".formatted(orderId, rating)));
    }

    private void order(long id, long listing, String status) {
        when(orders.get(id)).thenReturn(new OrderClient.Order(id, listing, "buyer", status));
    }

    @Test
    void onlyTheBuyerOfAFinishedOrderReviewsItOnce() throws Exception {
        order(1, 10, "DELIVERED");
        review("buyer", 1, 5).andExpect(status().isConflict());

        order(1, 10, "COMPLETED");
        review("seller", 1, 5).andExpect(status().isForbidden());
        review("buyer", 1, 6).andExpect(status().isBadRequest());
        review("buyer", 1, 5).andExpect(status().isCreated());
        review("buyer", 1, 1).andExpect(status().isConflict());
    }

    @Test
    void theAverageIsPerListingAndOnlyTheAuthorRemoves() throws Exception {
        order(2, 20, "COMPLETED");
        order(3, 20, "COMPLETED");
        review("buyer", 2, 5);
        String body = review("buyer", 3, 2).andReturn().getResponse().getContentAsString();
        int id = com.jayway.jsonpath.JsonPath.read(body, "$.id");

        mvc.perform(get("/reviews/summary").param("listingIds", "20", "99"))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].average").value(3.5))
                .andExpect(jsonPath("$[0].count").value(2));
        mvc.perform(delete("/reviews/{id}", id).with(as("someone"))).andExpect(status().isForbidden());
        mvc.perform(delete("/reviews/{id}", id).with(as("buyer"))).andExpect(status().isNoContent());
    }
}
