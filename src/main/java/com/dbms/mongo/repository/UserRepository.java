package com.dbms.mongo.repository;

import com.dbms.mongo.model.User;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface UserRepository extends MongoRepository<User, String> {
    List<User> findByAddress_City(String city);
    List<User> findByOrdersCountGreaterThan(int count);
}

