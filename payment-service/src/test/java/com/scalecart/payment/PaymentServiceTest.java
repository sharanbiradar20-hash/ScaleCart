package com.scalecart.payment;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import com.scalecart.common.error.ApiException;
import com.scalecart.payment.service.PaymentService;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class PaymentServiceTest {
    @Autowired PaymentService payments;
    @Test void mockRuleAndIdempotency() {
        assertEquals("SUCCEEDED", payments.charge(1L, new BigDecimal("10.00"), "tok_success").getStatus());
        assertEquals("SUCCEEDED", payments.charge(1L, new BigDecimal("10.00"), "tok_fail").getStatus(), "second charge returns original, never double-charges");
        assertEquals("FAILED", payments.charge(2L, new BigDecimal("10.00"), "tok_fail").getStatus());
        assertThrows(ApiException.class,() -> payments.charge(3L, new BigDecimal("10.00"), "tok_nope"));
    }
}
