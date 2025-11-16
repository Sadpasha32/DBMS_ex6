package com.dbms.mongo;

import org.bson.Document;
import org.bson.json.JsonWriterSettings;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.aggregation.AggregationResults;
import org.springframework.data.mongodb.core.index.Index;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;

import java.util.List;
import java.util.Map;

@SpringBootApplication
public class MongoDzApplication {

	public static void main(String[] args) {
		SpringApplication.run(MongoDzApplication.class, args);
	}

	@Bean
	CommandLineRunner mongoNativeRunner(MongoTemplate mongoTemplate) {
		return args -> {
			System.out.println("===== Mongo Native Queries Demo =====");

			// 1. Пользователи из Москвы
			System.out.println("\n1) Users from Moscow:");
			Query usersFromMoscowQuery = new Query(Criteria.where("address.city").is("Москва"));
			List<Map> usersFromMoscow = mongoTemplate.find(usersFromMoscowQuery, Map.class, "users");
			usersFromMoscow.forEach(System.out::println);

			// 2. Товары категории 'телефоны' дешевле 30000
			System.out.println("\n2) Products category 'телефоны' with price < 30000:");
			Query phonesUnder30kQuery = new Query(Criteria.where("category").is("телефоны")
					.and("price").lt(30000));
			List<Map> phonesUnder30k = mongoTemplate.find(phonesUnder30kQuery, Map.class, "products");
			phonesUnder30k.forEach(System.out::println);

			// 3. Топ-3 товара по рейтингу
			System.out.println("\n3) Top 3 products by rating:");
			Query top3ByRatingQuery = new Query().with(Sort.by(Sort.Direction.DESC, "rating")).limit(3);
			List<Map> top3Products = mongoTemplate.find(top3ByRatingQuery, Map.class, "products");
			top3Products.forEach(System.out::println);

			// 4. Средняя цена по категориям (агрегация)
			System.out.println("\n4) Average price per category:");
			Aggregation avgPriceAgg = Aggregation.newAggregation(
					Aggregation.group("$category").avg("$price").as("avgPrice")
			);
			AggregationResults<Map> avgPriceResults = mongoTemplate.aggregate(avgPriceAgg, "products", Map.class);
			avgPriceResults.getMappedResults().forEach(System.out::println);

			// 5. Общее количество товаров каждого типа
			System.out.println("\n5) Total count per category (телефоны, ноутбуки, планшеты):");
			Aggregation totalCountAgg = Aggregation.newAggregation(
					Aggregation.match(Criteria.where("category").in("телефоны", "ноутбуки", "планшеты")),
					Aggregation.group("$category").count().as("totalCount")
			);
			AggregationResults<Map> totalCountResults = mongoTemplate.aggregate(totalCountAgg, "products", Map.class);
			totalCountResults.getMappedResults().forEach(System.out::println);

			// 6. Пользователи с более чем 3 заказами, сортировка по количеству заказов
			System.out.println("\n6) Users with ordersCount > 3 sorted by ordersCount desc:");
			Query usersWithMoreThan3OrdersQuery = new Query(Criteria.where("ordersCount").gt(3))
					.with(Sort.by(Sort.Direction.DESC, "ordersCount"));
			List<Map> activeUsers = mongoTemplate.find(usersWithMoreThan3OrdersQuery, Map.class, "users");
			activeUsers.forEach(System.out::println);

			// 7. Индексация и explain()
			System.out.println("\n7) Create indexes on products(category, price) and run explain():");

			// Создаём индексы для полей category и price
			mongoTemplate.indexOps("products").ensureIndex(new Index().on("category", Sort.Direction.ASC));
			mongoTemplate.indexOps("products").ensureIndex(new Index().on("price", Sort.Direction.ASC));
			System.out.println("Indexes on 'category' and 'price' ensured for 'products' collection.");

			// Запрос по категории с .explain()
			Query categoryQuery = new Query(Criteria.where("category").is("телефоны"));
			Document explainResult = mongoTemplate.execute("products", collection ->
					collection.find(categoryQuery.getQueryObject())
							.explain(Document.class)
			);

			System.out.println("Explain output for { category: 'телефоны' } query:");
			// Красивый вывод JSON с отступами
			JsonWriterSettings prettySettings = JsonWriterSettings.builder()
					.indent(true)
					.newLineCharacters("\n")
					.build();
			System.out.println(explainResult.toJson(prettySettings));

			System.out.println("===== End of Mongo Native Queries Demo =====");
		};
	}
}
