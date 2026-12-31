package dev.meak.mongodb;

import com.mongodb.client.ChangeStreamIterable;
import com.mongodb.client.MongoChangeStreamCursor;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.changestream.ChangeStreamDocument;
import com.mongodb.client.model.changestream.FullDocument;
import com.mongodb.client.model.changestream.OperationType;
import dev.meak.context.AppContext;
import dev.meak.context.AppContextInitializedEvent;
import org.bson.Document;
import org.junit.jupiter.api.Test;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class MongoWatchDispatcherTest {

    @MongoDocument("orders")
    record Order(@MongoId String number, @MongoField("qty") int quantity) {}

    static class OrderWatcher {
        final LinkedBlockingQueue<MongoChangeEvent<Order>> events = new LinkedBlockingQueue<>();

        @MongoWatch(Order.class)
        void changed(MongoChangeEvent<Order> event) {
            events.add(event);
        }
    }

    @Test
    @SuppressWarnings("unchecked")
    void dispatchesMappedUpdatesAndDeletesWithoutFullDocuments() throws InterruptedException {
        var database = mock(MongoDatabase.class);
        MongoCollection<Document> collection = mock(MongoCollection.class);
        ChangeStreamIterable<Document> stream = mock(ChangeStreamIterable.class);
        MongoChangeStreamCursor<ChangeStreamDocument<Document>> cursor = mock(MongoChangeStreamCursor.class);
        ChangeStreamDocument<Document> update = mock(ChangeStreamDocument.class);
        ChangeStreamDocument<Document> deletion = mock(ChangeStreamDocument.class);
        when(database.getCollection("orders")).thenReturn(collection);
        when(collection.watch()).thenReturn(stream);
        when(stream.fullDocument(FullDocument.UPDATE_LOOKUP)).thenReturn(stream);
        when(stream.iterator()).thenReturn(cursor);
        when(cursor.hasNext()).thenReturn(true, true, false);
        when(cursor.next()).thenReturn(update).thenReturn(deletion);
        when(update.getOperationType()).thenReturn(OperationType.UPDATE);
        when(update.getFullDocument()).thenReturn(new Document("_id", "o1").append("qty", 3));
        when(deletion.getOperationType()).thenReturn(OperationType.DELETE);

        var watcher = new OrderWatcher();
        new MongoWatchDispatcher(database).startWatchers(eventFor(watcher));

        assertEquals(new MongoChangeEvent<>(Order.class, "orders", "update", new Order("o1", 3)),
                watcher.events.poll(5, TimeUnit.SECONDS));
        assertEquals(new MongoChangeEvent<>(Order.class, "orders", "delete", null),
                watcher.events.poll(5, TimeUnit.SECONDS));
    }

    @Test
    void rejectsWatchMethodWithoutParameter() {
        var dispatcher = new MongoWatchDispatcher(null);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> dispatcher.startWatchers(eventFor(new InvalidWatcher())));

        assertEquals("@MongoWatch method must have exactly one parameter: "
                + "void dev.meak.mongodb.MongoWatchDispatcherTest$InvalidWatcher.changed()", exception.getMessage());
    }

    @Test
    void rejectsUnsupportedWatchParameter() {
        var dispatcher = new MongoWatchDispatcher(null);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> dispatcher.startWatchers(eventFor(new InvalidParameterWatcher())));

        assertEquals("@MongoWatch parameter must be MongoChangeEvent or @MongoDocument: "
                + "void dev.meak.mongodb.MongoWatchDispatcherTest$InvalidParameterWatcher.changed(java.lang.String)",
                exception.getMessage());
    }

    static class InvalidWatcher {
        @MongoWatch(Customer.class)
        void changed() {
        }
    }

    static class InvalidParameterWatcher {
        @MongoWatch(Customer.class)
        void changed(String value) {
        }
    }

    @MongoDocument("customers")
    record Customer(String id) {
    }

    private AppContextInitializedEvent eventFor(Object... singletons) {
        return new AppContextInitializedEvent(new AppContext() {
            @Override
            public <T> T getSingleton(Class<T> type) {
                throw new UnsupportedOperationException();
            }

            @Override
            public <T> Optional<T> getOptionalSingleton(Class<T> type) {
                throw new UnsupportedOperationException();
            }

            @Override
            public Collection<Object> getSingletons() {
                return List.of(singletons);
            }
        });
    }
}
