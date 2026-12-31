package com.example.jwt_demo.repository;

import com.example.jwt_demo.DTOS.User.OrdersOfUsers;
import com.example.jwt_demo.Entity.UserOrders;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface UserOrderRepository extends JpaRepository<UserOrders,Long> {


    @Query("""

       SELECT new com.example.jwt_demo.DTOS.User.OrdersOfUsers(
           co.orders.id,
           o.orderStatus,
           o.totalPrice,
           COUNT(op.id),
           o.created,
           o.estimatedDueDate,
           o.Finished
           )
           
       FROM UserOrders co
       JOIN co.orders o
       LEFT JOIN o.productsData op
       
       where o.orderPlacedBy.id = :userId
       
       GROUP BY
           co.orders.id,
           o.orderStatus,
           o.totalPrice,
           o.estimatedDueDate


""")
    List<OrdersOfUsers> userOrdersList(Long userId);


}
