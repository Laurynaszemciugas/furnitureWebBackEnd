package com.example.jwt_demo.DTOS.Material;

import com.example.jwt_demo.Entity.Product;
import com.example.jwt_demo.Entity.ProductMultiple;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class MaterialConfirmationToRemove {

    private String title;
    private String message;
    private Long id;
    private List<Product> effectedProducts;
    private List<ProductMultiple> effectMultiProducts;


}
