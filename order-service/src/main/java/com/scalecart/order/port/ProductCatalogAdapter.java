package com.scalecart.order.port;

import com.scalecart.common.error.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.*;
import java.math.BigDecimal;
import java.util.*;

// REST adapter: order-service reads catalog data over HTTP from product-service. It never touches product tables.
@Component
public class ProductCatalogAdapter implements ProductCatalogPort {
    private final RestClient client;

    public ProductCatalogAdapter(@Value("${scalecart.services.product-url}") String baseUrl) {
        this.client = RestClient.create(baseUrl);
    }

    record ProductDto(Long id, String name, String description, BigDecimal price, String category, boolean active) {}

    public ProductInfo getProduct(Long id) {
        try {
            var p = client.get().uri("/api/products/{id}", id).retrieve().body(ProductDto.class);
            if (p == null) {
                throw ApiException.notFound("Product not found: " + id);
            }
            if (!p.active()) {
                throw ApiException.badRequest("Product is not available: " + id);
            }
            return new ProductInfo(p.id(), p.name(), p.price(), p.active());
        } catch (HttpClientErrorException.NotFound e) {
            throw ApiException.notFound("Product not found: " + id);
        } catch (RestClientException e) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Product service is unavailable");
        }
    }

    public Map<Long, ProductInfo> getProducts(Collection<Long> ids) {
        Map<Long, ProductInfo> out = new HashMap<>();
        for (Long id : new LinkedHashSet<>(ids)) {
            try {
                out.put(id, getProduct(id));
            } catch (ApiException e) {
                if (e.status() != HttpStatus.NOT_FOUND && e.status() != HttpStatus.BAD_REQUEST) {
                    throw e;
                }
            }
        }
        return out;
    }
}
