package com.example.demo.repository;

import com.example.demo.model.Order;
import com.example.demo.model.OrderDetail;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {
    boolean existsByShippingAddressAndStatus(com.example.demo.model.ShippingAddress address, String status);
    java.util.List<Order> findByCustomerAndStatusOrderByOrderDateDesc(com.example.demo.model.Customer customer, String status);
    java.util.List<Order> findByCustomerOrderByOrderDateDesc(com.example.demo.model.Customer customer);


    @Query("SELECT SUM(o.totalAmount) FROM Order o WHERE o.status = 'Đã nhận hàng'")
    Double sumTotalAmount();

    @Query("SELECT COUNT(o) FROM Order o WHERE o.status = 'Chờ xác nhận'")
    Long countPendingOrders();

    @Query("SELECT SUM(o.totalAmount) FROM Order o WHERE o.orderDate >= :startDate AND o.orderDate <= :endDate AND o.status = 'Đã nhận hàng'")
    Double sumRevenueBetween(@Param("startDate") java.time.LocalDateTime startDate, @Param("endDate") java.time.LocalDateTime endDate);

    @Query("SELECT COUNT(o) FROM Order o WHERE o.orderDate >= :startDate AND o.orderDate <= :endDate")
    Long countOrdersBetween(@Param("startDate") java.time.LocalDateTime startDate, @Param("endDate") java.time.LocalDateTime endDate);

    java.util.List<Order> findAllByOrderDateBetweenOrderByOrderDateDesc(java.time.LocalDateTime startDate, java.time.LocalDateTime endDate);

    @Query("SELECT FUNCTION('DATE', o.orderDate) as d, SUM(o.totalAmount) FROM Order o WHERE o.orderDate >= :startDate AND o.orderDate <= :endDate AND o.status = 'Đã nhận hàng' GROUP BY d ORDER BY d ASC")
    java.util.List<Object[]> sumRevenueByDay(@Param("startDate") java.time.LocalDateTime startDate, @Param("endDate") java.time.LocalDateTime endDate);

    @Query("SELECT FUNCTION('MONTH', o.orderDate) as m, FUNCTION('YEAR', o.orderDate) as y, SUM(o.totalAmount) FROM Order o WHERE o.orderDate >= :startDate AND o.orderDate <= :endDate AND o.status = 'Đã nhận hàng' GROUP BY y, m ORDER BY y ASC, m ASC")
    java.util.List<Object[]> sumRevenueByMonth(@Param("startDate") java.time.LocalDateTime startDate, @Param("endDate") java.time.LocalDateTime endDate);

    @Query("SELECT DISTINCT o FROM Order o LEFT JOIN FETCH o.customer LEFT JOIN FETCH o.orderDetails od LEFT JOIN FETCH od.product ORDER BY o.orderDate DESC")
    java.util.List<Order> findRecentOrders(org.springframework.data.domain.Pageable pageable);

    @Query("SELECT o.customer, SUM(o.totalAmount) as totalSpent " +
           "FROM Order o " +
           "WHERE FUNCTION('MONTH', o.orderDate) = :month AND FUNCTION('YEAR', o.orderDate) = :year " +
           "AND o.status = 'Đã nhận hàng' " +
           "GROUP BY o.customer " +
           "ORDER BY totalSpent DESC")
    java.util.List<Object[]> findTopCustomersByMonth(@Param("month") int month, @Param("year") int year, org.springframework.data.domain.Pageable pageable);

    @Query("SELECT o FROM Order o WHERE (:status IS NULL OR :status = '' OR :status = 'All' OR o.status = :status) " +
           "AND (:filterMonth IS NULL OR FUNCTION('MONTH', o.orderDate) = :filterMonth) " +
           "AND (:filterYear IS NULL OR FUNCTION('YEAR', o.orderDate) = :filterYear)")
    org.springframework.data.domain.Page<Order> findByStatusFilter(
        @Param("status") String status, 
        @Param("filterMonth") Integer filterMonth, 
        @Param("filterYear") Integer filterYear, 
        org.springframework.data.domain.Pageable pageable);

    @Query("SELECT o FROM Order o WHERE (:status IS NULL OR :status = '' OR :status = 'All' OR o.status = :status) " +
           "AND (:filterMonth IS NULL OR FUNCTION('MONTH', o.orderDate) = :filterMonth) " +
           "AND (:filterYear IS NULL OR FUNCTION('YEAR', o.orderDate) = :filterYear) " +
           "ORDER BY o.orderDate DESC")
    java.util.List<Order> findByStatusExport(
        @Param("status") String status,
        @Param("filterMonth") Integer filterMonth, 
        @Param("filterYear") Integer filterYear);

    @Query("SELECT o.customer, COUNT(o) as orderCount, SUM(o.totalAmount) as totalSpent " +
           "FROM Order o " +
           "WHERE o.status = 'Đã nhận hàng' " +
           "GROUP BY o.customer " +
           "ORDER BY totalSpent DESC")
    java.util.List<Object[]> findTopCustomersGlobal(org.springframework.data.domain.Pageable pageable);
}