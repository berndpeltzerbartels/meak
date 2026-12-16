package dev.meak.mongodb;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoDatabase;
import lombok.RequiredArgsConstructor;
import dev.meak.context.Bean;
import dev.meak.context.Component;
import dev.meak.context.Value;

@Component
@RequiredArgsConstructor
class SimpleMongoDatabaseProvider {
    private final MongoClient mongoClient;

    @Value("meak.mongo.database")
    private String databaseName;

    @Bean
    MongoDatabase mongoDatabase() {
        return mongoClient.getDatabase(databaseName);
    }
}
