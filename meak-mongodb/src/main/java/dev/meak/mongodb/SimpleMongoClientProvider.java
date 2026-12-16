package dev.meak.mongodb;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import lombok.RequiredArgsConstructor;
import dev.meak.context.Bean;
import dev.meak.context.Component;
import dev.meak.context.Value;

@Component
@RequiredArgsConstructor
class SimpleMongoClientProvider {

    @Value(value = "meak.mongo.connection-string", mandatory = false)
    private String connectionString;

    @Bean
    MongoClient mongoClient() {
        if (connectionString == null || connectionString.isBlank()) {
            return MongoClients.create();
        }
        return MongoClients.create(connectionString);
    }
}
