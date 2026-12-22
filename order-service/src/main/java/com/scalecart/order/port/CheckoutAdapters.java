package com.scalecart.order.port;
import org.springframework.beans.factory.annotation.Value; import org.springframework.stereotype.Component; import org.springframework.web.client.RestClient; import java.math.BigDecimal; import java.util.Map;
// REST adapters for checkout orchestration. Internal calls carry X-Internal-Key; user JWTs stay at the edge.
@Component class InventoryAdapter implements CheckoutPorts.InventoryPort{
 private final RestClient client; private final String key;
 InventoryAdapter(@Value("${scalecart.services.inventory-url}") String url,@Value("${scalecart.internal.api-key:}") String key){this.client=RestClient.create(url);this.key=key;}
 public boolean reserve(Long o,Long p,int q){var r=client.post().uri("/api/internal/inventory/reserve").header("X-Internal-Key",key).body(Map.of("orderId",o,"productId",p,"quantity",q)).retrieve().body(Map.class);return r!=null&&Boolean.TRUE.equals(r.get("reserved"));}
 public void release(Long o,Long p){client.post().uri("/api/internal/inventory/release").header("X-Internal-Key",key).body(Map.of("orderId",o,"productId",p)).retrieve().toBodilessEntity();}
}
@Component class PaymentAdapter implements CheckoutPorts.PaymentPort{
 private final RestClient client; private final String key;
 PaymentAdapter(@Value("${scalecart.services.payment-url}") String url,@Value("${scalecart.internal.api-key:}") String key){this.client=RestClient.create(url);this.key=key;}
 public String charge(Long o,BigDecimal a,String t){var r=client.post().uri("/api/internal/payments/charge").header("X-Internal-Key",key).body(Map.of("orderId",o,"amount",a,"paymentToken",t)).retrieve().body(Map.class);return r==null?"FAILED":String.valueOf(r.get("status"));}
}
@Component class NotificationAdapter implements CheckoutPorts.NotificationPort{
 private final RestClient client; private final String key;
 NotificationAdapter(@Value("${scalecart.services.notification-url}") String url,@Value("${scalecart.internal.api-key:}") String key){this.client=RestClient.create(url);this.key=key;}
 public void notifyUser(Long u,Long o,String t,String m){client.post().uri("/api/internal/notifications").header("X-Internal-Key",key).body(Map.of("userId",u,"orderId",o,"type",t,"message",m)).retrieve().toBodilessEntity();}
}
