package com.scalecart.order.service;
import com.scalecart.common.error.ApiException; import com.scalecart.order.domain.*; import com.scalecart.order.dto.OrderDtos.*; import com.scalecart.order.port.*; import com.scalecart.order.repository.*; import org.springframework.stereotype.Service; import org.springframework.transaction.PlatformTransactionManager; import org.springframework.transaction.annotation.Transactional; import org.springframework.transaction.support.TransactionTemplate; import java.math.BigDecimal; import java.util.*;
@Service public class OrderService{
 private final CartRepository carts; private final OrderRepository orders; private final ProductCatalogPort catalog;
 private final CheckoutPorts.InventoryPort inventory; private final CheckoutPorts.PaymentPort payment; private final CheckoutPorts.NotificationPort notifications;
 private final TransactionTemplate tx;
 public OrderService(CartRepository carts,OrderRepository orders,ProductCatalogPort catalog,CheckoutPorts.InventoryPort inventory,CheckoutPorts.PaymentPort payment,CheckoutPorts.NotificationPort notifications,PlatformTransactionManager tm){
  this.carts=carts;this.orders=orders;this.catalog=catalog;this.inventory=inventory;this.payment=payment;this.notifications=notifications;this.tx=new TransactionTemplate(tm);}
 // Checkout orchestration (synchronous in the monolith; Phase 6 turns this into a Kafka saga).
 // Each step commits separately on purpose: if payment fails we must KEEP the CANCELLED order and the stock release, not roll everything back.
 public OrderResponse checkout(Long userId,CheckoutRequest r){
  String token=r==null?null:r.paymentToken();
  if(!"tok_success".equals(token)&&!"tok_fail".equals(token))throw ApiException.badRequest("Invalid payment token: use tok_success or tok_fail (mock gateway)");
  Order order=tx.execute(s->createOrder(userId));
  notifications.notifyUser(userId,order.getId(),"ORDER_CREATED","Order "+order.getId()+" created and pending payment");
  List<OrderItem> reserved=new ArrayList<>();
  for(var item:order.getItems()){
   if(!inventory.reserve(order.getId(),item.getProductId(),item.getQuantity())){
    reserved.forEach(i->inventory.release(order.getId(),i.getProductId()));
    updateStatus(order.getId(),OrderStatus.CANCELLED);
    notifications.notifyUser(userId,order.getId(),"ORDER_CANCELLED","Order "+order.getId()+" cancelled: insufficient stock");
    throw ApiException.conflict("Insufficient stock for product: "+item.getProductId());}
   reserved.add(item);}
  String paymentStatus=payment.charge(order.getId(),order.getTotalAmount(),token);
  if(!"SUCCEEDED".equals(paymentStatus)){
   reserved.forEach(i->inventory.release(order.getId(),i.getProductId()));
   updateStatus(order.getId(),OrderStatus.CANCELLED);
   notifications.notifyUser(userId,order.getId(),"ORDER_CANCELLED","Order "+order.getId()+" cancelled: payment failed, stock released");
   order.setStatus(OrderStatus.CANCELLED);return toResponse(order);}
  updateStatus(order.getId(),OrderStatus.CONFIRMED);
  notifications.notifyUser(userId,order.getId(),"ORDER_CONFIRMED","Order "+order.getId()+" confirmed");
  order.setStatus(OrderStatus.CONFIRMED);return toResponse(order);}
 private Order createOrder(Long userId){
  Cart cart=carts.findByUserId(userId).orElseThrow(()->ApiException.badRequest("Cart is empty"));
  if(cart.getItems().isEmpty())throw ApiException.badRequest("Cart is empty");
  var infos=catalog.getProducts(cart.getItems().stream().map(CartItem::getProductId).toList());
  BigDecimal total=BigDecimal.ZERO;Order order=new Order(userId,BigDecimal.ZERO);
  for(var ci:cart.getItems()){var info=infos.get(ci.getProductId());if(info==null||!info.active())throw ApiException.badRequest("Product is not available: "+ci.getProductId());total=total.add(info.price().multiply(BigDecimal.valueOf(ci.getQuantity())));order.getItems().add(new OrderItem(order,ci.getProductId(),info.name(),info.price(),ci.getQuantity()));}
  order.setTotalAmount(total);Order saved=orders.save(order);cart.getItems().clear();carts.save(cart);
  // Return a detached copy: open-in-view is off and checkout orchestration runs outside this transaction.
  Order copy=new Order(saved.getUserId(),saved.getTotalAmount());copy.setId(saved.getId());copy.setStatus(saved.getStatus());
  saved.getItems().forEach(i->copy.getItems().add(new OrderItem(copy,i.getProductId(),i.getProductName(),i.getUnitPrice(),i.getQuantity())));
  return copy;}
 private void updateStatus(Long orderId,OrderStatus status){tx.executeWithoutResult(s->orders.findById(orderId).ifPresent(o->{o.setStatus(status);orders.save(o);}));}
 @Transactional(readOnly=true) public List<OrderResponse> listOrders(Long userId){return orders.findByUserIdOrderByIdDesc(userId).stream().map(OrderService::toResponse).toList();}
 @Transactional(readOnly=true) public OrderResponse getOrder(Long userId,Long id){return toResponse(orders.findByIdAndUserId(id,userId).orElseThrow(()->ApiException.notFound("Order not found: "+id)));}
 static OrderResponse toResponse(Order o){return new OrderResponse(o.getId(),o.getStatus().name(),o.getTotalAmount(),o.getCreatedAt(),o.getItems().stream().map(i->new OrderItemResponse(i.getProductId(),i.getProductName(),i.getUnitPrice(),i.getQuantity())).toList());}
}
