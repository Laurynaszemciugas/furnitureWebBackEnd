package com.example.jwt_demo.repository;

import com.example.jwt_demo.DTOS.Client.ClientCategorys;
import com.example.jwt_demo.DTOS.Common.GraphDataDateValue;
import com.example.jwt_demo.DTOS.Common.GraphDataLongValue;
import com.example.jwt_demo.DTOS.Common.GraphDataStringValue;
import com.example.jwt_demo.DTOS.Common.MiniStatHolder;
import com.example.jwt_demo.DTOS.Order.OrderAddProducts;
import com.example.jwt_demo.DTOS.Product.ProductLowStockList;
import com.example.jwt_demo.DTOS.Product.ProductPerformanceReport;
import com.example.jwt_demo.DTOS.Product.ProductReportPieChart;
import com.example.jwt_demo.Entity.CustomProduct;
import com.example.jwt_demo.Entity.Product;
import com.example.jwt_demo.Entity.ProductMultiple;
import com.example.jwt_demo.Enums.Category;
import com.example.jwt_demo.Enums.Stock;
import com.example.jwt_demo.Enums.Visibility;
import com.example.jwt_demo.DTOS.Product.ProductFeedModel;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product,Long> {

    Optional<Product> findById(Long id);



    @Query("""

    SELECT p
    from Product p
    where p.visibility = 'Visible' and p.status = 'Enabled'
    
       

""")
    List<Product> findAllVisibleEnabledProducts();





    @Query("""
SELECT new com.example.jwt_demo.DTOS.Product.ProductFeedModel(
    p.id,
    i.imageUrl,
    p.productName,
    p.category,
    p.price,
    CASE
        WHEN p.multipleItems = true THEN
            COALESCE(
                (
                    SELECT SUM(pm.stockQuantity)
                    FROM ProductMultiple pm
                    WHERE pm.product.id = p.id
                ),
                0
            )
        ELSE p.stockQuantity
    END,
    p.lowStockThreshold,
    p.multipleItems,
    p.discount,
    p.price - (p.price * p.discount / 100.0),
    p.visibility,

    (
        SELECT FUNCTION('GROUP_CONCAT', pm.price)
        FROM ProductMultiple pm
        WHERE pm.product.id = p.id
    ),

    (
        SELECT FUNCTION('GROUP_CONCAT', pm.discount)
        FROM ProductMultiple pm
        WHERE pm.product.id = p.id
    ),

    (
        SELECT FUNCTION('GROUP_CONCAT',  pm.stock)
        FROM ProductMultiple pm
        WHERE pm.product.id = p.id
    )
)
FROM Product p

LEFT JOIN ProductImageData i
    ON i.product.id = p.id
    AND i.imageLogic = 'Main'

WHERE p.user.id = :userId

AND (
    :visibility IS NOT NULL
    OR p.multipleItems IS NULL
    OR p.multipleItems = false
    OR NOT EXISTS (
        SELECT 1
        FROM ProductMultiple pm
        WHERE pm.product.id = p.id
    )
    OR EXISTS (
        SELECT 1
        FROM ProductMultiple pm
        WHERE pm.product.id = p.id
        AND pm.visibility = com.example.jwt_demo.Enums.Visibility.Visible
    )
)

AND (:category IS NULL OR p.category = :category)

AND (
    :stock IS NULL
    OR p.stock = :stock
    OR EXISTS (
        SELECT 1
        FROM ProductMultiple pm
        WHERE pm.product.id = p.id
        AND pm.stock = :stock
    )
)

AND (:visibility IS NULL OR p.visibility = :visibility)

AND (
    :prompt IS NULL
    OR LOWER(p.productName) LIKE LOWER(CONCAT('%', :prompt, '%'))
)

AND (:createdFrom IS NULL OR p.created >= :createdFrom)
AND (:createdTo IS NULL OR p.created <= :createdTo)

AND (
    :price IS NULL
    OR p.price <= :price
    OR EXISTS (
        SELECT 1
        FROM ProductMultiple pm
        WHERE pm.product.id = p.id
        AND pm.price <= :price
    )
)

AND (
    :discount IS NULL
    OR p.discount >= :discount
    OR EXISTS (
        SELECT 1
        FROM ProductMultiple pm
        WHERE pm.product.id = p.id
        AND pm.discount >= :discount
    )
)

AND (
    :materialId IS NULL
    OR EXISTS (
        SELECT 1
        FROM ProductMaterials pm
        WHERE pm.product.id = p.id
        AND pm.materials.id = :materialId
    )
)
""")
    List<ProductFeedModel> getAllProducts(
            @Param("category") Category category,
            @Param("stock") Stock stock,
            @Param("visibility") Visibility visibility,
            @Param("prompt") String prompt,
            @Param("createdFrom") LocalDateTime createdFrom,
            @Param("createdTo") LocalDateTime createdTo,
            @Param("price") Double price,
            @Param("discount") Long discount,
            @Param("materialId") Long materialId,
            @Param("userId") Long userId,
            Pageable pageable
    );

    @Query("""

    SELECT CASE  WHEN COUNT(p.id) = 0 THEN 1 ELSE CEIL(COUNT(p.id) / :pageCount) END
    FROM Product p
    
    
WHERE p.user.id = :userId

    
AND (:category IS NULL OR p.category = :category)
AND (:stock IS NULL OR p.stock = :stock)
AND (:visibility IS NULL OR p.visibility = :visibility)

AND (:prompt IS NULL OR LOWER(p.productName) LIKE LOWER(CONCAT('%', :prompt, '%')))

AND (:createdFrom IS NULL OR p.created >= :createdFrom)
AND (:createdTo IS NULL OR p.created <= :createdTo)

AND (:price IS NULL OR p.price <= :price)
AND (:discount IS NULL OR p.discount >= :discount)

AND (
    :materialId IS NULL
    OR EXISTS (
        SELECT 1
        FROM ProductMaterials pm
        WHERE pm.product.id = p.id
        AND pm.materials.id = :materialId
    )
    
    )
    
""")
    Long getProductPages(@Param("category") Category category,
                         @Param("stock") Stock stock,
                         @Param("visibility") Visibility visibility,
                         @Param("prompt") String prompt,
                         @Param("createdFrom") LocalDateTime createdFrom,
                         @Param("createdTo") LocalDateTime createdTo,
                         @Param("price") Double price,
                         @Param("discount") Long discount,
                         @Param("materialId") Long materialId,
                         @Param("userId") Long userId,
                         @Param("pageCount") int pageCount);




    @Query("""

        SELECT new com.example.jwt_demo.DTOS.Order.OrderAddProducts(p.id,pid.imageUrl, p.productName, p.sku,p.category, p.stockQuantity, p.lowStockThreshold, p.stock,p.price,1L,p.discount) FROM Product p
        LEFT JOIN ProductImageData pid ON pid.product.id = p.id AND pid.imageLogic = 'Main'
        WHERE p.user.id = :id
         and p.visibility = 'Visible'
        
   
""")
    List<OrderAddProducts> getAllProductDataForAddNewOrder(Long id);




    @Query("""
SELECT new com.example.jwt_demo.DTOS.Order.OrderAddProducts(
    p.id,
    pid.imageUrl,
    p.productName,
    p.sku,
    p.category,
    p.stockQuantity,
    p.lowStockThreshold,
    p.stock,
    p.price,
    op.amountOfProduct,
    p.discount
)
FROM OrderProducts op
JOIN op.product p
JOIN op.order o
LEFT JOIN ProductImageData pid 
    ON pid.product.id = p.id AND pid.imageLogic = 'Main'
WHERE p.user.id = :userid
 and o.id = :id
""")
    List<OrderAddProducts> getExistingDataForOrder(@Param("id") Long id, Long userid);


    @Query("""

            SELECT new com.example.jwt_demo.DTOS.Common.MiniStatHolder(
            count(p.id),
            SUM(CASE WHEN p.visibility = 'Visible' THEN 1 ELSE 0 END),
            SUM(CASE WHEN p.visibility = 'NonVisible' THEN 1 ELSE 0 END),
            SUM(CASE WHEN p.created >= :fromDate AND p.created <= :toDate THEN 1 ELSE 0 END))
         
            FROM Product p
            
            WHERE p.user.id = :id


""")
    MiniStatHolder getProductMiniStats(@Param("fromDate") LocalDateTime fromDate, @Param("toDate")LocalDateTime toDate, Long id);


    @Query("""

        SELECT p FROM Product p where p.user.id = :userId
        
        
        

""")
    List<Product> getProductsAccordingToUserId(@Param("userId") Long userId);

    @Query("""
    SELECT p
    FROM Product p
    WHERE p.user.id = :userId and p.visibility = 'Visible' and p.status = 'Enabled'
    AND (
        :prompt IS NULL
        OR LOWER(p.productName) LIKE LOWER(CONCAT('%', :prompt, '%'))
        OR CAST(p.price AS string) LIKE CONCAT('%', :prompt, '%')
    )
""")
    List<Product> getProductsBriefDataNotSoBrief(
            @Param("userId") Long userId,
            @Param("prompt") String prompt,
            Pageable pageable
    );

    @Query("""
    SELECT p
    FROM Product p
    WHERE  p.visibility = 'Visible' and p.status = 'Enabled'
    AND (
        :prompt IS NULL
        OR LOWER(p.productName) LIKE LOWER(CONCAT('%', :prompt, '%'))
        OR CAST(p.price AS string) LIKE CONCAT('%', :prompt, '%')
    )
""")
    List<Product> getProductsBriefDataNotSoBriefClientSide(
            @Param("prompt") String prompt,
            Pageable pageable
    );



    @Query("""

        SELECT p FROM CustomProduct p where p.user.id = :userId
        
        
        

""")
    List<CustomProduct> getCustomProductsAccordingToUserId(@Param("userId") Long userId);


    // report page stuff

    @Query(value = """
SELECT

    COUNT( CASE
        WHEN o.created >= :currentFrom
        AND o.created <= :currentTo
        THEN o.id
    END),

    COUNT(DISTINCT CASE
        WHEN o.created >= :previousFrom
        AND o.created <= :previousTo
        THEN o.id
    END),

COALESCE((
    SELECT SUM(op2.amount_of_product)
    FROM order_products op2
    JOIN orders o2 ON o2.id = op2.order_id
    WHERE o2.created >= :currentFrom
    AND o2.created <= :currentTo
    GROUP BY op2.product_id
    ORDER BY SUM(op2.amount_of_product) DESC
    LIMIT 1
),0),

COALESCE((
    SELECT p3.product_name
    FROM order_products op3
    JOIN products p3 ON p3.id = op3.product_id
    JOIN orders o3 ON o3.id = op3.order_id
    WHERE o3.created >= :currentFrom
    AND o3.created <= :currentTo
    GROUP BY p3.id, p3.product_name
    ORDER BY SUM(op3.amount_of_product) DESC
    LIMIT 1
),'None'),
    COUNT(DISTINCT CASE
        WHEN o.created >= :currentFrom
        AND o.created <= :currentTo
        AND p.stock = 'Low_Stock'
        THEN p.id
    END),

    COUNT(DISTINCT CASE
        WHEN o.created >= :previousFrom
        AND o.created <= :previousTo
        AND p.stock = 'Low_Stock'
        THEN p.id
    END),

    COALESCE(SUM(
        CASE
            WHEN o.created >= :currentFrom
            AND o.created <= :currentTo
                and o.order_status = 'Finished'
            THEN o.total_price
            ELSE 0
        END
    ),0),

    COALESCE(SUM(
        CASE
            WHEN o.created >= :previousFrom
            AND o.created <= :previousTo
                and o.order_status = 'Finished'
            THEN o.total_price
            ELSE 0
        END
    ),0)

FROM Orders o
JOIN order_products op 
    ON op.order_id = o.id
JOIN products p 
    ON p.id = op.product_id

WHERE o.user_id = :id
 and o.created >= :previousFrom
AND o.created <= :currentTo

""", nativeQuery = true)
    List<Object[]>  getProductReportMiniStats(
            @Param("currentFrom") LocalDateTime currentFrom,
            @Param("currentTo") LocalDateTime currentTo,
            @Param("previousFrom") LocalDateTime previousFrom,
            @Param("previousTo") LocalDateTime previousTo,
            Long id
    );

   @Query("""

     SELECT new com.example.jwt_demo.DTOS.Common.GraphDataLongValue(sum(op.amountOfProduct), p.productName)
      FROM Orders o
        Join productsData op ON op.order.id = o.id
        Join Product p On p.id = op.product.id
        WHERE o.user.id = :id
         and o.created >= :currentFrom
AND o.created <= :currentTo
and o.orderStatus = 'Finished'
        GROUP BY p.id, p.productName
    
        ORDER BY SUM(op.amountOfProduct) DESC
        
        


""")
   List<GraphDataLongValue>  getTopSellingProducts(
           @Param("currentFrom") LocalDateTime currentFrom,
           @Param("currentTo") LocalDateTime currentTo,
           Pageable pageable,
           Long id
   );

    @Query("""

     SELECT new com.example.jwt_demo.DTOS.Product.ProductReportPieChart(
     p.category,sum(op.amountOfProduct))
      FROM Orders o
        Join productsData op ON op.order.id = o.id
        Join Product p On p.id = op.product.id
        WHERE o.user.id = :id
         and o.created >= :currentFrom
        AND o.created <= :currentTo
        and o.orderStatus = 'Finished'
        GROUP BY p.category
    
        
        


""")
    List<ProductReportPieChart>  getProductByCategory(
            @Param("currentFrom") LocalDateTime currentFrom,
            @Param("currentTo") LocalDateTime currentTo,
            Long id
    );

    @Query("""

     SELECT new com.example.jwt_demo.DTOS.Product.ProductLowStockList(
         p.id, pid.imageUrl,p.productName,p.stockQuantity,p.lowStockThreshold,p.stockCalculatedManually)
         FROM Product p
        left Join images pid on pid.product.id = p.id and pid.imageLogic = 'Main'
         WHERE p.user.id = :id
          and p.created >= :currentFrom
        AND p.created <= :currentTo
    
        
        


""")
    List<ProductLowStockList>  getProductLowList(
            @Param("currentFrom") LocalDateTime currentFrom,
            @Param("currentTo") LocalDateTime currentTo,
            Long id
    );

    @Query("""
SELECT new com.example.jwt_demo.DTOS.Product.ProductPerformanceReport(
    p.id,
    pid.imageUrl,
    p.productName,
    COALESCE(SUM(op.amountOfProduct), 0),
    COALESCE(SUM(op.cost * op.amountOfProduct), 0),
    COALESCE(AVG(pc.review), 0)
)
FROM Product p
LEFT JOIN p.images pid
    ON pid.imageLogic = 'Main'
LEFT JOIN OrderProducts op
    ON op.product.id = p.id
LEFT JOIN Orders o
    ON o.id = op.order.id
LEFT JOIN p.comments pc
WHERE o.user.id = :id
 and o.orderStatus = 'Finished'
AND o.created >= :currentFrom
AND o.created <= :currentTo
GROUP BY
    p.id,
    pid.imageUrl,
    p.productName
""")
    List<ProductPerformanceReport> getProductPerformance(
            @Param("currentFrom") LocalDateTime currentFrom,
            @Param("currentTo") LocalDateTime currentTo,
            Long id
    );



    // ====================================================================
    // Client side category
    // ====================================================================

    @Query(value = """
            SELECT
                         p.category,
                           COUNT(DISTINCT p.id) AS product_count,
                           (
                               SELECT pid.image_url
                               FROM bpfurniture.products p2
                               JOIN bpfurniture.product_image_data pid
                                   ON pid.product_id = p2.id
                               WHERE p2.category = p.category
                                 AND pid.image_logic = 'Main'
                               ORDER BY RAND()
                               LIMIT 1
                           ) AS image_url
                       FROM bpfurniture.products p
                       GROUP BY p.category
                       ORDER BY product_count DESC;
    """, nativeQuery = true)
    List<Object[]> getCategoryList(Pageable pageable);



    @Query(value = """
        SELECT
            p.id AS id,
            p.product_name AS productName,
            p.category AS category,
            p.multiple_items AS multiVariants,

            CASE
                WHEN p.multiple_items = FALSE THEN (
                    SELECT pid2.image_url
                    FROM bpfurniture.product_image_data pid2
                    WHERE pid2.product_id = p.id
                      AND pid2.image_logic = 'Main'
                    LIMIT 1
                )
                ELSE NULL
            END AS nonMultiVariantImage,

            CASE
                WHEN p.multiple_items = TRUE
                THEN GROUP_CONCAT(DISTINCT pid.image_url SEPARATOR ',')
                ELSE NULL
            END AS multiVariantImages,

            CASE
                WHEN p.multiple_items = TRUE
                THEN GROUP_CONCAT(DISTINCT pm.price SEPARATOR ',')
                ELSE NULL
            END AS multiVariantPrices,

            CASE
                WHEN p.multiple_items = TRUE
                THEN GROUP_CONCAT(DISTINCT pm.discount SEPARATOR ',')
                ELSE NULL
            END AS multiVariantDiscounts,
                        
            CASE
                WHEN p.multiple_items = TRUE
                THEN GROUP_CONCAT(DISTINCT pm.color SEPARATOR ',')
                ELSE NULL
            END AS multiVariantDiscounts,            

            CASE
                WHEN p.multiple_items = FALSE THEN p.price
                ELSE NULL
            END AS normalProductPrice,

            CASE
                WHEN p.multiple_items = FALSE THEN p.discount
                ELSE NULL
            END AS normalProductDiscount,
            
            CASE
                WHEN p.multiple_items = FALSE THEN p.color
                ELSE NULL
            END AS normalProductDiscount

        FROM bpfurniture.products p

        LEFT JOIN bpfurniture.product_multiple pm
            ON pm.product_id = p.id

        LEFT JOIN bpfurniture.product_image_data pid
            ON pid.product_id = p.id

        GROUP BY
            p.id,
            p.product_name,
            p.category,
            p.multiple_items,
            p.price,
            p.discount
        """, nativeQuery = true)
    List<Object[]> findProductsClients();


    @Query(value = """
SELECT
    p.id,
    p.product_name,
    p.category,
    p.multiple_items,
    
    
        (
        SELECT GROUP_CONCAT(pm.id ORDER BY pm.id)
        FROM product_multiple pm
        WHERE pm.status = 'Enabled'
    ) AS multiVariantIds,
    

    (
        SELECT pid.image_url
        FROM product_image_data pid
        WHERE pid.product_id = p.id
          AND pid.image_logic = 'Main'
        LIMIT 1
    ) AS nonMultiVariantImage,

    (
        SELECT GROUP_CONCAT(pid.image_url ORDER BY pm.id)
        FROM product_multiple pm
        JOIN product_image_data pid
            ON pid.product_multiple_id = pm.id
           AND pid.image_logic = 'Main'
        WHERE pm.product_id = p.id
          AND pm.status = 'Enabled'
    ) AS multiVariantImages,

    (
        SELECT GROUP_CONCAT(pm.price ORDER BY pm.id)
        FROM product_multiple pm
        WHERE pm.product_id = p.id
          AND pm.status = 'Enabled'
    ) AS multiVariantPrices,

    (
        SELECT GROUP_CONCAT(pm.discount ORDER BY pm.id)
        FROM product_multiple pm
        WHERE pm.product_id = p.id
          AND pm.status = 'Enabled'
    ) AS multiVariantDiscounts,

    (
        SELECT GROUP_CONCAT(pm.color ORDER BY pm.id)
        FROM product_multiple pm
        WHERE pm.product_id = p.id
          AND pm.status = 'Enabled'
    ) AS multiVariantColors,

    p.price,
    p.discount,
    p.color,


                            (
                                SELECT avg(pc.review)
                                FROM product_comments pc
                                WHERE pc.product_id = p.id
                            ),
(
    SELECT COUNT(pc.review)
    FROM product_comments pc
    WHERE pc.product_id = p.id
) AS amountOfReviews,

        CASE
            WHEN p.multiple_items = FALSE THEN
                p.created >= NOW() - INTERVAL 10 DAY
            ELSE
                EXISTS (
                    SELECT 1
                    FROM bpfurniture.product_multiple pm2
                    WHERE pm2.product_id = p.id
                      AND pm2.status = 'Enabled'
                      AND pm2.created >= NOW() - INTERVAL 10 DAY
                )
        END AS isNew,
            p.sku,
            p.uuid

FROM products p

WHERE

    /* STATUS FILTER - Ensure parent product is Enabled */
    p.status = 'Enabled'

    
    and p.category = :category and not p.id = :ignore
    
    ORDER BY RAND()
                        
        """, nativeQuery = true)
    List<Object[]> findProductsClientsWithCategory(String category,Long ignore, Pageable pageable);






    @Query("""
       
      SELECT p FROM Product p
         WHERE p.category = :category


""")
    List<Product> findSimilarItems(String category, Pageable pageable);



    @Query("""
    SELECT new com.example.jwt_demo.DTOS.Client.ClientCategorys(p.category, count(p.category))
    FROM Product p
    WHERE p.visibility = 'Visible'
    GROUP BY p.category
""")
    List<ClientCategorys> findClientCategorysAndTheirCount();


    @Query("""

        SELECT distinct(m.materialName)
         FROM Materials m
        


""")
    List<String> findAllAvailableMaterialNames();



    @Query("""

      SELECT p.color FROM Product p
      where p.color is not Null and p.status = 'Enabled'
        


""")
    List<String> findColorNormalProducts();

    @Query("""

      SELECT p.color FROM ProductMultiple p
      where p.color is not Null and p.status = 'Enabled'
        


""")
    List<String> findColorMultiProducts();







    @Query(value = """
SELECT
    p.id,
    p.product_name,
    p.category,
    p.multiple_items,
    
    
        (
        SELECT GROUP_CONCAT(pm.id ORDER BY pm.id)
        FROM product_multiple pm
        WHERE pm.status = 'Enabled'
    ) AS multiVariantIds,
    

    (
        SELECT pid.image_url
        FROM product_image_data pid
        WHERE pid.product_id = p.id
          AND pid.image_logic = 'Main'
        LIMIT 1
    ) AS nonMultiVariantImage,

    (
        SELECT GROUP_CONCAT(pid.image_url ORDER BY pm.id)
        FROM product_multiple pm
        JOIN product_image_data pid
            ON pid.product_multiple_id = pm.id
           AND pid.image_logic = 'Main'
        WHERE pm.product_id = p.id
          AND pm.status = 'Enabled'
    ) AS multiVariantImages,

    (
        SELECT GROUP_CONCAT(pm.price ORDER BY pm.id)
        FROM product_multiple pm
        WHERE pm.product_id = p.id
          AND pm.status = 'Enabled'
    ) AS multiVariantPrices,

    (
        SELECT GROUP_CONCAT(pm.discount ORDER BY pm.id)
        FROM product_multiple pm
        WHERE pm.product_id = p.id
          AND pm.status = 'Enabled'
    ) AS multiVariantDiscounts,

    (
        SELECT GROUP_CONCAT(pm.color ORDER BY pm.id)
        FROM product_multiple pm
        WHERE pm.product_id = p.id
          AND pm.status = 'Enabled'
    ) AS multiVariantColors,

    p.price,
    p.discount,
    p.color,


                            (
                                SELECT avg(pc.review)
                                FROM product_comments pc
                                WHERE pc.product_id = p.id
                            ),
(
    SELECT COUNT(pc.review)
    FROM product_comments pc
    WHERE pc.product_id = p.id
) AS amountOfReviews,

        CASE
            WHEN p.multiple_items = FALSE THEN
                p.created >= NOW() - INTERVAL 10 DAY
            ELSE
                EXISTS (
                    SELECT 1
                    FROM bpfurniture.product_multiple pm2
                    WHERE pm2.product_id = p.id
                      AND pm2.status = 'Enabled'
                      AND pm2.created >= NOW() - INTERVAL 10 DAY
                )
        END AS isNew,
            
            p.sku,
            p.uuid


FROM products p

WHERE

    /* STATUS FILTER - Ensure parent product is Enabled */
    p.status = 'Enabled'

    /* PROMPT (Includes Name, Description, SKU, Category, Materials, Extra Details, and Enabled Variant SKUs/Names) */
    AND (
        :prompt IS NULL
        OR :prompt = ''
        OR LOWER(p.product_name) LIKE LOWER(CONCAT('%', :prompt, '%'))
        OR LOWER(p.description) LIKE LOWER(CONCAT('%', :prompt, '%'))
        OR LOWER(p.sku) LIKE LOWER(CONCAT('%', :prompt, '%'))
        OR LOWER(p.category) LIKE LOWER(CONCAT('%', :prompt, '%'))

        OR EXISTS (
            SELECT 1
            FROM product_materials pmat
            JOIN materials m ON m.id = pmat.material_id
            WHERE pmat.product_id = p.id
              AND pmat.product_multiple_id IS NULL
              AND (
                  LOWER(m.material_name) LIKE LOWER(CONCAT('%', :prompt, '%'))
                  OR LOWER(m.description) LIKE LOWER(CONCAT('%', :prompt, '%'))
              )
        )

        OR EXISTS (
            SELECT 1
            FROM extra_details ed
            WHERE ed.product_id = p.id
              AND (
                  LOWER(ed.spec_name) LIKE LOWER(CONCAT('%', :prompt, '%'))
                  OR LOWER(ed.spec_description) LIKE LOWER(CONCAT('%', :prompt, '%'))
              )
        )

        OR EXISTS (
            SELECT 1
            FROM product_multiple pm
            WHERE pm.product_id = p.id
              AND pm.status = 'Enabled'
              AND (
                  LOWER(pm.product_name) LIKE LOWER(CONCAT('%', :prompt, '%'))
                  OR LOWER(pm.description) LIKE LOWER(CONCAT('%', :prompt, '%'))
                  OR LOWER(pm.sku) LIKE LOWER(CONCAT('%', :prompt, '%'))
              )
        )
    )

    /* CATEGORY */
    AND (
        :#{#categories == null || #categories.isEmpty()} = true
        OR p.category IN (:categories)
    )
    
    /* STARS FILTER */
    AND (
        :stars IS NULL
        OR (
            SELECT AVG(pc.review)
            FROM product_comments pc
            WHERE pc.product_id = p.id
        ) <= :stars
    )

    /* NORMAL PRODUCT FILTERS */
    AND (
        p.multiple_items = 1
        OR (
            (:priceFrom IS NULL OR p.price >= :priceFrom)
            AND (:priceTo IS NULL OR p.price <= :priceTo)
            AND (
                :color IS NULL
                OR LOWER(p.color) LIKE LOWER(CONCAT('%', :color, '%'))
            )
            AND (
                :stock IS NULL
                OR p.stock = :stock
            )
            AND (
                :hasDiscount IS NULL
                OR (:hasDiscount = true AND p.discount > 0)
                OR (:hasDiscount = false AND (p.discount IS NULL OR p.discount = 0))
            )
            AND (
                :#{#materials == null || #materials.isEmpty()} = true
                OR EXISTS (
                    SELECT 1
                    FROM product_materials pmat
                    JOIN materials m ON m.id = pmat.material_id
                    WHERE pmat.product_id = p.id
                      AND pmat.product_multiple_id IS NULL
                      AND m.material_name IN (:materials)
                )
            )
        )
    )

    /* VARIANT PRODUCT FILTERS */
    AND (
        p.multiple_items = 0
        OR EXISTS (
            SELECT 1
            FROM product_multiple pm
            WHERE pm.product_id = p.id
              AND pm.status = 'Enabled'

              AND (:priceFrom IS NULL OR pm.price >= :priceFrom)
              AND (:priceTo IS NULL OR pm.price <= :priceTo)

              AND (
                  :color IS NULL
                  OR LOWER(pm.color) LIKE LOWER(CONCAT('%', :color, '%'))
              )

              AND (
                  :stock IS NULL
                  OR pm.stock = :stock
              )

              AND (
                  :hasDiscount IS NULL
                  OR (:hasDiscount = true AND pm.discount > 0)
                  OR (:hasDiscount = false AND (pm.discount IS NULL OR pm.discount = 0))
              )

              AND (
                  :#{#materials == null || #materials.isEmpty()} = true
                  OR EXISTS (
                      SELECT 1
                      FROM product_materials pmat
                      JOIN materials m ON m.id = pmat.material_id
                      WHERE pmat.product_multiple_id = pm.id
                        AND m.material_name IN (:materials)
                  )
              )
        )
    )

""", nativeQuery = true)
    List<Object[]> queryProductsClientsWithFilters(
            @Param("prompt") String prompt,
            @Param("categories") List<String> categories,
            @Param("priceFrom") Double priceFrom,
            @Param("priceTo") Double priceTo,
            @Param("materials") List<String> materials,
            @Param("color") String color,
            @Param("stock") String stock,
            @Param("hasDiscount") Boolean hasDiscount,
            @Param("stars") Long stars,
            Pageable pageable
    );


    @Query(value = """
SELECT
    p.id,
    p.product_name,
    p.category,
    p.multiple_items,
    
    
        (
        SELECT GROUP_CONCAT(pm.id ORDER BY pm.id)
        FROM product_multiple pm
        WHERE pm.status = 'Enabled'
    ) AS multiVariantIds,
    

    (
        SELECT pid.image_url
        FROM product_image_data pid
        WHERE pid.product_id = p.id
          AND pid.image_logic = 'Main'
        LIMIT 1
    ) AS nonMultiVariantImage,

    (
        SELECT GROUP_CONCAT(pid.image_url ORDER BY pm.id)
        FROM product_multiple pm
        JOIN product_image_data pid
            ON pid.product_multiple_id = pm.id
           AND pid.image_logic = 'Main'
        WHERE pm.product_id = p.id
          AND pm.status = 'Enabled'
    ) AS multiVariantImages,

    (
        SELECT GROUP_CONCAT(pm.price ORDER BY pm.id)
        FROM product_multiple pm
        WHERE pm.product_id = p.id
          AND pm.status = 'Enabled'
    ) AS multiVariantPrices,

    (
        SELECT GROUP_CONCAT(pm.discount ORDER BY pm.id)
        FROM product_multiple pm
        WHERE pm.product_id = p.id
          AND pm.status = 'Enabled'
    ) AS multiVariantDiscounts,

    (
        SELECT GROUP_CONCAT(pm.color ORDER BY pm.id)
        FROM product_multiple pm
        WHERE pm.product_id = p.id
          AND pm.status = 'Enabled'
    ) AS multiVariantColors,

    p.price,
    p.discount,
    p.color,
    
    (
    SELECT avg(pc.review)
    FROM product_comments pc
    WHERE pc.product_id = p.id
) AS amountOfReviews,

(
    SELECT COUNT(pc.review)
    FROM product_comments pc
    WHERE pc.product_id = p.id
) AS amountOfReviews,

        CASE
            WHEN p.multiple_items = FALSE THEN
                p.created >= NOW() - INTERVAL 10 DAY
            ELSE
                EXISTS (
                    SELECT 1
                    FROM bpfurniture.product_multiple pm2
                    WHERE pm2.product_id = p.id
                      AND pm2.status = 'Enabled'
                      AND pm2.created >= NOW() - INTERVAL 10 DAY
                )
        END AS isNew,
            
            p.sku,
            p.uuid

FROM products p

WHERE

    /* STATUS FILTER - Ensure parent product is Enabled */
    p.status = 'Enabled'

    /* PROMPT (Includes Name, Description, SKU, Category, Materials, Extra Details, and Enabled Variant SKUs/Names) */
    AND (
        :prompt IS NULL
        OR :prompt = ''
        OR LOWER(p.product_name) LIKE LOWER(CONCAT('%', :prompt, '%'))
        OR LOWER(p.description) LIKE LOWER(CONCAT('%', :prompt, '%'))
        OR LOWER(p.sku) LIKE LOWER(CONCAT('%', :prompt, '%'))
        OR LOWER(p.category) LIKE LOWER(CONCAT('%', :prompt, '%'))

        OR EXISTS (
            SELECT 1
            FROM product_materials pmat
            JOIN materials m ON m.id = pmat.material_id
            WHERE pmat.product_id = p.id
              AND pmat.product_multiple_id IS NULL
              AND (
                  LOWER(m.material_name) LIKE LOWER(CONCAT('%', :prompt, '%'))
                  OR LOWER(m.description) LIKE LOWER(CONCAT('%', :prompt, '%'))
              )
        )

        OR EXISTS (
            SELECT 1
            FROM extra_details ed
            WHERE ed.product_id = p.id
              AND (
                  LOWER(ed.spec_name) LIKE LOWER(CONCAT('%', :prompt, '%'))
                  OR LOWER(ed.spec_description) LIKE LOWER(CONCAT('%', :prompt, '%'))
              )
        )

        OR EXISTS (
            SELECT 1
            FROM product_multiple pm
            WHERE pm.product_id = p.id
              AND pm.status = 'Enabled'
              AND (
                  LOWER(pm.product_name) LIKE LOWER(CONCAT('%', :prompt, '%'))
                  OR LOWER(pm.description) LIKE LOWER(CONCAT('%', :prompt, '%'))
                  OR LOWER(pm.sku) LIKE LOWER(CONCAT('%', :prompt, '%'))
              )
        )
    )

    /* CATEGORY */
    AND (
        :#{#categories == null || #categories.isEmpty()} = true
        OR p.category IN (:categories)
    )
    
    /* STARS FILTER */
    AND (
        :stars IS NULL
        OR (
            SELECT AVG(pc.review)
            FROM product_comments pc
            WHERE pc.product_id = p.id
        ) <= :stars
    )

    /* NORMAL PRODUCT FILTERS */
    AND (
        p.multiple_items = 1
        OR (
            (:priceFrom IS NULL OR p.price >= :priceFrom)
            AND (:priceTo IS NULL OR p.price <= :priceTo)
            AND (
                :color IS NULL
                OR LOWER(p.color) LIKE LOWER(CONCAT('%', :color, '%'))
            )
            AND (
                :stock IS NULL
                OR p.stock = :stock
            )
            AND (
                :hasDiscount IS NULL
                OR (:hasDiscount = true AND p.discount > 0)
                OR (:hasDiscount = false AND (p.discount IS NULL OR p.discount = 0))
            )
            AND (
                :#{#materials == null || #materials.isEmpty()} = true
                OR EXISTS (
                    SELECT 1
                    FROM product_materials pmat
                    JOIN materials m ON m.id = pmat.material_id
                    WHERE pmat.product_id = p.id
                      AND pmat.product_multiple_id IS NULL
                      AND m.material_name IN (:materials)
                )
            )
        )
    )

    /* VARIANT PRODUCT FILTERS */
    AND (
        p.multiple_items = 0
        OR EXISTS (
            SELECT 1
            FROM product_multiple pm
            WHERE pm.product_id = p.id
              AND pm.status = 'Enabled'

              AND (:priceFrom IS NULL OR pm.price >= :priceFrom)
              AND (:priceTo IS NULL OR pm.price <= :priceTo)

              AND (
                  :color IS NULL
                  OR LOWER(pm.color) LIKE LOWER(CONCAT('%', :color, '%'))
              )

              AND (
                  :stock IS NULL
                  OR pm.stock = :stock
              )

              AND (
                  :hasDiscount IS NULL
                  OR (:hasDiscount = true AND pm.discount > 0)
                  OR (:hasDiscount = false AND (pm.discount IS NULL OR pm.discount = 0))
              )

              AND (
                  :#{#materials == null || #materials.isEmpty()} = true
                  OR EXISTS (
                      SELECT 1
                      FROM product_materials pmat
                      JOIN materials m ON m.id = pmat.material_id
                      WHERE pmat.product_multiple_id = pm.id
                        AND m.material_name IN (:materials)
                  )
              )
        )
    )
        ORDER BY RAND()


""", nativeQuery = true)
    List<Object[]> queryProductsClientsWithFiltersRandom(
            @Param("prompt") String prompt,
            @Param("categories") List<String> categories,
            @Param("priceFrom") Double priceFrom,
            @Param("priceTo") Double priceTo,
            @Param("materials") List<String> materials,
            @Param("color") String color,
            @Param("stock") String stock,
            @Param("hasDiscount") Boolean hasDiscount,
            @Param("stars") Long stars,
            Pageable pageable
    );



    //get all products that are whitelisted
    @Query(value = """
SELECT
    p.id,
    p.product_name,
    p.category,
    p.multiple_items,
    
    
        (
        SELECT GROUP_CONCAT(pm.id ORDER BY pm.id)
        FROM product_multiple pm
        WHERE pm.status = 'Enabled'
    ) AS multiVariantIds,
    

    (
        SELECT pid.image_url
        FROM product_image_data pid
        WHERE pid.product_id = p.id
          AND pid.image_logic = 'Main'
        LIMIT 1
    ) AS nonMultiVariantImage,

    (
        SELECT GROUP_CONCAT(pid.image_url ORDER BY pm.id)
        FROM product_multiple pm
        JOIN product_image_data pid
            ON pid.product_multiple_id = pm.id
           AND pid.image_logic = 'Main'
        WHERE pm.product_id = p.id
          AND pm.status = 'Enabled'
    ) AS multiVariantImages,

    (
        SELECT GROUP_CONCAT(pm.price ORDER BY pm.id)
        FROM product_multiple pm
        WHERE pm.product_id = p.id
          AND pm.status = 'Enabled'
    ) AS multiVariantPrices,

    (
        SELECT GROUP_CONCAT(pm.discount ORDER BY pm.id)
        FROM product_multiple pm
        WHERE pm.product_id = p.id
          AND pm.status = 'Enabled'
    ) AS multiVariantDiscounts,

    (
        SELECT GROUP_CONCAT(pm.color ORDER BY pm.id)
        FROM product_multiple pm
        WHERE pm.product_id = p.id
          AND pm.status = 'Enabled'
    ) AS multiVariantColors,

    p.price,
    p.discount,
    p.color,


                            (
                                SELECT avg(pc.review)
                                FROM product_comments pc
                                WHERE pc.product_id = p.id
                            ),
(
    SELECT COUNT(pc.review)
    FROM product_comments pc
    WHERE pc.product_id = p.id
) AS amountOfReviews,

        CASE
            WHEN p.multiple_items = FALSE THEN
                p.created >= NOW() - INTERVAL 10 DAY
            ELSE
                EXISTS (
                    SELECT 1
                    FROM bpfurniture.product_multiple pm2
                    WHERE pm2.product_id = p.id
                      AND pm2.status = 'Enabled'
                      AND pm2.created >= NOW() - INTERVAL 10 DAY
                )
        END AS isNew,
            
            p.sku,
            p.uuid


FROM products p
            
            JOIN bpfurniture.user_favorite_products ufp
                ON ufp.product = p.id
            
            JOIN bpfurniture.users u
                ON u.id = ufp.user_id
            WHERE
         u.id = :userId
         AND p.status = 'Enabled'

    /* PROMPT (Includes Name, Description, SKU, Category, Materials, Extra Details, and Enabled Variant SKUs/Names) */
    AND (
        :prompt IS NULL
        OR :prompt = ''
        OR LOWER(p.product_name) LIKE LOWER(CONCAT('%', :prompt, '%'))
        OR LOWER(p.description) LIKE LOWER(CONCAT('%', :prompt, '%'))
        OR LOWER(p.sku) LIKE LOWER(CONCAT('%', :prompt, '%'))
        OR LOWER(p.category) LIKE LOWER(CONCAT('%', :prompt, '%'))

        OR EXISTS (
            SELECT 1
            FROM product_materials pmat
            JOIN materials m ON m.id = pmat.material_id
            WHERE pmat.product_id = p.id
              AND pmat.product_multiple_id IS NULL
              AND (
                  LOWER(m.material_name) LIKE LOWER(CONCAT('%', :prompt, '%'))
                  OR LOWER(m.description) LIKE LOWER(CONCAT('%', :prompt, '%'))
              )
        )

        OR EXISTS (
            SELECT 1
            FROM extra_details ed
            WHERE ed.product_id = p.id
              AND (
                  LOWER(ed.spec_name) LIKE LOWER(CONCAT('%', :prompt, '%'))
                  OR LOWER(ed.spec_description) LIKE LOWER(CONCAT('%', :prompt, '%'))
              )
        )

        OR EXISTS (
            SELECT 1
            FROM product_multiple pm
            WHERE pm.product_id = p.id
              AND pm.status = 'Enabled'
              AND (
                  LOWER(pm.product_name) LIKE LOWER(CONCAT('%', :prompt, '%'))
                  OR LOWER(pm.description) LIKE LOWER(CONCAT('%', :prompt, '%'))
                  OR LOWER(pm.sku) LIKE LOWER(CONCAT('%', :prompt, '%'))
              )
        )
    )

    /* CATEGORY */
    AND (
        :#{#categories == null || #categories.isEmpty()} = true
        OR p.category IN (:categories)
    )
    
    /* STARS FILTER */
    AND (
        :stars IS NULL
        OR (
            SELECT AVG(pc.review)
            FROM product_comments pc
            WHERE pc.product_id = p.id
        ) <= :stars
    )

    /* NORMAL PRODUCT FILTERS */
    AND (
        p.multiple_items = 1
        OR (
            (:priceFrom IS NULL OR p.price >= :priceFrom)
            AND (:priceTo IS NULL OR p.price <= :priceTo)
            AND (
                :color IS NULL
                OR LOWER(p.color) LIKE LOWER(CONCAT('%', :color, '%'))
            )
            AND (
                :stock IS NULL
                OR p.stock = :stock
            )
            AND (
                :hasDiscount IS NULL
                OR (:hasDiscount = true AND p.discount > 0)
                OR (:hasDiscount = false AND (p.discount IS NULL OR p.discount = 0))
            )
            AND (
                :#{#materials == null || #materials.isEmpty()} = true
                OR EXISTS (
                    SELECT 1
                    FROM product_materials pmat
                    JOIN materials m ON m.id = pmat.material_id
                    WHERE pmat.product_id = p.id
                      AND pmat.product_multiple_id IS NULL
                      AND m.material_name IN (:materials)
                )
            )
        )
    )

    /* VARIANT PRODUCT FILTERS */
    AND (
        p.multiple_items = 0
        OR EXISTS (
            SELECT 1
            FROM product_multiple pm
            WHERE pm.product_id = p.id
              AND pm.status = 'Enabled'

              AND (:priceFrom IS NULL OR pm.price >= :priceFrom)
              AND (:priceTo IS NULL OR pm.price <= :priceTo)

              AND (
                  :color IS NULL
                  OR LOWER(pm.color) LIKE LOWER(CONCAT('%', :color, '%'))
              )

              AND (
                  :stock IS NULL
                  OR pm.stock = :stock
              )

              AND (
                  :hasDiscount IS NULL
                  OR (:hasDiscount = true AND pm.discount > 0)
                  OR (:hasDiscount = false AND (pm.discount IS NULL OR pm.discount = 0))
              )

              AND (
                  :#{#materials == null || #materials.isEmpty()} = true
                  OR EXISTS (
                      SELECT 1
                      FROM product_materials pmat
                      JOIN materials m ON m.id = pmat.material_id
                      WHERE pmat.product_multiple_id = pm.id
                        AND m.material_name IN (:materials)
                  )
              )
        )
    )
    
    
    
    
    

""", nativeQuery = true)
    List<Object[]> getWhiteListedProducts(
            @Param("prompt") String prompt,
            @Param("categories") List<String> categories,
            @Param("priceFrom") Double priceFrom,
            @Param("priceTo") Double priceTo,
            @Param("materials") List<String> materials,
            @Param("color") String color,
            @Param("stock") String stock,
            @Param("hasDiscount") Boolean hasDiscount,
            @Param("stars") Long stars,
            @Param("userId") Long userId,
            Pageable pageable
    );


    // get all products that contain specific material

    @Query("""
    SELECT DISTINCT p.id
    FROM Product p
    JOIN p.materials pm
    WHERE pm.materials.id = :materialId
""")
    List<Long> idsOfNormalProductComparedToMaterial(
            @Param("materialId") Long materialId
    );


    @Query("""
    SELECT DISTINCT p.id
    FROM ProductMultiple p
    JOIN p.materials pm
    WHERE pm.materials.id = :materialId
""")
    List<Long> idsOfMultiProductComparedToMaterial(
            @Param("materialId") Long materialId
    );

    @Query("""
    SELECT DISTINCT p
    FROM Product p
    JOIN p.materials pm
    WHERE pm.materials.id = :materialId
""")
    List<Product> prodsOfNormalProductComparedToMaterial(
            @Param("materialId") Long materialId
    );


    @Query("""
    SELECT DISTINCT p
    FROM ProductMultiple p
    JOIN p.materials pm
    WHERE pm.materials.id = :materialId
""")
    List<ProductMultiple> prodsOfMultiProductComparedToMaterial(
            @Param("materialId") Long materialId
    );


    // All individual recorded prices for the current year (chronological)
    @Query(value = """
    SELECT
        DATE_FORMAT(created, '%Y-%m-%d %H:%i') AS dateLabel,
        price AS value
    FROM product_price_tracker
    WHERE YEAR(created) = YEAR(CURRENT_DATE)
      AND product_id = :prodId
      AND ((:multiId IS NULL AND product_multiple_id IS NULL) OR product_multiple_id = :multiId)
    ORDER BY created ASC
    """, nativeQuery = true)
    List<Object[]> getCurrentYearRecordedPrices(@Param("prodId") Long prodId, @Param("multiId") Long multiId);


    // Daily recorded price points across the current year (last recorded price per day)
    @Query(value = """
    SELECT
        DATE_FORMAT(t.created, '%Y-%m-%d') AS dateLabel,
        t.price AS value
    FROM product_price_tracker t
    INNER JOIN (
        SELECT
            DATE(created) AS day_date,
            MAX(created) AS max_created
        FROM product_price_tracker
        WHERE YEAR(created) = YEAR(CURRENT_DATE)
          AND product_id = :prodId
          AND ((:multiId IS NULL AND product_multiple_id IS NULL) OR product_multiple_id = :multiId)
        GROUP BY DATE(created)
    ) latest
        ON DATE(t.created) = latest.day_date
       AND t.created = latest.max_created
    WHERE YEAR(t.created) = YEAR(CURRENT_DATE)
      AND t.product_id = :prodId
      AND ((:multiId IS NULL AND t.product_multiple_id IS NULL) OR t.product_multiple_id = :multiId)
    ORDER BY t.created ASC
    """, nativeQuery = true)
    List<Object[]> getCurrentYearDailyPrices(@Param("prodId") Long prodId, @Param("multiId") Long multiId);


    // Whole-year Min, Avg, and Max grouped by year across all years
    @Query(value = """
    SELECT
        CAST(yr AS CHAR) AS dateLabel,
        MIN(price) AS minPrice,
        AVG(price) AS avgPrice,
        MAX(price) AS maxPrice
    FROM (
        SELECT
            YEAR(created) AS yr,
            price
        FROM product_price_tracker
        WHERE product_id = :prodId
          AND ((:multiId IS NULL AND product_multiple_id IS NULL) OR product_multiple_id = :multiId)
    ) AS yearly_rows
    GROUP BY yr
    ORDER BY yr ASC
    """, nativeQuery = true)
    List<Object[]> getAllYearsMinAvgMax(@Param("prodId") Long prodId, @Param("multiId") Long multiId);






}




