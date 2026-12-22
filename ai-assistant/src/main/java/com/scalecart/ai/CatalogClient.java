package com.scalecart.ai;

import java.math.BigDecimal;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
/** Reads the public catalog from product-service. The assistant never touches another service's database. */

public interface CatalogClient {
    record Product(long id, String name, String description, BigDecimal price, String category) {}
    List<Product> listProducts();
    @Component class Rest implements CatalogClient {
        private final RestClient http;
        public Rest(@Value("${scalecart.product-service-url:http://localhost:8082}") String base) {
            this.http = RestClient.create(base);
        }
        record Page(List<Product> content) {}
        public List<Product> listProducts() {
            Page page = http.get().uri("/api/products?page=0&size=100").retrieve().body(Page.class);
            return page == null || page.content() == null ? List.of() : page.content();
        }
    }
}
