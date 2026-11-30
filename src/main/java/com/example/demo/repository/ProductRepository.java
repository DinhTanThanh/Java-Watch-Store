package com.example.demo.repository;

import com.example.demo.model.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {
    
    @Query("SELECT p FROM Product p LEFT JOIN p.brand b WHERE " +
           "(p.deleted = false) AND " +
           "(:brandId IS NULL OR b.brandId = :brandId) AND " +
           "(:minPrice IS NULL OR p.price >= :minPrice) AND " +
           "(:maxPrice IS NULL OR p.price <= :maxPrice) AND " +
           "(:material IS NULL OR p.material = :material) AND " +
           "(:keyword IS NULL OR :keyword = '' OR LOWER(p.name) LIKE LOWER(CONCAT('%', :keyword, '%')) OR LOWER(b.brandName) LIKE LOWER(CONCAT('%', :keyword, '%')) OR LOWER(p.description) LIKE LOWER(CONCAT('%', :keyword, '%')))")
    org.springframework.data.domain.Page<Product> findFilteredProducts(@Param("brandId") Long brandId,
                                       @Param("minPrice") Double minPrice,
                                       @Param("maxPrice") Double maxPrice,
                                       @Param("material") String material,
                                       @Param("keyword") String keyword,
                                       org.springframework.data.domain.Pageable pageable);

    @Query("SELECT p FROM Product p LEFT JOIN OrderDetail od ON p.id = od.product.id WHERE p.deleted = false GROUP BY p ORDER BY COALESCE(SUM(od.quantity), 0) DESC")
    List<Product> findTopSellingProducts(org.springframework.data.domain.Pageable pageable);

    @Query("SELECT p FROM Product p WHERE p.deleted = false AND p.stockQuantity < :threshold ORDER BY p.stockQuantity ASC")
    java.util.List<Product> findByStockQuantityLessThanOrderByStockQuantityAsc(@Param("threshold") int threshold);

    @Query("SELECT p FROM Product p WHERE p.deleted = false AND (:status IS NULL OR :status = '' OR p.status = :status OR (:status = 'Đang bán' AND p.status IS NULL))")
    org.springframework.data.domain.Page<Product> findByStatus(@Param("status") String status, org.springframework.data.domain.Pageable pageable);

    @Query("SELECT p FROM Product p LEFT JOIN p.brand b WHERE " +
           "p.deleted = false AND " +
           "(:keyword IS NULL OR :keyword = '' OR LOWER(p.name) LIKE LOWER(CONCAT('%', :keyword, '%')) OR LOWER(b.brandName) LIKE LOWER(CONCAT('%', :keyword, '%'))) AND " +
           "(:status IS NULL OR :status = '' OR p.status = :status OR (:status = 'Đang bán' AND p.status IS NULL)) AND " +
           "(:brandId IS NULL OR b.brandId = :brandId)")
    org.springframework.data.domain.Page<Product> findFilteredInventory(@Param("keyword") String keyword, @Param("status") String status, @Param("brandId") Long brandId, org.springframework.data.domain.Pageable pageable);

    @Query("SELECT p FROM Product p LEFT JOIN p.brand b WHERE " +
           "p.deleted = false AND " +
           "(:keyword IS NULL OR :keyword = '' OR LOWER(p.name) LIKE LOWER(CONCAT('%', :keyword, '%')) OR LOWER(b.brandName) LIKE LOWER(CONCAT('%', :keyword, '%'))) AND " +
           "(:status IS NULL OR :status = '' OR p.status = :status OR (:status = 'Đang bán' AND p.status IS NULL))")
    org.springframework.data.domain.Page<Product> findByKeywordAndStatus(@Param("keyword") String keyword, @Param("status") String status, org.springframework.data.domain.Pageable pageable);

    @Query("SELECT p FROM Product p WHERE p.deleted = false AND p.category = :category AND p.id <> :id")
    java.util.List<Product> findTop4ByCategoryAndIdNot(@Param("category") com.example.demo.model.Category category, @Param("id") Long id);

    java.util.List<Product> findByDeletedFalse(org.springframework.data.domain.Sort sort);
    org.springframework.data.domain.Page<Product> findByDeletedFalse(org.springframework.data.domain.Pageable pageable);
    java.util.List<Product> findByDeletedFalse();

    @Query("SELECT p, COALESCE(SUM(od.quantity), 0) as totalSold, COALESCE(SUM(od.quantity * od.price), 0) as totalRevenue " +
           "FROM Product p LEFT JOIN OrderDetail od ON p.id = od.product.id " +
           "WHERE p.deleted = false " +
           "GROUP BY p " +
           "ORDER BY totalSold DESC, p.id DESC")
    java.util.List<Object[]> findTopSellingProductsWithStats(org.springframework.data.domain.Pageable pageable);

    @Query("SELECT p FROM Product p WHERE p.deleted = false ORDER BY p.stockQuantity DESC, p.id DESC")
    java.util.List<Product> findMostStockedProducts(org.springframework.data.domain.Pageable pageable);

    @Query("SELECT p FROM Product p WHERE p.deleted = false AND p.id NOT IN (SELECT DISTINCT od.product.id FROM OrderDetail od) ORDER BY p.id DESC")
    java.util.List<Product> findUnsoldProducts();
}