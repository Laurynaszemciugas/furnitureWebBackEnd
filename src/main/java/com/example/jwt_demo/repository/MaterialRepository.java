package com.example.jwt_demo.repository;

import com.example.jwt_demo.DTOS.Common.GraphDataDateValue;
import com.example.jwt_demo.DTOS.Common.MiniStatHolder;
import com.example.jwt_demo.DTOS.Common.ReportMiniStatHolder;
import com.example.jwt_demo.DTOS.DashBoard.ActivityFeedModel;
import com.example.jwt_demo.DTOS.DashBoard.DashBoardMaterialStock;
import com.example.jwt_demo.DTOS.DashBoard.DashBoardMaterialUsageInfo;
import com.example.jwt_demo.DTOS.DashBoard.MaterialLowNo;
import com.example.jwt_demo.DTOS.Material.*;
import com.example.jwt_demo.DTOS.Order.OrderReportPieChart;
import com.example.jwt_demo.DTOS.Product.ComboBoxMaterial;
import com.example.jwt_demo.Entity.Materials;
import com.example.jwt_demo.Enums.*;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

public interface MaterialRepository extends JpaRepository<Materials,Long> {







    @Modifying
    @Transactional
    @Query(value = """

     UPDATE `bpfurniture`.`materials` m
    SET `stock` = Case
                                                          
    When m.in_stock = 0 then 'No_Stock'
    When m.in_stock > m.min_thres_hold then 'In_Stock'
    When m.in_stock <= m.min_thres_hold then 'Low_Stock'
                                                          
                                                          
     End
                                                          
    WHERE `user_id` = :userId;
    """, nativeQuery = true)
    void recalculteStockJustAccordingToLowThreAndStock(@Param("userId") Long userId);



    @Query("SELECT new com.example.jwt_demo.DTOS.Product.ComboBoxMaterial(m.id, m.materialName) " +
            "FROM Materials m " +
            "WHERE m.user.id = :id")
    List<ComboBoxMaterial> getAllMaterialNames(@Param("id") Long id);

    @Query("SELECT new com.example.jwt_demo.DTOS.Product.ComboBoxMaterial(m.id, m.materialName) " +
            "FROM Materials m ")
    List<ComboBoxMaterial> getAllMaterialNamesNoId();


    @Query(""" 
    SELECT  m
            FROM Materials m 
            WHERE m.user.id = :employeeId  """)
    List<Materials> getAllMaterials(Long employeeId);


    @Query(""" 
    SELECT  m
            FROM Materials m 
            WHERE m.enabled = 'ACTIVE' AND m.materialUrl IS NOT NULL  """)
    List<Materials> getAllUsableMaterials();

    @Query("""

    SELECT m FROM Materials m where m.id = :materialID and m.user.id = :id

""")
    Materials findByMaterialName(@Param("materialID") Long materialID, @Param("id") Long id);



    @Query("""
SELECT new com.example.jwt_demo.DTOS.Material.MaterialBriefDto(
    
    m.id,
    mid.imageUrl,
    m.materialName,
    m.description,
    m.enabled,
    m.materialType,
    m.stock,
    m.inStock,
    m.minThresHold,
    m.reserved,
    
    m.deliveryDate,
    
    m.unit,
    m.materialFinishType,
    m.materialTextures,
    
    m.unitPrice,
    m.created
)
FROM Materials m
LEFT JOIN MaterialImageData mid 
    ON mid.materials.id = m.id 
   AND mid.imageLogic = 'Main'
 WHERE m.user.id = :id
  and (:materialTypeChoice IS NULL OR m.materialType = :materialTypeChoice)
  AND (:enabled IS NULL OR m.enabled = :enabled)
  AND (:stockAmountChoice IS NULL OR m.inStock = :stockAmountChoice)
  AND (:minThresholdChoice IS NULL OR m.minThresHold = :minThresholdChoice)
  AND (:unitPriceChoice IS NULL OR m.unitPrice = :unitPriceChoice)
  AND (:fromDateChoice IS NULL OR m.created >= :fromDateChoice)
  AND (:todDateChoice IS NULL OR m.created <= :todDateChoice)
  AND (:stockChoice IS NULL OR m.stock = :stockChoice)
  AND (
        :promtChoice IS NULL OR
        LOWER(m.materialName) LIKE LOWER(CONCAT('%', :promtChoice, '%')) OR
        LOWER(m.description) LIKE LOWER(CONCAT('%', :promtChoice, '%')) OR
        LOWER(CONCAT(m.materialName, ' ', m.description))
            LIKE LOWER(CONCAT('%', :promtChoice, '%'))
      )
""")
    List<MaterialBriefDto> getExistingMaterialDataForFeed(
            @Param("materialTypeChoice") MaterialType materialTypeChoice,
            @Param("enabled") ActiveInactive enabled,
            @Param("stockAmountChoice") Long stockAmountChoice,
            @Param("minThresholdChoice") Long minThresholdChoice,
            @Param("unitPriceChoice") Double unitPriceChoice,
            @Param("fromDateChoice") LocalDateTime fromDateChoice,
            @Param("todDateChoice") LocalDateTime todDateChoice,
            @Param("stockChoice") Stock stockChoice,
            @Param("promtChoice") String promtChoice,
            Pageable pageable,
            Long id
    );


    @Query("""
SELECT
    CASE
        WHEN COUNT(DISTINCT m.id) = 0
        THEN 1
        ELSE CEIL(COUNT(DISTINCT m.id) / 5.0)
    END
FROM Materials m
LEFT JOIN MaterialImageData mid
    ON mid.materials.id = m.id
   AND mid.imageLogic = 'Main'
 WHERE m.user.id = :id
  AND(:materialTypeChoice IS NULL OR m.materialType = :materialTypeChoice)
  AND (:enabled IS NULL OR m.enabled = :enabled)
  AND (:stockAmountChoice IS NULL OR m.inStock = :stockAmountChoice)
  AND (:minThresholdChoice IS NULL OR m.minThresHold = :minThresholdChoice)
  AND (:unitPriceChoice IS NULL OR m.unitPrice = :unitPriceChoice)
  AND (:fromDateChoice IS NULL OR m.created >= :fromDateChoice)
  AND (:todDateChoice IS NULL OR m.created <= :todDateChoice)
  AND (:stockChoice IS NULL OR m.stock = :stockChoice)
  AND (
        :promtChoice IS NULL OR
        LOWER(m.materialName) LIKE LOWER(CONCAT('%', :promtChoice, '%')) OR
        LOWER(m.description) LIKE LOWER(CONCAT('%', :promtChoice, '%')) OR
        LOWER(CONCAT(m.materialName, ' ', m.description))
            LIKE LOWER(CONCAT('%', :promtChoice, '%'))
      )
""")
    Long getTotalPages(
            MaterialType materialTypeChoice,
            ActiveInactive enabled,
            Long stockAmountChoice,
            Long minThresholdChoice,
            Double unitPriceChoice,
            LocalDateTime fromDateChoice,
            LocalDateTime todDateChoice,
            Stock stockChoice,
            String promtChoice,
            Long id
    );



    @Query("""

            SELECT new com.example.jwt_demo.DTOS.Common.MiniStatHolder(
            count(m.id),
            SUM(CASE WHEN m.enabled = 'ACTIVE' THEN 1 ELSE 0 END),
            SUM(CASE WHEN m.enabled = 'INACTIVE' THEN 1 ELSE 0 END),
            SUM(CASE WHEN m.created >= :fromDate AND m.created <= :toDate THEN 1 ELSE 0 END))
            
            
         
            FROM Materials m
            
             WHERE m.user.id = :id


""")
    MiniStatHolder getMaterialMiniStats(@Param("fromDate")LocalDateTime fromDate, @Param("toDate")LocalDateTime toDate, Long id);


    // report page stuff

    @Query("""
    SELECT new com.example.jwt_demo.DTOS.Common.ReportMiniStatHolder(

        COUNT(DISTINCT o.id) FILTER (
            WHERE o.created >= :currentFrom
              AND o.created <= :currentTo
        ),

        COUNT(DISTINCT o.id) FILTER (
            WHERE o.created >= :previousFrom
              AND o.created <= :previousTo
        ),
        
        
            COUNT(DISTINCT o.id) FILTER (
            WHERE o.created >= :currentFrom
              AND o.created <= :currentTo
              AND o.stock = 'In_Stock'
        ),

        COUNT(DISTINCT o.id) FILTER (
            WHERE o.created >= :previousFrom
              AND o.created <= :previousTo
              AND o.stock = 'In_Stock'
        ),
        

        COUNT(DISTINCT o.id) FILTER (
            WHERE o.created >= :currentFrom
              AND o.created <= :currentTo
              AND o.stock = 'Low_Stock'
        ),

        COUNT(DISTINCT o.id) FILTER (
            WHERE o.created >= :previousFrom
              AND o.created <= :previousTo
              AND o.stock = 'Low_Stock'
        ),



        COALESCE(
            SUM(o.unitPrice * o.inStock) FILTER (
                WHERE o.created >= :currentFrom
                  AND o.created <= :currentTo
            ),
            0.0
        ),

        COALESCE(
            SUM(o.unitPrice * o.inStock) FILTER (
                WHERE o.created >= :previousFrom
                  AND o.created <= :previousTo
            ),
            0.0
        )

    )
    FROM Materials o
    
      WHERE o.user.id = :id
     and o.created >= :previousFrom
      AND o.created <= :currentTo
""")
    ReportMiniStatHolder getProductMiniStats(
            @Param("currentFrom") LocalDateTime currentFrom,
            @Param("currentTo") LocalDateTime currentTo,
            @Param("previousFrom") LocalDateTime previousFrom,
            @Param("previousTo") LocalDateTime previousTo,
            Long id
    );

    @Query("""
    SELECT new com.example.jwt_demo.DTOS.Material.MaterialReportPieChart(
        COALESCE(SUM(CASE
            WHEN o.stock = 'In_Stock' THEN 1L ELSE 0L
        END), 0),

        COALESCE(SUM(CASE
            WHEN o.stock = 'Low_Stock' THEN 1L ELSE 0L
        END), 0),

        COALESCE(SUM(CASE
            WHEN o.stock = 'No_Stock' THEN 1L ELSE 0L
        END), 0)

    )
    FROM Materials o
     WHERE o.user.id = :id
      and o.created >= :dateFrom
      AND o.created <= :dateTo
""")
    MaterialReportPieChart MaterialReportPieChart(
            @Param("dateFrom") LocalDateTime dateFrom,
            @Param("dateTo") LocalDateTime dateTo,
            Long id
    );


    @Query("""
SELECT new com.example.jwt_demo.DTOS.Common.GraphDataDateValue(
     Date(o.created), sum(op.amountOfProduct * (pm.amountUsed * pm.unitPrice))
)
 FROM Orders o
    
    Join productsData op ON op.order.id = o.id
    Join ProductMaterials pm ON pm.product.id = op.product.id
 WHERE o.user.id = :id
  and o.created >= :dateFrom
  AND o.created <= :dateTo
GROUP BY DATE(o.created)
ORDER BY DATE(o.created)
""")
    List<GraphDataDateValue> productReportLineBar(
            @Param("dateFrom") LocalDateTime dateFrom,
            @Param("dateTo") LocalDateTime dateTo,
            Long id
    );


    @Query("""

    SELECT new com.example.jwt_demo.DTOS.Material.MaterialLowStockGrid(
     m.id, m.materialName, m.inStock, m.minThresHold, m.stock)
     FROM Materials m
     
      WHERE m.user.id = :id
       and m.stock = 'Low_Stock'
  
    and m.created >= :dateFrom
      AND m.created <= :dateTo
    

""")
    List<MaterialLowStockGrid> getProductLowFeed(@Param("dateFrom") LocalDateTime dateFrom,
                                                 @Param("dateTo") LocalDateTime dateTo,
                                                 Pageable pageable,
                                                 Long id);


    @Query("""
SELECT new com.example.jwt_demo.DTOS.Material.MaterialInfo(
    m.id,
    mid.imageUrl,
    m.materialName,
    m.unitPrice,
    m.inStock,
    COALESCE(SUM(pm.amountUsed), 0)
)
FROM Materials m

LEFT JOIN images mid
    ON mid.materials.id = m.id
    AND mid.imageLogic = 'Main'

LEFT JOIN ProductMaterials pm
    ON pm.materials.id = m.id

WHERE m.user.id = :id
AND (
    :prompt IS NULL
    OR LOWER(m.materialName) LIKE LOWER(CONCAT('%', :prompt, '%'))
    OR CAST(m.unitPrice AS string) LIKE CONCAT('%', :prompt, '%')
)

GROUP BY
    m.id,
    mid.imageUrl,
    m.materialName,
    m.unitPrice,
    m.inStock
""")
    List<MaterialInfo> getMaterialInfo(
            Long id,
            String prompt
    );


    @Query("""
SELECT new com.example.jwt_demo.DTOS.Material.MaterialInfo(
    m.id,
    mid.imageUrl,
    m.materialName,
    m.unitPrice,
    m.inStock,
    COALESCE(SUM(pm.amountUsed), 0)
)
FROM Materials m
LEFT JOIN m.images mid
    ON mid.imageLogic = 'Main'
LEFT JOIN ProductMaterials pm
    ON pm.materials.id = m.id
    AND pm.product.id = :productId
WHERE m.user.id = :userId
  AND m.id = :id
GROUP BY
    m.id,
    mid.imageUrl,
    m.materialName,
    m.unitPrice,
    m.inStock
""")
    MaterialInfo getMaterialInfoAccordingToId(
            Long id,
            Long userId,
            Long productId
    );

    @Query("""
SELECT new com.example.jwt_demo.DTOS.Material.MaterialInfo(
    m.id,
    mid.imageUrl,
    m.materialName,
    m.unitPrice,
    m.inStock,
    COALESCE(SUM(pm.amountUsed), 0)
)
FROM Materials m
LEFT JOIN m.images mid
    ON mid.imageLogic = 'Main'
LEFT JOIN ProductMaterials pm
    ON pm.materials.id = m.id
WHERE m.user.id = :userId
  AND m.id = :id
GROUP BY
    m.id,
    mid.imageUrl,
    m.materialName,
    m.unitPrice,
    m.inStock
""")
    MaterialInfo getMaterialInfoAccordingToIdNoProduct(
            Long id,
            Long userId
    );



    // dashboard

    @Query("""
    SELECT new com.example.jwt_demo.DTOS.DashBoard.DashBoardMaterialStock(
        COALESCE(SUM(CASE
            WHEN o.stock = 'Low_Stock' THEN 1L ELSE 0L
        END), 0),

        COALESCE(SUM(CASE
            WHEN o.stock = 'No_Stock' THEN 1L ELSE 0L
        END), 0)

    )
    FROM Materials o
    WHERE o.user.id = :id
     AND o.created >= :dateFrom
      AND o.created < :dateTo
""")
    DashBoardMaterialStock dashboardMiniStat(
            @Param("dateFrom") LocalDateTime dateFrom,
            @Param("dateTo") LocalDateTime dateTo,
            Long id
    );


    @Query("""
    SELECT new com.example.jwt_demo.DTOS.DashBoard.DashBoardMaterialUsageInfo(
        (
            SELECT m2.materialName
            FROM Materials m2
            WHERE m2.created >= :from
              AND m2.created < :to
            GROUP BY m2.materialName
            ORDER BY SUM(m2.inStock) DESC
            LIMIT 1
        ),
        COALESCE(SUM(m.inStock), 0),
        COALESCE(SUM(m.inStock * m.unitPrice), 0.0),
        0.0
    )
    FROM Materials m
    WHERE m.user.id = :id
         AND m.created >= :from
      AND m.created <= :to
    """)
    DashBoardMaterialUsageInfo getCurrentMonthMaterialUsage(
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to,
            Long id
    );



    @Query("""
    SELECT new com.example.jwt_demo.DTOS.DashBoard.MaterialLowNo(
    
    
    s.id,
    s.materialName,
    s.inStock,
    s.minThresHold,
    s.unitPrice
    
    )
    FROM Materials s
    WHERE s.user.id = :userId and s.stock = 'Low_Stock' or s.stock = 'No_Stock'
""")
    List<MaterialLowNo> getMaterialLowNoStock(Long userId);


    // ======================================================
    // related prodcuts for the material main page quick action product view
    //==========================================================
    @Query(value = """
    SELECT
        p.id,
        p.product_name,
        p.category,
        pm.amount_used,
        pim.image_url,
        FALSE,
        COALESCE(p.multiple_items, FALSE)
    FROM product_materials pm
    JOIN products p ON p.id = pm.product_id
    LEFT JOIN product_image_data pim
        ON pim.product_id = p.id
        AND pim.image_logic = 'Main'
    WHERE pm.material_id = :materialId
      AND (:prompt IS NULL OR LOWER(p.product_name) LIKE LOWER(CONCAT('%', :prompt, '%')))

    UNION ALL

    SELECT
        p.id,
        p.product_name,
        p.category,
        pm.amount_used,
        pim.image_url,
        FALSE,
        TRUE
    FROM product_materials pm
    JOIN product_multiple p ON p.id = pm.product_multiple_id
    LEFT JOIN product_image_data pim
        ON pim.product_multiple_id = p.id
        AND pim.image_logic = 'Main'
    WHERE pm.material_id = :materialId
      AND (:prompt IS NULL OR LOWER(p.product_name) LIKE LOWER(CONCAT('%', :prompt, '%')))

    UNION ALL

    SELECT
        p.id,
        p.product_name,
        NULL,
        pm.amount_used,
        pim.image_url,
        TRUE,
        FALSE
    FROM product_materials pm
    JOIN custom_product p ON p.id = pm.custom_product_id
    LEFT JOIN product_image_data pim
        ON pim.custom_product_id = p.id
        AND pim.image_logic = 'Main'
    WHERE pm.material_id = :materialId
      AND (:prompt IS NULL OR LOWER(p.product_name) LIKE LOWER(CONCAT('%', :prompt, '%')))
    """, nativeQuery = true)
    List<Object[]> getRelatedProductsAccordingToMaterial(
            @Param("materialId") Long materialId,
            @Param("prompt") String prompt,
            Pageable pageable
    );


    // ======================================================
    // related prodcuts for the material main page quick action product view
    //==========================================================
    @Query(value = """
    SELECT
        CASE
            WHEN COUNT(*) = 0 THEN 1
            ELSE CEIL(COUNT(*) / :pageCount)
        END
    FROM (
        SELECT p.id
        FROM product_materials pm
        JOIN products p ON p.id = pm.product_id
        WHERE pm.material_id = :materialId
          AND (
              :prompt IS NULL
              OR LOWER(p.product_name) LIKE LOWER(CONCAT('%', :prompt, '%'))
          )

        UNION ALL

        SELECT p.id
        FROM product_materials pm
        JOIN product_multiple p ON p.id = pm.product_multiple_id
        WHERE pm.material_id = :materialId
          AND (
              :prompt IS NULL
              OR LOWER(p.product_name) LIKE LOWER(CONCAT('%', :prompt, '%'))
          )

        UNION ALL

        SELECT p.id
        FROM product_materials pm
        JOIN custom_product p ON p.id = pm.custom_product_id
        WHERE pm.material_id = :materialId
          AND (
              :prompt IS NULL
              OR LOWER(p.product_name) LIKE LOWER(CONCAT('%', :prompt, '%'))
          )

    ) AS related_products
    """, nativeQuery = true)
    Long getRelatedProductsPages(
            @Param("materialId") Long materialId,
            @Param("prompt") String prompt,
            @Param("pageCount") int pageCount
    );


    @Query(value = """
    SELECT
        DATE_FORMAT(created, '%Y-%m-%d %H:%i') AS dateLabel,
        price AS value
    FROM material_price_tracker
    WHERE YEAR(created) = YEAR(CURRENT_DATE) and materials_id = :id
    ORDER BY created ASC
    """, nativeQuery = true)
    List<Object[]> getCurrentYearRecordedPrices(Long id);


    @Query(value = """
    SELECT
        DATE_FORMAT(t.created, '%Y-%m-%d') AS dateLabel,
        t.price AS value
    FROM material_price_tracker t
    INNER JOIN (
        SELECT
            DATE(created) AS day_date,
            MAX(created) AS max_created
        FROM material_price_tracker
        WHERE YEAR(created) = YEAR(CURRENT_DATE)
        GROUP BY DATE(created)
    ) latest
        ON DATE(t.created) = latest.day_date
       AND t.created = latest.max_created
    WHERE YEAR(t.created) = YEAR(CURRENT_DATE) and t.materials_id = :id
    ORDER BY t.created ASC
    """, nativeQuery = true)
    List<Object[]> getCurrentYearDailyPrices(Long id);


    @Query(value = """
    SELECT
        CAST(yr AS CHAR) AS dateLabel,
        AVG(price) AS avgPrice
    FROM (
        SELECT
            YEAR(created) AS yr,
            price
        FROM material_price_tracker
            where materials_id = :id
    ) AS yearly_rows
        
    GROUP BY yr
    ORDER BY yr ASC
    """, nativeQuery = true)
    List<Object[]> getAllYearsMinAvgMax(Long id);




}
