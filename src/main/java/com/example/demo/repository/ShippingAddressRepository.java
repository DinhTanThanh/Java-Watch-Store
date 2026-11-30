package com.example.demo.repository;

import com.example.demo.model.Customer;
import com.example.demo.model.ShippingAddress;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ShippingAddressRepository extends JpaRepository<ShippingAddress, Long> {
    List<ShippingAddress> findByCustomer(Customer customer);
    List<ShippingAddress> findByCustomerAndIsDefaultTrue(Customer customer);
}
