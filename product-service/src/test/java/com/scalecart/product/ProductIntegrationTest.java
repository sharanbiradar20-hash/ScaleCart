package com.scalecart.product;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import com.scalecart.common.security.JwtUtil;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ProductIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired JwtUtil jwt;
    @Test void adminCanCreateCustomerCannotAndPaginationAndSearchWork() throws Exception {
        String admin = jwt.generate(1, "admin@scalecart.test", "ADMIN");
        String cust = jwt.generate(2, "buyer@x.com", "CUSTOMER");
        mvc.perform(post("/api/products").header("Authorization", "Bearer " + cust).contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Nope\",\"price\":10,\"category\":\"x\"}")).andExpect(status().isForbidden());
        for (int i = 1;i <= 5;i++) mvc.perform(post("/api/products").header("Authorization", "Bearer " + admin).contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Widget-" + i + "\",\"description\":\"d\",\"price\":199.99,\"category\":\"gadgets\"}")).andExpect(status().isCreated());
        mvc.perform(post("/api/products").header("Authorization", "Bearer " + admin).contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Blue Shoes\",\"price\":999,\"category\":\"fashion\"}")).andExpect(status().isCreated());
        mvc.perform(get("/api/products?page=0&size=2")).andExpect(status().isOk()).andExpect(jsonPath("$.content.length()").value(2)).andExpect(jsonPath("$.totalElements").value(6));
        mvc.perform(get("/api/products/search?q=widget")).andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(5));
        mvc.perform(get("/api/products/999999")).andExpect(status().isNotFound());
    }
}
