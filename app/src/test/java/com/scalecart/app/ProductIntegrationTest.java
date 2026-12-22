package com.scalecart.app;
import org.junit.jupiter.api.Test; import org.springframework.beans.factory.annotation.Autowired; import org.springframework.boot.test.context.SpringBootTest; import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc; import org.springframework.http.MediaType; import org.springframework.test.context.ActiveProfiles; import org.springframework.test.web.servlet.MockMvc; import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*; import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*; import com.fasterxml.jackson.databind.ObjectMapper;
@SpringBootTest @AutoConfigureMockMvc @ActiveProfiles("test") class ProductIntegrationTest{
 @Autowired MockMvc mvc; ObjectMapper om=new ObjectMapper();
 String token(String email,String pw) throws Exception{var res=mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("{\"email\":\""+email+"\",\"password\":\""+pw+"\"}")).andExpect(status().isOk()).andReturn();return om.readTree(res.getResponse().getContentAsString()).get("token").asText();}
 String signup(String email) throws Exception{var res=mvc.perform(post("/api/auth/signup").contentType(MediaType.APPLICATION_JSON).content("{\"email\":\""+email+"\",\"password\":\"secret123\",\"fullName\":\"P User\"}")).andExpect(status().isCreated()).andReturn();return om.readTree(res.getResponse().getContentAsString()).get("token").asText();}
 void create(String admin,String name,String cat) throws Exception{mvc.perform(post("/api/products").header("Authorization","Bearer "+admin).contentType(MediaType.APPLICATION_JSON).content("{\"name\":\""+name+"\",\"description\":\"desc "+name+"\",\"price\":199.99,\"category\":\""+cat+"\"}")).andExpect(status().isCreated()).andExpect(jsonPath("$.name").value(name));}
 @Test void adminCanCreateCustomerCannotAndPaginationAndSearchWork() throws Exception{
  String admin=token("admin@scalecart.test","admin12345"); String cust=signup("buyer@x.com");
  mvc.perform(post("/api/products").header("Authorization","Bearer "+cust).contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Nope\",\"price\":10,\"category\":\"x\"}")).andExpect(status().isForbidden());
  mvc.perform(post("/api/products").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Nope\",\"price\":10,\"category\":\"x\"}")).andExpect(status().isUnauthorized());
  for(int i=1;i<=5;i++) create(admin,"Widget-"+i,"gadgets");
  create(admin,"Blue Shoes","fashion");
  mvc.perform(get("/api/products?page=0&size=2")).andExpect(status().isOk()).andExpect(jsonPath("$.content.length()").value(2)).andExpect(jsonPath("$.totalElements").value(6)).andExpect(jsonPath("$.totalPages").value(3));
  mvc.perform(get("/api/products?page=2&size=2")).andExpect(status().isOk()).andExpect(jsonPath("$.content.length()").value(2));
  mvc.perform(get("/api/products/search?q=widget")).andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(5));
  mvc.perform(get("/api/products/search?q=SHOES")).andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1));
  mvc.perform(get("/api/products/999999")).andExpect(status().isNotFound()).andExpect(jsonPath("$.status").value(404));
 }
}
