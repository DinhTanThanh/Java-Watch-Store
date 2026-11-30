package com.example.demo.repository;

import com.example.demo.model.Customer;
import com.example.demo.model.Product;
import com.example.demo.model.WishlistItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface WishlistItemRepository extends JpaRepository<WishlistItem, Long> {
    List<WishlistItem> findByCustomer(Customer customer);
    Optional<WishlistItem> findByCustomerAndProduct(Customer customer, Product product);
    void deleteByCustomerAndProduct(Customer customer, Product product);
}
