package com.dbms.mongo.repository;

import com.dbms.mongo.model.Product;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface ProductRepository extends MongoRepository<Product, String> {
    List<Product> findByCategoryAndPriceLessThan(String category, double price);

    List<Product> findByCategoryOrderByRatingDesc(String category);
}

