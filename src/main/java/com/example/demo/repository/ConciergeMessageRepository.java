package com.example.demo.repository;

import com.example.demo.model.ConciergeMessage;
import com.example.demo.model.Customer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface ConciergeMessageRepository extends JpaRepository<ConciergeMessage, Long> {
    List<ConciergeMessage> findByCustomerOrderByTimestampAsc(Customer customer);

    @Query("SELECT m.customer FROM ConciergeMessage m GROUP BY m.customer ORDER BY MAX(m.timestamp) DESC")
    List<Customer> findActiveChatCustomers();

    long countByCustomerAndSenderAndReadByCustomerFalse(Customer customer, String sender);
}
