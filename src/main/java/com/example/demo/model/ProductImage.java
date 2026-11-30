package com.example.demo.model;

import jakarta.persistence.*;
import lombok.*;

@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "product_images")
public class ProductImage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long imageId;

    @Column(nullable = false)
    private String imageUrl;

    @Column(length = 20)
    private String imageType; // 'default', 'hover', 'detail'

    private int sortOrder; // Thứ tự hiển thị

    @ManyToOne
    @JoinColumn(name = "product_id")
    private Product product;
}
