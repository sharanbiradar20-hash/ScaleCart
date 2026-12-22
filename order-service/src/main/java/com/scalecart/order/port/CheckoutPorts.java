package com.scalecart.order.port;
import java.math.BigDecimal;
// Ports for checkout orchestration. Monolith adapters call the other modules in-JVM; Phase 5 swaps in REST adapters, Phase 6 replaces synchronous orchestration with the Kafka saga.
public class CheckoutPorts{
 public interface InventoryPort{boolean reserve(Long orderId,Long productId,int quantity);void release(Long orderId,Long productId);}
 public interface PaymentPort{String charge(Long orderId,BigDecimal amount,String paymentToken);} // returns SUCCEEDED or FAILED
 public interface NotificationPort{void notifyUser(Long userId,Long orderId,String type,String message);}
}
