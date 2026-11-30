package com.example.demo.model;

import jakarta.persistence.*;
import lombok.*;

import java.util.List;

@Setter @Getter
@RequiredArgsConstructor
@AllArgsConstructor
@Entity @Table(name = "products")
public class Product {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String name;
    private double price;
    private int stockQuantity; // Tự động trừ khi đặt hàng thành công
    @Column(columnDefinition = "TEXT")
    private String description;
    
    private String material; // Dây da, Thép, Cao su, v.v.
    private String status; // Đang bán, Hết hàng, Ngưng bán

    @Column(nullable = false)
    private boolean deleted = false;

    @ManyToOne @JoinColumn(name = "brand_id")
    private Brand brand;

    @ManyToOne @JoinColumn(name = "category_id")
    private Category category;

    @ManyToMany
    @JoinTable(name = "product_promotions",
            joinColumns = @JoinColumn(name = "product_id"),
            inverseJoinColumns = @JoinColumn(name = "promotion_id"))
    private List<Promotion> promotions;
    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<ProductImage> images;

    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<ProductSpecification> specifications;

    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<Review> reviews;

    // Helper methods to calculate active promotion and discounted price
    public Promotion getActivePromotion() {
        if (promotions == null || promotions.isEmpty()) {
            return null;
        }
        java.time.LocalDate now = java.time.LocalDate.now();
        Promotion bestPromotion = null;
        for (Promotion p : promotions) {
            if (!p.isExpired() && 
                (p.getStartDate() == null || !p.getStartDate().isAfter(now)) && 
                (p.getEndDate() == null || !p.getEndDate().isBefore(now))) {
                if (bestPromotion == null || p.getDiscountPercent() > bestPromotion.getDiscountPercent()) {
                    bestPromotion = p;
                }
            }
        }
        return bestPromotion;
    }

    public boolean hasActivePromotion() {
        return getActivePromotion() != null;
    }

    public double getDiscountedPrice() {
        Promotion activePromo = getActivePromotion();
        if (activePromo != null) {
            return price * (100 - activePromo.getDiscountPercent()) / 100.0;
        }
        return price;
    }
}