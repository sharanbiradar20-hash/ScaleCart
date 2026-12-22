package com.scalecart.product.repository;

import com.scalecart.product.domain.Product;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface ProductRepository extends JpaRepository<Product, Long> {
    Page<Product> findByActiveTrue(Pageable pageable);
    // Case-insensitive search across name, description and category. Only active products are visible to customers.
    @Query("select p from Product p where p.active=true and (lower(p.name) like lower(concat('%',:q,'%')) or lower(p.description) like lower(concat('%',:q,'%')) or lower(p.category) like lower(concat('%',:q,'%')))") Page<Product> search(@Param("q") String q, Pageable pageable);
}
