package io.github.mohsenbernaoui.marketplace.listing;

import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface ListingRepository extends JpaRepository<Listing, Long> {

    @Query("""
            select l from Listing l
            where l.active = true
              and (:categoryId is null or l.categoryId = :categoryId)
              and (:text is null or l.title like concat('%', :text, '%') escape '!'
                                 or l.description like concat('%', :text, '%') escape '!')
            """)
    Page<Listing> search(@Param("text") String text, @Param("categoryId") Long categoryId, Pageable page);

    List<Listing> findBySellerIdOrderByCreatedAtDesc(String sellerId);

    long countBySellerIdAndActiveTrue(String sellerId);

    long countByCategoryIdAndActiveTrue(Long categoryId);
}
