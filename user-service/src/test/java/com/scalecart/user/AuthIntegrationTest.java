package com.scalecart.user;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import com.fasterxml.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthIntegrationTest {
    @Autowired MockMvc mvc;
    ObjectMapper om = new ObjectMapper();
    String signup(String email) throws Exception {
        var res = mvc.perform(post("/api/auth/signup").contentType(MediaType.APPLICATION_JSON).content("{\"email\":\"" + email + "\",\"password\":\"secret123\",\"fullName\":\"Test User\"}")).andExpect(status().isCreated()).andReturn();
        return om.readTree(res.getResponse().getContentAsString()).get("token").asText();
    }
    @Test void signupLoginAndMeWork() throws Exception {
        String t = signup("me@x.com");
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("{\"email\":\"me@x.com\",\"password\":\"secret123\"}")).andExpect(status().isOk()).andExpect(jsonPath("$.token").exists());
        mvc.perform(get("/api/users/me").header("Authorization", "Bearer " + t)).andExpect(status().isOk()).andExpect(jsonPath("$.email").value("me@x.com"));
    }
    @Test void customerCannotListUsersButAdminCan() throws Exception {
        String t = signup("cust@x.com");
        mvc.perform(get("/api/users").header("Authorization", "Bearer " + t)).andExpect(status().isForbidden());
        var res = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("{\"email\":\"admin@scalecart.test\",\"password\":\"admin12345\"}")).andExpect(status().isOk()).andReturn();
        String at = om.readTree(res.getResponse().getContentAsString()).get("token").asText();
        mvc.perform(get("/api/users").header("Authorization", "Bearer " + at)).andExpect(status().isOk());
    }
    @Test void unauthenticatedIs401AndValidationIs400() throws Exception {
        mvc.perform(get("/api/users/me")).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.status").value(401));
        mvc.perform(post("/api/auth/signup").contentType(MediaType.APPLICATION_JSON).content("{\"email\":\"not-an-email\",\"password\":\"x\",\"fullName\":\"\"}")).andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors").exists());
    }
}
