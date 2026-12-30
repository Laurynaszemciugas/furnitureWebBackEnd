package com.example.jwt_demo.repository;

import com.example.jwt_demo.Entity.UserOrders;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface UserOrderRepository extends JpaRepository<UserOrders,Long> {




}
