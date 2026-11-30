package com.enset.ordermanagement.inventory.query;

import com.enset.ordermanagement.inventory.domain.ProductStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ProductRepository extends JpaRepository<ProductView, String> {

    List<ProductView> findByCategoryId(String categoryId);

    @Query("""
            select p from ProductView p
            where (:categoryId is null or p.categoryId = :categoryId)
              and (:status is null or p.status = :status)
              and (:search is null
                   or lower(p.name) like lower(concat('%', :search, '%'))
                   or lower(p.categoryName) like lower(concat('%', :search, '%')))
            order by p.name asc
            """)
    List<ProductView> search(@Param("categoryId") String categoryId,
                             @Param("status") ProductStatus status,
                             @Param("search") String search);
}
