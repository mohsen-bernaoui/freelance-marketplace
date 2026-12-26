package io.github.mohsenbernaoui.marketplace.complaint;

import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

interface ComplaintRepository extends JpaRepository<Complaint, Long> {

    List<Complaint> findByAuthorIdOrderByCreatedAtDesc(String authorId);

    List<Complaint> findAllByOrderByCreatedAtDesc();

    boolean existsByOrderIdAndAuthorIdAndStatusIn(Long orderId, String authorId,
            Collection<ComplaintStatus> statuses);
}
