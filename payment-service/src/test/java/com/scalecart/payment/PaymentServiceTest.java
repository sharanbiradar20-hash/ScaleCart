package com.scalecart.payment;

import com.scalecart.common.error.ApiException;
import com.scalecart.common.security.AuthPrincipal;
import com.scalecart.payment.service.PaymentService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.ActiveProfiles;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class PaymentServiceTest {
    @Autowired
    PaymentService payments;

    @Test
    void mockRuleAndIdempotency() {
        assertEquals("SUCCEEDED", payments.charge(1L, new BigDecimal("10.00"), "tok_success").getStatus());
        assertEquals("SUCCEEDED", payments.charge(1L, new BigDecimal("10.00"), "tok_fail").getStatus(),
            "second charge returns original, never double-charges");
        assertEquals("FAILED", payments.charge(2L, new BigDecimal("10.00"), "tok_fail").getStatus());
        assertThrows(ApiException.class, () -> payments.charge(3L, new BigDecimal("10.00"), "tok_nope"));
    }

    @Test
    void paymentLookupChecksOwnershipOrAdminRole() {
        payments.charge(10L, 42L, new BigDecimal("25.00"), "tok_success");

        var owner = new AuthPrincipal(42L, "owner@x.com", "CUSTOMER");
        var other = new AuthPrincipal(99L, "other@x.com", "CUSTOMER");
        var admin = new AuthPrincipal(1L, "admin@x.com", "ADMIN");

        assertEquals(10L, payments.getByOrderForCaller(10L, owner).getOrderId());
        assertEquals(10L, payments.getByOrderForCaller(10L, admin).getOrderId());

        ApiException ex = assertThrows(ApiException.class, () -> payments.getByOrderForCaller(10L, other));
        assertEquals(HttpStatus.FORBIDDEN, ex.status());
    }
}
