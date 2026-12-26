package io.github.mohsenbernaoui.marketplace.category;

import io.github.mohsenbernaoui.marketplace.common.Problem;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/categories")
class CategoryController {

    record Edit(@NotBlank @Size(max = 60) String name, @NotBlank @Size(max = 200) String description) {
    }

    private final CategoryRepository categories;
    private final ListingClient listings;

    CategoryController(CategoryRepository categories, ListingClient listings) {
        this.categories = categories;
        this.listings = listings;
    }

    @GetMapping
    List<Category> all() {
        return categories.findAllByOrderByName();
    }

    @GetMapping("/{id}")
    Category one(@PathVariable Long id) {
        return categories.findById(id).orElseThrow(() -> Problem.notFound("Category"));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    Category create(@Valid @RequestBody Edit edit) {
        return categories.save(new Category(edit.name(), edit.description()));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    Category update(@PathVariable Long id, @Valid @RequestBody Edit edit) {
        Category category = one(id);
        category.rename(edit.name(), edit.description());
        return categories.save(category);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    void delete(@PathVariable Long id) {
        Category category = one(id);
        long inUse = listings.countInCategory(id);
        if (inUse > 0) {
            throw Problem.conflict(inUse + " listings are in this category. Move them first.");
        }
        categories.delete(category);
    }
}
