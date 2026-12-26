package io.github.mohsenbernaoui.marketplace.complaint;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import io.github.mohsenbernaoui.marketplace.testing.ServiceTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.ResultActions;

class ComplaintApiTest extends ServiceTest {

    @MockitoBean
    OrderClient orders;

    @BeforeEach
    void order() {
        when(orders.get(5L)).thenReturn(new OrderClient.Order(5L, "buyer", "seller"));
    }

    private ResultActions file(String user) throws Exception {
        return mvc.perform(post("/complaints").with(as(user)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"orderId\":5,\"subject\":\"Late\",\"description\":\"Nothing arrived\"}"));
    }

    private ResultActions handle(int id, String body) throws Exception {
        return mvc.perform(put("/complaints/{id}", id).with(admin())
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    @Test
    void partiesComplainAndOnlyAdminsAnswer() throws Exception {
        file("stranger").andExpect(status().isForbidden());
        String body = file("buyer").andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        int id = JsonPath.read(body, "$.id");
        file("buyer").andExpect(status().isConflict());

        mvc.perform(get("/complaints").with(as("buyer"))).andExpect(status().isForbidden());
        mvc.perform(put("/complaints/{id}", id).with(as("buyer")).contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"RESOLVED\",\"response\":\"ok\"}")).andExpect(status().isForbidden());

        handle(id, "{\"status\":\"RESOLVED\"}").andExpect(status().isBadRequest());
        handle(id, "{\"status\":\"IN_REVIEW\"}").andExpect(jsonPath("$.status").value("IN_REVIEW"));
        handle(id, "{\"status\":\"RESOLVED\",\"response\":\"Refunded\"}")
                .andExpect(jsonPath("$.status").value("RESOLVED"));
        handle(id, "{\"status\":\"REJECTED\",\"response\":\"No\"}").andExpect(status().isConflict());
        mvc.perform(get("/complaints/mine").with(as("buyer"))).andExpect(jsonPath("$[0].response").value("Refunded"));
    }
}
