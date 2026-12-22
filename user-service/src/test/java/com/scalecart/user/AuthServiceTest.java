package com.scalecart.user;

import com.scalecart.common.error.ApiException;
import com.scalecart.common.security.JwtUtil;
import com.scalecart.user.domain.*;
import com.scalecart.user.dto.AuthDtos.*;
import com.scalecart.user.repository.UserRepository;
import com.scalecart.user.service.AuthService;
import org.junit.jupiter.api.*;
import org.mockito.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AuthServiceTest {
    UserRepository repo = mock(UserRepository.class);
    BCryptPasswordEncoder enc = new BCryptPasswordEncoder();
    JwtUtil jwt = new JwtUtil("test-only-secret-at-least-32-characters", 3600000);
    AuthService s = new AuthService(repo, enc, jwt);
    @Test void signupHashesPasswordAndCreatesCustomer() {
        when(repo.existsByEmail("a@x.com")).thenReturn(false);
        when(repo.save(any())).thenAnswer(i -> {UserAccount u = i.getArgument(0);var f = UserAccount.class.getDeclaredField("id");f.setAccessible(true);f.set(u, 1L);return u;});
        var r = s.signup(new SignupRequest("a@x.com", "secret123", "Asha"));
        assertEquals("CUSTOMER", r.role());
        assertNotNull(r.token());
        verify(repo).save(argThat(u -> !u.getPasswordHash().equals("secret123") && enc.matches("secret123", u.getPasswordHash())));
    }
    @Test void signupDuplicateEmailFails() {
        when(repo.existsByEmail("a@x.com")).thenReturn(true);
        assertThrows(ApiException.class,() -> s.signup(new SignupRequest("a@x.com", "secret123", "Asha")));
    }
    @Test void loginWrongPasswordFails() {
        when(repo.findByEmail("a@x.com")).thenReturn(Optional.of(new UserAccount("a@x.com", enc.encode("right123"), "Asha", Role.CUSTOMER)));
        assertThrows(ApiException.class,() -> s.login(new LoginRequest("a@x.com", "wrong123")));
    }
    @Test void jwtRejectsShortSecret() {
        assertThrows(IllegalStateException.class,() -> new JwtUtil("short", 1000));
    }
}
