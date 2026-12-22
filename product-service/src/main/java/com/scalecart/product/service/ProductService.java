package com.scalecart.product.service;

import com.scalecart.common.dto.PageResponse;
import com.scalecart.common.error.ApiException;
import com.scalecart.product.domain.Product;
import com.scalecart.product.dto.ProductDtos.*;
import com.scalecart.product.repository.ProductRepository;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProductService {
    private final ProductRepository repo;
    public ProductService(ProductRepository repo) {
        this.repo = repo;
    }
    static ProductResponse toResponse(Product p) {
        return new ProductResponse(p.getId(), p.getName(), p.getDescription(), p.getPrice(), p.getCategory(), p.isActive());
    }
    // Cap page size so one request can never pull the whole catalog into memory.
    static Pageable pageable(int page, int size, String sort) {
        int s = Math.min(Math.max(size, 1), 100);
        int pg = Math.max(page, 0);
        Sort st = switch (sort == null ? "" : sort) {
            case "priceAsc" -> Sort.by("price").ascending();
            case "priceDesc" -> Sort.by("price").descending();
            case "name" -> Sort.by("name").ascending();
            default -> Sort.by("id").ascending();
        };
        return PageRequest.of(pg, s, st);
    }
    public PageResponse<ProductResponse> list(int page, int size, String sort) {
        return PageResponse.of(repo.findByActiveTrue(pageable(page, size, sort)).map(ProductService::toResponse));
    }
    public PageResponse<ProductResponse> search(String q, int page, int size, String sort) {
        if (q == null || q.isBlank()) return list(page, size, sort);
        return PageResponse.of(repo.search(q.trim(), pageable(page, size, sort)).map(ProductService::toResponse));
    }
    public ProductResponse get(Long id) {
        return get(id, false);
    }
    public ProductResponse get(Long id, boolean includeInactive) {
        Product p = find(id);
        if (!includeInactive && !p.isActive()) throw ApiException.notFound("Product not found: " + id);
        return toResponse(p);
    }
    public Product find(Long id) {
        return repo.findById(id).orElseThrow(() -> ApiException.notFound("Product not found: " + id));
    }
    @Transactional public ProductResponse create(ProductRequest r) {
        Product p = new Product(r.name(), r.description(), r.price(), r.category());
        if (r.active() != null && !r.active()) p.update(r.name(), r.description(), r.price(), r.category(), false);
        return toResponse(repo.save(p));
    }
    @Transactional public ProductResponse update(Long id, ProductRequest r) {
        Product p = find(id);
        p.update(r.name(), r.description(), r.price(), r.category(), r.active() == null || r.active());
        return toResponse(repo.save(p));
    }
    @Transactional public void delete(Long id) {
        repo.delete(find(id));
    }
}
