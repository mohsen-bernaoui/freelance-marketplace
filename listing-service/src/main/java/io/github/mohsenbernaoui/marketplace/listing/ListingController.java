package io.github.mohsenbernaoui.marketplace.listing;

import io.github.mohsenbernaoui.marketplace.common.CurrentUser;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/listings")
class ListingController {

    private final ListingService service;
    private final ListingRepository listings;

    ListingController(ListingService service, ListingRepository listings) {
        this.service = service;
        this.listings = listings;
    }

    @GetMapping
    ListingService.Results search(@RequestParam(required = false) String q,
            @RequestParam(required = false) Long categoryId, @RequestParam(defaultValue = "newest") String sort,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "12") int size) {
        return service.search(q, categoryId, sort, page, size);
    }

    @GetMapping("/count")
    long count(@RequestParam Long categoryId) {
        return listings.countByCategoryIdAndActiveTrue(categoryId);
    }

    @GetMapping("/mine")
    List<ListingView> mine(@AuthenticationPrincipal Jwt jwt) {
        return service.ownedBy(CurrentUser.of(jwt));
    }

    @GetMapping("/{id}")
    ListingView one(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return service.find(id, jwt == null ? null : CurrentUser.of(jwt));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    ListingView publish(@Valid @RequestBody ListingDraft draft, @AuthenticationPrincipal Jwt jwt) {
        return service.publish(CurrentUser.of(jwt), draft);
    }

    @PutMapping("/{id}")
    ListingView edit(@PathVariable Long id, @Valid @RequestBody ListingDraft draft,
            @AuthenticationPrincipal Jwt jwt) {
        return service.edit(id, CurrentUser.of(jwt), draft);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void hide(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        service.setActive(id, CurrentUser.of(jwt), false);
    }

    @PostMapping("/{id}/restore")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void show(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        service.setActive(id, CurrentUser.of(jwt), true);
    }
}
