package com.example.jwt_demo.DTOS.User;

import com.example.jwt_demo.Enums.OrderStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class OrdersOfUsers {

    private Long id;
    private OrderStatus orderStatus;
    private Double price;
    private Long uniqueProduct;
    private LocalDateTime created;
    private LocalDateTime dueDate;
    private LocalDateTime finished;


}
