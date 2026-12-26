package io.github.mohsenbernaoui.marketplace.review;

import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface ReviewRepository extends JpaRepository<Review, Long> {

    List<Review> findByListingIdOrderByCreatedAtDesc(Long listingId);

    record Summary(Long listingId, Double average, long count) {
    }

    @Query("""
            select new io.github.mohsenbernaoui.marketplace.review.ReviewRepository$Summary(
                r.listingId, avg(r.rating), count(r))
            from Review r where r.listingId in :ids group by r.listingId
            """)
    List<Summary> summarise(@Param("ids") Collection<Long> listingIds);
}
