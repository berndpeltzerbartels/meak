package dev.meak.mongodb;

import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoDatabase;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers
class MongoDbSystemTest {
    @Container
    static final MongoDBContainer MONGODB = new MongoDBContainer("mongo:7.0");

    private static MongoDatabase database;
    private CustomerRepository repository;

    @BeforeAll
    static void createDatabase() {
        database = MongoClients.create(MONGODB.getReplicaSetUrl()).getDatabase("meak_system_tests");
    }

    @BeforeEach
    void setUp() {
        database.getCollection("customers").drop();
        repository = new MongoRepositoryProxyFactory<CustomerRepository>(database).createProxy(CustomerRepository.class);
        repository.save(new Customer("c1", "Ada", "Lovelace", CustomerType.PREMIUM, "not persisted"));
        repository.save(new Customer("c2", "Grace", "Hopper", CustomerType.DEFAULT, "not persisted"));
    }

    @Test
    void findsById() {
        var customer = repository.findById("c1").orElseThrow();

        assertThat(customer.lastName).isEqualTo("Lovelace");
        assertThat(customer.type).isEqualTo(CustomerType.PREMIUM);
    }

    @Test
    void findsAllDocuments() {
        List<Customer> customers = repository.findAll();

        assertThat(customers).extracting(customer -> customer.id).containsExactlyInAnyOrder("c1", "c2");
    }

    @Test
    void countsDocuments() {
        assertThat(repository.count()).isEqualTo(2);
    }

    @Test
    void savesWithUpsert() {
        repository.save(new Customer("c3", "Katherine", "Johnson", CustomerType.DEFAULT, "not persisted"));

        assertThat(repository.findById("c3").orElseThrow().lastName).isEqualTo("Johnson");
    }

    @Test
    void updatesExistingDocumentWithSave() {
        repository.save(new Customer("c1", "Augusta", "Lovelace", CustomerType.PREMIUM, "changed"));

        Customer customer = repository.findById("c1").orElseThrow();
        assertThat(customer.firstName).isEqualTo("Augusta");
        assertThat(customer.notStored).isNull();
    }

    @Test
    void deletesEntity() {
        assertThat(repository.delete(repository.findById("c1").orElseThrow())).isTrue();

        assertThat(repository.findById("c1")).isEmpty();
    }

    @Test
    void deletesById() {
        assertThat(repository.deleteById("c1")).isTrue();

        assertThat(repository.findById("c1")).isEmpty();
    }

    @Test
    void executesJsonQueryReturningList() {
        List<Customer> customers = repository.findByLastName("Lovelace");

        assertThat(customers).extracting(customer -> customer.id).containsExactly("c1");
    }

    @Test
    void executesJsonQueryReturningOptional() {
        var customer = repository.findOneByFirstName("Grace");

        assertThat(customer).isPresent();
        assertThat(customer.get().id).isEqualTo("c2");
    }

    @Test
    void persistsAndQueriesJavaTimeAsBsonDates() {
        var events = new MongoRepositoryProxyFactory<EventRepository>(database).createProxy(EventRepository.class);
        var collection = database.getCollection("events");
        collection.drop();
        var event = new Event("e1", LocalDate.of(2024, 2, 29),
                LocalDateTime.parse("2024-03-31T02:30:00.123"), Instant.ofEpochMilli(-1));
        events.save(event);
        events.save(new Event("e2", event.day().plusDays(1), event.start().plusHours(1), Instant.EPOCH));
        var stored = collection.find(new org.bson.Document("_id", "e1")).first();
        assertThat(stored.getDate("day").toInstant()).isEqualTo(Instant.parse("2024-02-29T00:00:00Z"));
        assertThat(stored.getDate("start").toInstant()).isEqualTo(Instant.parse("2024-03-31T02:30:00.123Z"));
        assertThat(stored.getDate("created").getTime()).isEqualTo(-1);
        assertThat(events.findById("e1")).contains(event);
        assertThat(events.findOn(event.day())).containsExactly(event);
        assertThat(events.findBetween(event.start(), event.start().plusHours(1))).containsExactly(event);
        assertThat(events.findCreated(event.created())).contains(event);
    }

    @MongoDocument("events")
    record Event(String id, LocalDate day, LocalDateTime start, Instant created) {}

    @MongoRepository
    interface EventRepository extends MongoCrudRepository<Event, String> {
        @MongoQuery("{ day: ?0 }")
        List<Event> findOn(LocalDate day);

        @MongoQuery("{ start: { $gte: ?0, $lt: ?1 } }")
        List<Event> findBetween(LocalDateTime start, LocalDateTime end);

        @MongoQuery("{ created: ?0 }")
        Optional<Event> findCreated(Instant created);
    }

    @MongoRepository
    interface CustomerRepository extends MongoCrudRepository<Customer, String> {
        @MongoQuery("{ lastName: ?0 }")
        List<Customer> findByLastName(String lastName);

        @MongoQuery("{ first: ?0 }")
        Optional<Customer> findOneByFirstName(String firstName);
    }

    @MongoDocument("customers")
    static class Customer {
        @MongoId
        String id;

        @MongoField("first")
        String firstName;

        String lastName;
        CustomerType type;

        @MongoIgnore
        String notStored;

        Customer() {
        }

        Customer(String id, String firstName, String lastName, CustomerType type, String notStored) {
            this.id = id;
            this.firstName = firstName;
            this.lastName = lastName;
            this.type = type;
            this.notStored = notStored;
        }
    }

    enum CustomerType {
        DEFAULT,
        PREMIUM
    }

    @MongoDocument("prices")
    record Price(String id, BigInteger units, BigDecimal amount) {}

    @MongoRepository
    interface Prices extends MongoCrudRepository<Price, String> {
        @MongoQuery("{ units: ?0, amount: { $gte: ?1 } }")
        List<Price> atLeast(BigInteger units, BigDecimal amount);
    }

    @Test
    void storesAndQueriesAdjacentDecimal128ValuesExactly() {
        database.getCollection("prices").drop();
        var prices = new MongoRepositoryProxyFactory<Prices>(database).createProxy(Prices.class);
        var units = new BigInteger("123456789012345678901234567890");
        var amount = new BigDecimal("9007199254740993.000000000001");
        var high = new Price("high", units, amount);
        prices.save(high);
        prices.save(new Price("low", units, amount.subtract(amount.ulp())));
        prices.save(new Price("other", units.add(BigInteger.ONE), amount));
        assertThat(prices.findById("high")).contains(high);
        assertThat(prices.atLeast(units, amount)).containsExactly(high);
    }
}
