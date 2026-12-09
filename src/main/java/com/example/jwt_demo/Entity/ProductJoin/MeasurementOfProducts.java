package com.example.jwt_demo.Entity.ProductJoin;

import com.example.jwt_demo.Entity.Product;
import com.example.jwt_demo.Entity.ProductMultiple;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Entity
public class MeasurementOfProducts {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Double length;
    private Double height;
    private Double depth;
    private Long unit;

    private Double price;

    @ManyToOne
    @JoinColumn(name = "product_id")
    @JsonIgnore
    private Product product;

    @ManyToOne
    @JoinColumn(name = "product_multiple_id")
    @JsonIgnore
    private ProductMultiple productMultiple;



    @CreationTimestamp
    private LocalDateTime created;


}
