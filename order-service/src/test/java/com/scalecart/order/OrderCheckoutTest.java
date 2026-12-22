package com.scalecart.order;
import org.junit.jupiter.api.Test; import org.springframework.beans.factory.annotation.Autowired; import org.springframework.boot.test.context.SpringBootTest; import org.springframework.test.context.ActiveProfiles; import org.springframework.test.context.bean.override.mockito.MockitoBean;
import com.scalecart.order.dto.OrderDtos.*; import com.scalecart.order.port.*; import com.scalecart.order.service.*; import java.math.BigDecimal; import java.util.Map; import static org.junit.jupiter.api.Assertions.*; import static org.mockito.Mockito.*;
@SpringBootTest @ActiveProfiles("test") class OrderCheckoutTest{
 @Autowired CartService cart; @Autowired OrderService orders;
 @MockitoBean ProductCatalogPort catalog; @MockitoBean CheckoutPorts.InventoryPort inventory; @MockitoBean CheckoutPorts.PaymentPort payment; @MockitoBean CheckoutPorts.NotificationPort notifications;
 void stubCatalog(){when(catalog.getProduct(1L)).thenReturn(new ProductCatalogPort.ProductInfo(1L,"Gadget",new BigDecimal("500.00"),true));
  when(catalog.getProducts(any())).thenReturn(Map.of(1L,new ProductCatalogPort.ProductInfo(1L,"Gadget",new BigDecimal("500.00"),true)));}
 @Test void checkoutConfirmsOnPaymentSuccess(){stubCatalog();when(inventory.reserve(anyLong(),eq(1L),eq(2))).thenReturn(true);when(payment.charge(anyLong(),any(),eq("tok_success"))).thenReturn("SUCCEEDED");
  cart.addItem(11L,new AddItemRequest(1L,2));var order=orders.checkout(11L,new CheckoutRequest("tok_success"));
  assertEquals("CONFIRMED",order.status());assertEquals(new BigDecimal("1000.00"),order.totalAmount());assertEquals(0,cart.getCart(11L).items().size());}
 @Test void checkoutCancelsAndReleasesOnPaymentFailure(){stubCatalog();when(inventory.reserve(anyLong(),eq(1L),eq(1))).thenReturn(true);when(payment.charge(anyLong(),any(),eq("tok_fail"))).thenReturn("FAILED");
  cart.addItem(12L,new AddItemRequest(1L,1));var order=orders.checkout(12L,new CheckoutRequest("tok_fail"));
  assertEquals("CANCELLED",order.status());verify(inventory).release(order.id(),1L);}
 @Test void emptyCartCheckoutIsRejected(){assertThrows(Exception.class,()->orders.checkout(13L,new CheckoutRequest("tok_success")));}
}
