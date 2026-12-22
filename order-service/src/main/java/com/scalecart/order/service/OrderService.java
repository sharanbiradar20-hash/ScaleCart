package com.scalecart.order.service;
import com.scalecart.common.error.ApiException; import com.scalecart.order.domain.*; import com.scalecart.order.dto.OrderDtos.*; import com.scalecart.order.port.ProductCatalogPort; import com.scalecart.order.repository.*; import org.springframework.stereotype.Service; import org.springframework.transaction.annotation.Transactional; import java.math.BigDecimal; import java.util.*;
@Service public class OrderService{
 private final CartRepository carts; private final OrderRepository orders; private final ProductCatalogPort catalog;
 public OrderService(CartRepository carts,OrderRepository orders,ProductCatalogPort catalog){this.carts=carts;this.orders=orders;this.catalog=catalog;}
 // Checkout snapshots prices into order_items and clears the cart in one transaction. Status starts PENDING; Phase 4 adds stock reservation + mock payment.
 @Transactional public OrderResponse checkout(Long userId,CheckoutRequest r){
  Cart cart=carts.findByUserId(userId).orElseThrow(()->ApiException.badRequest("Cart is empty"));
  if(cart.getItems().isEmpty())throw ApiException.badRequest("Cart is empty");
  var infos=catalog.getProducts(cart.getItems().stream().map(CartItem::getProductId).toList());
  BigDecimal total=BigDecimal.ZERO;List<OrderItem> items=new ArrayList<>();
  Order order=new Order(userId,BigDecimal.ZERO);
  for(var ci:cart.getItems()){var info=infos.get(ci.getProductId());if(info==null||!info.active())throw ApiException.badRequest("Product is not available: "+ci.getProductId());total=total.add(info.price().multiply(BigDecimal.valueOf(ci.getQuantity())));items.add(new OrderItem(order,ci.getProductId(),info.name(),info.price(),ci.getQuantity()));}
  order.setTotalAmount(total);order.getItems().addAll(items);
  Order saved=orders.save(order);cart.getItems().clear();carts.save(cart);return toResponse(saved);}
 @Transactional(readOnly=true) public List<OrderResponse> listOrders(Long userId){return orders.findByUserIdOrderByIdDesc(userId).stream().map(OrderService::toResponse).toList();}
 @Transactional(readOnly=true) public OrderResponse getOrder(Long userId,Long id){return toResponse(orders.findByIdAndUserId(id,userId).orElseThrow(()->ApiException.notFound("Order not found: "+id)));}
 static OrderResponse toResponse(Order o){return new OrderResponse(o.getId(),o.getStatus().name(),o.getTotalAmount(),o.getCreatedAt(),o.getItems().stream().map(i->new OrderItemResponse(i.getProductId(),i.getProductName(),i.getUnitPrice(),i.getQuantity())).toList());}
}
