package com.example.jwt_demo.controller;

import com.example.jwt_demo.Entity.CustomProduct;
import com.example.jwt_demo.Entity.Orders;
import com.example.jwt_demo.Entity.Product;
import com.example.jwt_demo.Entity.ProductMultiple;
import com.example.jwt_demo.Enums.Warnings;
import com.example.jwt_demo.GlobalExseptions.Exseptions.ValidationException;
import com.example.jwt_demo.repository.MultipleProductRepository;
import com.example.jwt_demo.repository.ProductRepository;
import com.example.jwt_demo.security.CustomUserDetails;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

@Service
public class Common {


    @Autowired
    ProductRepository productRepository;

    @Autowired
    MultipleProductRepository multipleProductRepository;

    public CustomUserDetails getUserData(){

        try {
            CustomUserDetails user =
                    (CustomUserDetails) SecurityContextHolder
                            .getContext()
                            .getAuthentication()
                            .getPrincipal();
            return user;
        } catch (Exception e) {
            return null;
        }
    }

    public Double calculatePrice(Double price, double discount) {
        return Math.round((price - (price * (discount / 100))) * 100.0) / 100.0;
    }


    public void calculateTotalOrderPrice(Orders order, Orders newOrder){


        if(order.getProductsData() == null || order.getProductsData().isEmpty()){
            throw new ValidationException("No products are added please add products to continue", Warnings.ERROR);
        }
        else{

            Double totalPrice = 0.0;



            for(var s : order.getProductsData()){




                if(s.getCustomProduct() != null){
                    CustomProduct customProduct = s.getCustomProduct();
                    totalPrice += s.getAmountOfProduct() * calculatePrice(customProduct.getPrice(),0.0);
                }
                if(s.getProduct() != null){
                    Product product = productRepository.findById(s.getProduct().getId()).orElseThrow();
                    totalPrice+= s.getAmountOfProduct() * calculatePrice(product.getPrice(),product.getDiscount());
                }
                if(s.getProductMultiple() != null){
                    ProductMultiple productMultiple = multipleProductRepository.findById(s.getProductMultiple().getId()).orElseThrow();
                    totalPrice+= s.getAmountOfProduct() * calculatePrice(productMultiple.getPrice(),productMultiple.getDiscount());
                }





            }
            newOrder.setTotalPrice(totalPrice);


        }


    }

}
