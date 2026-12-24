package com.example.jwt_demo.repository;

import com.example.jwt_demo.DTOS.StockMovement.StockMovementGrid;
import com.example.jwt_demo.Entity.StockMovement;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface StockMovementRepository extends JpaRepository<StockMovement,Long> {



@Query("""
    SELECT new com.example.jwt_demo.DTOS.StockMovement.StockMovementGrid(
    
     st.created, m.materialName, st.type, st.amountTakeAdd,st.balance,st.user)
     
     
    FROM StockMovement st
    
    Join Materials m ON m.id = st.materials.id
    WHERE st.user.id = :id
     and st.created >= :dateFrom
      AND st.created <= :dateTo
    ORDER BY st.created DESC

""")

List<StockMovementGrid> stockMovementHistory(@Param("dateFrom") LocalDateTime dateFrom,
                                             @Param("dateTo") LocalDateTime dateTo, Pageable pageable,
                                             Long id);



    @Query("""
    SELECT new com.example.jwt_demo.DTOS.StockMovement.StockMovementGrid(
        st.created,
        m.materialName,
        st.type,
        st.amountTakeAdd,
        st.balance,
        st.user
    )
    FROM StockMovement st
    JOIN Materials m ON m.id = st.materials.id
    WHERE st.materials.id = :id
      AND (:from IS NULL OR st.created >= :from)
      AND (:to IS NULL OR st.created <= :to)
    ORDER BY st.created DESC
""")
    List<StockMovementGrid> stockMovementHistoryAll(
            @Param("id") Long id,
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to,
            Pageable pageable
    );


    @Query("""
    SELECT
        CASE
            WHEN COUNT(st.id) = 0 THEN 1
            ELSE CEIL(COUNT(st.id) * 1.0 / :pageCount)
        END
    FROM StockMovement st
    WHERE st.materials.id = :id
      AND (:from IS NULL OR st.created >= :from)
      AND (:to IS NULL OR st.created <= :to)
""")
    Long stockMovementHistoryAllPages(
            @Param("id") Long id,
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to,
            @Param("pageCount") int pageCount
    );





}
