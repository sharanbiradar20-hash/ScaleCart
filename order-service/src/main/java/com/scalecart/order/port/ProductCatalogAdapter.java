package com.scalecart.order.port;
import com.scalecart.common.error.ApiException; import com.scalecart.product.repository.ProductRepository; import org.springframework.stereotype.Component; import java.util.*; import java.util.stream.Collectors;
@Component public class ProductCatalogAdapter implements ProductCatalogPort{
 private final ProductRepository repo; public ProductCatalogAdapter(ProductRepository repo){this.repo=repo;}
 public ProductInfo getProduct(Long id){var p=repo.findById(id).orElseThrow(()->ApiException.notFound("Product not found: "+id));if(!p.isActive())throw ApiException.badRequest("Product is not available: "+id);return new ProductInfo(p.getId(),p.getName(),p.getPrice(),p.isActive());}
 public Map<Long,ProductInfo> getProducts(Collection<Long> ids){return repo.findAllById(ids).stream().collect(Collectors.toMap(p->p.getId(),p->new ProductInfo(p.getId(),p.getName(),p.getPrice(),p.isActive())));}
}
