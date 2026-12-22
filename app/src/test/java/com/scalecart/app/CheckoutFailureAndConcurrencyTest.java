package com.scalecart.app;
import org.junit.jupiter.api.Test; import org.springframework.beans.factory.annotation.Autowired; import org.springframework.boot.test.context.SpringBootTest; import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc; import org.springframework.http.MediaType; import org.springframework.test.context.ActiveProfiles; import org.springframework.test.web.servlet.MockMvc; import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*; import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*; import com.fasterxml.jackson.databind.ObjectMapper;
import com.scalecart.inventory.service.InventoryService; import com.scalecart.order.dto.OrderDtos.*; import com.scalecart.order.service.*; import com.scalecart.product.dto.ProductDtos.*; import com.scalecart.product.service.ProductService;
import java.math.BigDecimal; import java.util.*; import java.util.concurrent.*; import static org.junit.jupiter.api.Assertions.*;
@SpringBootTest @AutoConfigureMockMvc @ActiveProfiles("test") class CheckoutFailureAndConcurrencyTest{
 @Autowired MockMvc mvc; @Autowired ProductService products; @Autowired InventoryService inventory; @Autowired CartService cartService; @Autowired OrderService orderService; ObjectMapper om=new ObjectMapper();
 String login(String e,String p) throws Exception{var r=mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("{\"email\":\""+e+"\",\"password\":\""+p+"\"}")).andExpect(status().isOk()).andReturn();return om.readTree(r.getResponse().getContentAsString()).get("token").asText();}
 String signup(String e) throws Exception{var r=mvc.perform(post("/api/auth/signup").contentType(MediaType.APPLICATION_JSON).content("{\"email\":\""+e+"\",\"password\":\"secret123\",\"fullName\":\"F User\"}")).andExpect(status().isCreated()).andReturn();return om.readTree(r.getResponse().getContentAsString()).get("token").asText();}
 @Test void paymentFailureReleasesStockAndCancelsOrder() throws Exception{
  String admin=login("admin@scalecart.test","admin12345");
  var pr=mvc.perform(post("/api/products").header("Authorization","Bearer "+admin).contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Fragile Vase\",\"price\":300.00,\"category\":\"home\"}")).andExpect(status().isCreated()).andReturn();
  long pid=om.readTree(pr.getResponse().getContentAsString()).get("id").asLong();
  mvc.perform(put("/api/inventory/"+pid).header("Authorization","Bearer "+admin).contentType(MediaType.APPLICATION_JSON).content("{\"quantity\":2}")).andExpect(status().isOk());
  String cust=signup("unlucky@x.com");
  mvc.perform(post("/api/cart/items").header("Authorization","Bearer "+cust).contentType(MediaType.APPLICATION_JSON).content("{\"productId\":"+pid+",\"quantity\":2}")).andExpect(status().isOk());
  mvc.perform(post("/api/orders/checkout").header("Authorization","Bearer "+cust).contentType(MediaType.APPLICATION_JSON).content("{\"paymentToken\":\"tok_fail\"}")).andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("CANCELLED"));
  mvc.perform(get("/api/inventory/"+pid).header("Authorization","Bearer "+cust)).andExpect(status().isOk()).andExpect(jsonPath("$.availableQuantity").value(2));
  mvc.perform(get("/api/notifications").header("Authorization","Bearer "+cust)).andExpect(status().isOk()).andExpect(jsonPath("$[0].type").value("ORDER_CANCELLED"));
 }
 @Test void concurrentOrdersNeverOversell() throws Exception{
  var product=products.create(new ProductRequest("Limited Sneakers","d",new BigDecimal("999.00"),"fashion",true));
  inventory.setStock(product.id(),5);
  int buyers=10; ExecutorService pool=Executors.newFixedThreadPool(buyers); CountDownLatch start=new CountDownLatch(1);
  List<Future<String>> futures=new ArrayList<>();
  for(int i=0;i<buyers;i++){long userId=9000L+i;cartService.addItem(userId,new AddItemRequest(product.id(),1));
   futures.add(pool.submit(()->{start.await();try{return orderService.checkout(userId,new CheckoutRequest("tok_success")).status();}catch(Exception e){return "REJECTED:"+e.getClass().getSimpleName();}}));}
  start.countDown(); List<String> results=new ArrayList<>(); for(var f:futures)results.add(f.get(60,TimeUnit.SECONDS)); pool.shutdown();
  assertEquals(5,results.stream().filter("CONFIRMED"::equals).count(),"exactly stock-many orders confirm: "+results);
  assertEquals(0,inventory.getStock(product.id()),"stock ends at exactly zero, never negative");
 }
}
