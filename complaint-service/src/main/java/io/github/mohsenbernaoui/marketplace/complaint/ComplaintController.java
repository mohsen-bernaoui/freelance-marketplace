package io.github.mohsenbernaoui.marketplace.complaint;

import io.github.mohsenbernaoui.marketplace.common.CurrentUser;
import io.github.mohsenbernaoui.marketplace.common.Problem;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/complaints")
class ComplaintController {

    record NewComplaint(@NotNull Long orderId, @NotBlank @Size(max = 100) String subject,
            @NotBlank @Size(max = 2000) String description) {
    }

    record Handling(@NotNull ComplaintStatus status, @Size(max = 2000) String response) {
    }

    private final ComplaintRepository complaints;
    private final OrderClient orders;

    ComplaintController(ComplaintRepository complaints, OrderClient orders) {
        this.complaints = complaints;
        this.orders = orders;
    }

    @GetMapping("/mine")
    List<Complaint> mine(@AuthenticationPrincipal Jwt jwt) {
        return complaints.findByAuthorIdOrderByCreatedAtDesc(CurrentUser.of(jwt).id());
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    List<Complaint> all() {
        return complaints.findAllByOrderByCreatedAtDesc();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    Complaint file(@Valid @RequestBody NewComplaint complaint, @AuthenticationPrincipal Jwt jwt) {
        CurrentUser author = CurrentUser.of(jwt);
        OrderClient.Order order = orders.get(complaint.orderId());
        if (!author.is(order.buyerId()) && !author.is(order.sellerId())) {
            throw Problem.forbidden("Only the buyer or the seller can complain about an order.");
        }
        if (complaints.existsByOrderIdAndAuthorIdAndStatusIn(order.id(), author.id(),
                List.of(ComplaintStatus.OPEN, ComplaintStatus.IN_REVIEW))) {
            throw Problem.conflict("You already have an open complaint about this order.");
        }
        return complaints.save(new Complaint(order.id(), author, complaint.subject(), complaint.description(),
                Instant.now()));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public Complaint handle(@PathVariable Long id, @Valid @RequestBody Handling handling) {
        Complaint complaint = complaints.findById(id).orElseThrow(() -> Problem.notFound("Complaint"));
        complaint.handle(handling.status(), handling.response(), Instant.now());
        return complaint;
    }
}
