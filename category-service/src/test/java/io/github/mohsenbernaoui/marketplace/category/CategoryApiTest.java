package io.github.mohsenbernaoui.marketplace.category;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.github.mohsenbernaoui.marketplace.testing.ServiceTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

class CategoryApiTest extends ServiceTest {

    @Autowired
    CategoryRepository categories;

    @MockitoBean
    ListingClient listings;

    private static final String BODY = "{\"name\":\"%s\",\"description\":\"Anything\"}";

    @Test
    void anyoneReadsButOnlyAdminsChange() throws Exception {
        mvc.perform(get("/categories")).andExpect(status().isOk());

        mvc.perform(post("/categories").contentType(MediaType.APPLICATION_JSON).content(BODY.formatted("A")))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/categories").with(as("u1")).contentType(MediaType.APPLICATION_JSON)
                .content(BODY.formatted("A"))).andExpect(status().isForbidden());
        mvc.perform(post("/categories").with(admin()).contentType(MediaType.APPLICATION_JSON)
                .content(BODY.formatted("Writing"))).andExpect(status().isCreated());
    }

    @Test
    void namesAreUniqueAndRequired() throws Exception {
        categories.save(new Category("Design", "Visual work"));

        mvc.perform(post("/categories").with(admin()).contentType(MediaType.APPLICATION_JSON)
                .content(BODY.formatted("Design"))).andExpect(status().isConflict());
        mvc.perform(post("/categories").with(admin()).contentType(MediaType.APPLICATION_JSON)
                .content(BODY.formatted(" ")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("name must not be blank"));
    }

    @Test
    void aCategoryWithListingsCannotBeDeleted() throws Exception {
        Long used = categories.save(new Category("Marketing", "Reach")).getId();
        Long empty = categories.save(new Category("Audio", "Sound")).getId();
        when(listings.countInCategory(used)).thenReturn(2L);

        mvc.perform(delete("/categories/{id}", used).with(admin())).andExpect(status().isConflict());
        mvc.perform(delete("/categories/{id}", empty).with(admin())).andExpect(status().isNoContent());
    }
}
