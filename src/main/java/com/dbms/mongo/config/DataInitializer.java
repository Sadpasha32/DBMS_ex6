package com.dbms.mongo.config;

import com.dbms.mongo.model.Product;
import com.dbms.mongo.model.User;
import com.dbms.mongo.repository.ProductRepository;
import com.dbms.mongo.repository.UserRepository;
import net.datafaker.Faker;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;

@Configuration
public class DataInitializer {

    @Bean
    CommandLineRunner initData(UserRepository userRepository,
                               ProductRepository productRepository) {
        return args -> {
            userRepository.deleteAll();
            productRepository.deleteAll();

            Faker faker = new Faker(new Locale("ru"));
            Random random = new Random();

            // Генерация пользователей (минимум 5)
            List<User> users = new ArrayList<>();
            for (int i = 0; i < 5; i++) {
                String city = faker.address().city();
                String street = faker.address().streetName();
                String houseNumber = String.valueOf(faker.number().numberBetween(1, 100));
                String apartment = String.valueOf(faker.number().numberBetween(1, 200));

                User.Address address = User.Address.builder()
                        .city(city)
                        .street(street)
                        .houseNumber(houseNumber)
                        .apartment(apartment)
                        .build();

                Instant registrationDate = faker.timeAndDate()
                        .between(
                                Instant.parse("2022-01-01T00:00:00Z"),
                                Instant.parse("2024-12-31T23:59:59Z")
                        )
                        .atZone(ZoneOffset.UTC)
                        .toInstant();

                int ordersCount = random.nextInt(10); // 0-9 заказов

                User user = User.builder()
                        .username(faker.name().firstName())
                        .email(faker.internet().emailAddress())
                        .registrationDate(registrationDate)
                        .address(address)
                        .ordersCount(ordersCount)
                        .build();

                users.add(user);
            }

            // Генерация продуктов (минимум 10)
            List<Product> products = new ArrayList<>();
            String[] categories = {"телефоны", "ноутбуки", "планшеты"};

            for (int i = 0; i < 10; i++) {
                String category = categories[random.nextInt(categories.length)];
                String name;
                switch (category) {
                    case "телефоны" -> name = faker.company().name() + " Phone";
                    case "ноутбуки" -> name = faker.company().name() + " Laptop";
                    case "планшеты" -> name = faker.company().name() + " Tablet";
                    default -> name = faker.commerce().productName();
                }

                double price = switch (category) {
                    case "телефоны" -> faker.number().numberBetween(10000, 60000);
                    case "ноутбуки" -> faker.number().numberBetween(40000, 120000);
                    case "планшеты" -> faker.number().numberBetween(15000, 50000);
                    default -> faker.number().numberBetween(1000, 100000);
                };

                int stockQuantity = faker.number().numberBetween(1, 50);
                double rating = Math.round((1.0 + random.nextDouble() * 4.0) * 10.0) / 10.0; // 1.0 - 5.0 с точностью 0.1

                Product product = Product.builder()
                        .name(name)
                        .price(price)
                        .category(category)
                        .stockQuantity(stockQuantity)
                        .rating(rating)
                        .build();

                products.add(product);
            }

            userRepository.saveAll(users);
            productRepository.saveAll(products);
        };
    }
}
