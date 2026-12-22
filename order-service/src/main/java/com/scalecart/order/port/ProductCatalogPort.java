package com.scalecart.order.port;

import java.math.BigDecimal;
import java.util.*;
// Port: order-service asks the catalog for product data through this interface only.
// Phase 1-4 adapter reads product tables in the same JVM; Phase 5 swaps it for a REST call, Phase 6 keeps it for price snapshots. Order code never imports product entities.

public interface ProductCatalogPort {
    record ProductInfo(Long id, String name, BigDecimal price, boolean active) {}
    ProductInfo getProduct(Long productId);
    Map<Long, ProductInfo> getProducts(Collection<Long> productIds);
}
