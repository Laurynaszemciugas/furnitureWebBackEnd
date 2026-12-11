package com.example.jwt_demo.repository;

import com.example.jwt_demo.Entity.ProductJoin.UserFavoriteProducts;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;


public interface UserFavoriteProductsRepository extends JpaRepository<UserFavoriteProducts,Long> {


    @Query("""

    select ufp
    from UserFavoriteProducts ufp
    where ufp.user.id = :id

""")
    List<UserFavoriteProducts> findAllUserFavoriteProducts(Long id);


    @Query("""

    select ufp.id
    from UserFavoriteProducts ufp
    where ufp.user.id = :userId and ufp.product = :productId

""")
    Long findFavoriteToRemove(Long userId, Long productId);

    @Modifying
    @Transactional
    @Query("""

    DELETE FROM UserFavoriteProducts ufp 
    where ufp.user.id = :id

""")
    void deleteAllFavoriteProducts(Long id);


}
