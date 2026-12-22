package com.scalecart.inventory.repository;

import com.scalecart.inventory.domain.StockItem;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface StockItemRepository extends JpaRepository<StockItem, Long> {
    // Atomic conditional decrement: the database checks and decrements in one statement, so concurrent orders can never oversell or drive stock below zero. Returns 1 if reserved, 0 if insufficient.
    @Modifying @Query("update StockItem s set s.availableQuantity=s.availableQuantity-:qty where s.productId=:pid and s.availableQuantity>=:qty") int tryDecrement(@Param("pid") Long productId, @Param("qty") int qty);
    @Modifying @Query("update StockItem s set s.availableQuantity=s.availableQuantity+:qty where s.productId=:pid") int increment(@Param("pid") Long productId, @Param("qty") int qty);
}
