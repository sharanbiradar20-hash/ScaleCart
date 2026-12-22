package com.scalecart.app;
import org.junit.jupiter.api.Test; import org.springframework.beans.factory.annotation.Autowired; import org.springframework.boot.test.context.SpringBootTest; import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc; import org.springframework.http.MediaType; import org.springframework.test.context.ActiveProfiles; import org.springframework.test.web.servlet.MockMvc; import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*; import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*; import com.fasterxml.jackson.databind.ObjectMapper;
@SpringBootTest @AutoConfigureMockMvc @ActiveProfiles("test") class OrderIntegrationTest{
 @Autowired MockMvc mvc; ObjectMapper om=new ObjectMapper();
 String login(String e,String p) throws Exception{var r=mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("{\"email\":\""+e+"\",\"password\":\""+p+"\"}")).andExpect(status().isOk()).andReturn();return om.readTree(r.getResponse().getContentAsString()).get("token").asText();}
 String signup(String e) throws Exception{var r=mvc.perform(post("/api/auth/signup").contentType(MediaType.APPLICATION_JSON).content("{\"email\":\""+e+"\",\"password\":\"secret123\",\"fullName\":\"O User\"}")).andExpect(status().isCreated()).andReturn();return om.readTree(r.getResponse().getContentAsString()).get("token").asText();}
 @Test void customerCanPlaceOrder() throws Exception{
  String admin=login("admin@scalecart.test","admin12345");
  var pr=mvc.perform(post("/api/products").header("Authorization","Bearer "+admin).contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Orderable Gadget\",\"description\":\"d\",\"price\":500.00,\"category\":\"gadgets\"}")).andExpect(status().isCreated()).andReturn();
  long pid=om.readTree(pr.getResponse().getContentAsString()).get("id").asLong();
  mvc.perform(put("/api/inventory/"+pid).header("Authorization","Bearer "+admin).contentType(MediaType.APPLICATION_JSON).content("{\"quantity\":10}")).andExpect(status().isOk());
  String cust=signup("shopper@x.com");
  mvc.perform(post("/api/orders/checkout").header("Authorization","Bearer "+cust).contentType(MediaType.APPLICATION_JSON).content("{}")).andExpect(status().isBadRequest());
  mvc.perform(post("/api/cart/items").header("Authorization","Bearer "+cust).contentType(MediaType.APPLICATION_JSON).content("{\"productId\":"+pid+",\"quantity\":2}")).andExpect(status().isOk()).andExpect(jsonPath("$.totalAmount").value(1000.00));
  mvc.perform(put("/api/cart/items/"+pid).header("Authorization","Bearer "+cust).contentType(MediaType.APPLICATION_JSON).content("{\"quantity\":3}")).andExpect(status().isOk()).andExpect(jsonPath("$.items[0].quantity").value(3));
  var or=mvc.perform(post("/api/orders/checkout").header("Authorization","Bearer "+cust).contentType(MediaType.APPLICATION_JSON).content("{\"paymentToken\":\"tok_success\"}")).andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("CONFIRMED")).andExpect(jsonPath("$.totalAmount").value(1500.00)).andExpect(jsonPath("$.items[0].productName").value("Orderable Gadget")).andReturn();
  long oid=om.readTree(or.getResponse().getContentAsString()).get("id").asLong();
  mvc.perform(get("/api/cart").header("Authorization","Bearer "+cust)).andExpect(status().isOk()).andExpect(jsonPath("$.items.length()").value(0));
  mvc.perform(get("/api/orders").header("Authorization","Bearer "+cust)).andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(oid));
  String other=signup("other@x.com");
  mvc.perform(get("/api/orders/"+oid).header("Authorization","Bearer "+other)).andExpect(status().isNotFound());
 }
}
