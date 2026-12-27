package io.github.mohsenbernaoui.marketplace.order;

import io.github.mohsenbernaoui.marketplace.common.CurrentUser;
import io.github.mohsenbernaoui.marketplace.common.Problem;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
class OrderController {

    /** There is no price here: it is read from the listing. */
    record NewOrder(@NotNull Long listingId, @NotBlank @Size(max = 2000) String brief) {
    }

    record Note(@Size(max = 2000) String note) {
    }

    record Payment(@NotBlank @Size(max = 64) String paymentId) {
    }

    record NewMessage(@NotBlank @Size(max = 1000) String body) {
    }

    private final OrderService service;

    OrderController(OrderService service) {
        this.service = service;
    }

    @PostMapping("/orders")
    @ResponseStatus(HttpStatus.CREATED)
    OrderView place(@Valid @RequestBody NewOrder order, @AuthenticationPrincipal Jwt jwt) {
        return service.place(CurrentUser.of(jwt), order.listingId(), order.brief());
    }

    @GetMapping("/orders")
    List<OrderView> list(@RequestParam(defaultValue = "buying") String role, @AuthenticationPrincipal Jwt jwt) {
        return service.list(CurrentUser.of(jwt), "selling".equals(role));
    }

    @GetMapping("/orders/{id}")
    OrderView one(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return service.find(id, CurrentUser.of(jwt));
    }

    @PostMapping("/orders/{id}/{action:accept|decline|cancel|deliver|revise|complete}")
    OrderView act(@PathVariable Long id, @PathVariable String action, @Valid @RequestBody(required = false) Note note,
            @AuthenticationPrincipal Jwt jwt) {
        return service.act(id, CurrentUser.of(jwt), OrderAction.valueOf(action.toUpperCase(Locale.ROOT)),
                note == null ? null : note.note());
    }

    @GetMapping("/orders/{id}/messages")
    List<Message.View> messages(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return service.messages(id, CurrentUser.of(jwt));
    }

    @PostMapping("/orders/{id}/messages")
    @ResponseStatus(HttpStatus.CREATED)
    Message.View say(@PathVariable Long id, @Valid @RequestBody NewMessage message,
            @AuthenticationPrincipal Jwt jwt) {
        return service.say(id, CurrentUser.of(jwt), message.body());
    }

    @PostMapping("/internal/orders/{id}/paid")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void paid(@PathVariable Long id, @Valid @RequestBody Payment payment) {
        service.markPaid(id, payment.paymentId());
    }
}
