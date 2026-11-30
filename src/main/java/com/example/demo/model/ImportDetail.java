package com.example.demo.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;

@Setter
@Getter
@RequiredArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "import_details")
public class ImportDetail {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long importDetailId;
    private int quantity;
    private double price;

    @ManyToOne @JoinColumn(name = "import_id")
    private Import importHistory;

    @ManyToOne @JoinColumn(name = "product_id")
    private Product product;
}