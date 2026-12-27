package io.github.mohsenbernaoui.marketplace.order;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import io.github.mohsenbernaoui.marketplace.testing.ServiceTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

class OrderApiTest extends ServiceTest {

    @Autowired
    OrderService service;

    @Autowired
    OrderRepository orders;

    @MockitoBean
    ListingClient listings;

    @MockitoBean
    PaymentClient payments;

    @BeforeEach
    void listing() {
        when(listings.get(7L)).thenReturn(new ListingClient.Listing(7L, "seller", "Nadia", "Logo design", 4500, 3, true));
    }

    private int place() throws Exception {
        String body = mvc.perform(post("/orders").with(as("buyer")).contentType(MediaType.APPLICATION_JSON)
                        // A price sent by the browser is ignored.
                        .content("{\"listingId\":7,\"brief\":\"A logo\",\"priceCents\":1}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.priceCents").value(4500))
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    private ResultActions act(int id, String user, String action, String note) throws Exception {
        return mvc.perform(post("/orders/{id}/{action}", id, action).with(as(user))
                .contentType(MediaType.APPLICATION_JSON)
                .content(note == null ? "{}" : "{\"note\":\"" + note + "\"}"));
    }

    private ResultActions paid(int id, String paymentId) throws Exception {
        return mvc.perform(post("/internal/orders/{id}/paid", id).with(service())
                .contentType(MediaType.APPLICATION_JSON).content("{\"paymentId\":\"" + paymentId + "\"}"));
    }

    @Test
    void anOrderRunsFromPaymentToCompletion() throws Exception {
        int id = place();
        paid(id, "pay-1").andExpect(status().isNoContent());

        act(id, "seller", "accept", null).andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.dueAt").isNotEmpty());
        act(id, "seller", "deliver", null).andExpect(status().isBadRequest());
        act(id, "seller", "deliver", "Here it is").andExpect(jsonPath("$.status").value("DELIVERED"));
        act(id, "buyer", "revise", "Bluer please").andExpect(jsonPath("$.status").value("IN_PROGRESS"));
        act(id, "seller", "deliver", "Bluer").andExpect(status().isOk());
        act(id, "buyer", "complete", null).andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.events.length()").value(7))
                .andExpect(jsonPath("$.actions").isEmpty());
    }

    @Test
    void strangersSeeNothingAndNobodyActsForTheOtherSide() throws Exception {
        int id = place();
        paid(id, "pay-2");

        mvc.perform(get("/orders/{id}", id).with(as("stranger"))).andExpect(status().isNotFound());
        act(id, "stranger", "cancel", null).andExpect(status().isNotFound());
        act(id, "buyer", "accept", null).andExpect(status().isForbidden());
        mvc.perform(get("/orders/{id}", id).with(admin())).andExpect(status().isOk())
                .andExpect(jsonPath("$.actions").isEmpty());
    }

    private ResultActions say(int id, RequestPostProcessor who, String body) throws Exception {
        return mvc.perform(post("/orders/{id}/messages", id).with(who)
                .contentType(MediaType.APPLICATION_JSON).content("{\"body\":\"" + body + "\"}"));
    }

    @Test
    void theTwoSidesCanTalkAndAnAdminCanOnlyRead() throws Exception {
        int id = place();
        say(id, as("buyer"), "Can you start on Monday?").andExpect(status().isCreated())
                .andExpect(jsonPath("$.mine").value(true));
        say(id, as("seller"), "  Yes, I can.  ").andExpect(status().isCreated());

        mvc.perform(get("/orders/{id}/messages", id).with(as("seller")))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].mine").value(false))
                .andExpect(jsonPath("$[1].body").value("Yes, I can."))
                .andExpect(jsonPath("$[1].senderId").doesNotExist());
        mvc.perform(get("/orders/{id}/messages", id).with(admin())).andExpect(jsonPath("$.length()").value(2));
        say(id, admin(), "Hello").andExpect(status().isForbidden());
        say(id, as("stranger"), "Hello").andExpect(status().isNotFound());
        mvc.perform(get("/orders/{id}/messages", id).with(as("stranger"))).andExpect(status().isNotFound());
        say(id, as("buyer"), "   ").andExpect(status().isBadRequest());
        say(id, as("buyer"), "x".repeat(1001)).andExpect(status().isBadRequest());
    }

    @Test
    void youCannotOrderYourOwnListing() throws Exception {
        mvc.perform(post("/orders").with(as("seller")).contentType(MediaType.APPLICATION_JSON)
                .content("{\"listingId\":7,\"brief\":\"Mine\"}")).andExpect(status().isForbidden());
    }

    @Test
    void onlyThePaymentServiceCanMarkAnOrderPaid() throws Exception {
        int id = place();

        mvc.perform(post("/internal/orders/{id}/paid", id).with(as("buyer"))
                .contentType(MediaType.APPLICATION_JSON).content("{\"paymentId\":\"x\"}"))
                .andExpect(status().isForbidden());
        paid(id, "pay-3").andExpect(status().isNoContent());
        paid(id, "pay-3").andExpect(status().isNoContent());
        paid(id, "pay-other").andExpect(status().isConflict());
    }

    @Test
    void moneyThatArrivesForACancelledOrderIsRefused() throws Exception {
        int id = place();
        act(id, "buyer", "cancel", null).andExpect(jsonPath("$.status").value("CANCELLED"));

        paid(id, "pay-4").andExpect(status().isConflict());
        verify(payments, never()).refund(any());
    }

    @Test
    void cancellingAPaidOrderRefundsAndRetriesUntilItWorks() throws Exception {
        int id = place();
        paid(id, "pay-5");
        doThrow(new IllegalStateException("payments are down")).when(payments).refund((long) id);

        act(id, "buyer", "cancel", null)
                .andExpect(jsonPath("$.status").value("CANCELLED"))
                .andExpect(jsonPath("$.refundPending").value(true));

        org.mockito.Mockito.reset(payments);
        service.retryRefunds();

        verify(payments).refund((long) id);
        assertThat(orders.findById((long) id).orElseThrow().refundPending()).isFalse();
    }
}
