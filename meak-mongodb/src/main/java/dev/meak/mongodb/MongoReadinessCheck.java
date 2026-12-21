package dev.meak.mongodb;

import com.mongodb.client.MongoDatabase;
import dev.meak.context.Component;
import dev.meak.context.ReadinessCheck;
import lombok.RequiredArgsConstructor;
import org.bson.Document;

@Component
@RequiredArgsConstructor
class MongoReadinessCheck implements ReadinessCheck {
    private final MongoDatabase database;

    @Override
    public boolean ready() {
        return database.runCommand(new Document("ping", 1)).get("ok", Number.class).doubleValue() == 1;
    }
}
