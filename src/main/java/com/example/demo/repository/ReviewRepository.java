package com.example.demo.repository;

import com.example.demo.model.Review;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ReviewRepository extends JpaRepository<Review, Long> {
    List<Review> findByProductIdOrderByReviewDateDesc(Long productId);
    List<Review> findByCustomer_CustomerId(Long customerId);

    @Query("SELECT r FROM Review r WHERE " +
           "(:productId IS NULL OR r.product.id = :productId) AND " +
           "(:rating IS NULL OR r.rating = :rating) " +
           "ORDER BY r.reviewDate DESC")
    List<Review> findByFilters(@Param("productId") Long productId, @Param("rating") Integer rating);
}

