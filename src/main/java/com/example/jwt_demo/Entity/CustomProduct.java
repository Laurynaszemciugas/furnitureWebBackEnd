package com.example.jwt_demo.Entity;

import com.example.jwt_demo.Common.Annotations.RequiredField;
import com.example.jwt_demo.Entity.ProductJoin.ProductFinishSteps;
import com.example.jwt_demo.Entity.ProductJoin.ProductMaterials;
import com.example.jwt_demo.Enums.MaterialType;
import com.example.jwt_demo.Enums.Stock;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Entity
public class CustomProduct {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String uuid;
    private String color;

    @Enumerated(EnumType.STRING)
    private MaterialType materialType;

    private String productName;
    private String productDescription;
    private String notes;
    private Double width;
    private Double height;
    private Double depth;

    private Double price;

    @Enumerated(EnumType.STRING)
    private Stock stock;
    private Long stockQuantity;
    private Long lowStockThreshold;

    @OneToMany(mappedBy = "customProduct",cascade = CascadeType.ALL, fetch = FetchType.LAZY , orphanRemoval = true)
    private List<ProductImageData> images = new ArrayList<>();

    @OneToMany(mappedBy = "customProduct",cascade = CascadeType.ALL, fetch = FetchType.LAZY , orphanRemoval = true)
    private List<ProductMaterials> materials = new ArrayList<>();

    @OneToMany(mappedBy = "customProduct",cascade = CascadeType.ALL, fetch = FetchType.LAZY , orphanRemoval = true)
    private List<ProductFinishSteps> productFinishSteps = new ArrayList<>();

    @ManyToOne
    @JoinColumn(name = "user_id")
    private User user;

    @CreationTimestamp
    private LocalDateTime created;

}
