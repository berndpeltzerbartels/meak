package dev.meak.mongodb;

import org.bson.Document;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.*;

class MongoMapperTest {

    private final MongoMapper mapper = new MongoMapper();

    @Test
    void mapsClassToDocument() {
        var customer = new Customer();
        customer.id = "c1";
        customer.firstName = "Ada";
        customer.lastName = "Lovelace";
        customer.internalNote = "ignored";

        Document document = mapper.toDocument(customer);

        assertEquals("c1", document.get("_id"));
        assertEquals("Ada", document.get("first_name"));
        assertEquals("Lovelace", document.get("lastName"));
        assertFalse(document.containsKey("internalNote"));
    }

    @Test
    void mapsDocumentToClass() {
        Document document = new Document("_id", "c1")
                .append("first_name", "Ada")
                .append("lastName", "Lovelace");

        Customer customer = mapper.toObject(document, Customer.class);

        assertEquals("c1", customer.id);
        assertEquals("Ada", customer.firstName);
        assertEquals("Lovelace", customer.lastName);
    }

    @Test
    void mapsRecord() {
        Document document = mapper.toDocument(new Product("p1", "Board"));

        assertEquals("p1", document.get("_id"));
        assertEquals("Board", document.get("name"));
        assertEquals(new Product("p1", "Board"), mapper.toObject(document, Product.class));
    }

    @Test
    void mapsDateFieldsAtUtcWithMillisecondPrecision() {
        var item = new Appointment();
        item.day = LocalDate.of(2024, 2, 29);
        item.start = LocalDateTime.parse("2024-03-31T02:30:00.123456789");
        item.created = Instant.parse("1969-12-31T23:59:59.999999999Z");
        var document = mapper.toDocument(item);
        assertEquals(Date.from(Instant.parse("2024-02-29T00:00:00Z")), document.get("day"));
        assertEquals(Date.from(Instant.parse("2024-03-31T02:30:00.123Z")), document.get("start"));
        assertEquals(new Date(-1), document.get("created"));
        var result = mapper.toObject(document, Appointment.class);
        assertEquals(item.day, result.day);
        assertEquals(item.start.withNano(123000000), result.start);
        assertEquals(Instant.ofEpochMilli(-1), result.created);
    }

    @Test
    void leavesMissingDatesNull() {
        var result = mapper.toObject(new Document("_id", "a"), Appointment.class);
        assertNull(result.day);
        assertNull(result.start);
        assertNull(result.created);
        assertEquals(new Document("_id", "a"), mapper.toDocument(result));
    }

    @MongoDocument("appointments")
    static class Appointment {
        String id;
        LocalDate day;
        LocalDateTime start;
        Instant created;
    }

    @MongoDocument("customers")
    static class Customer {
        String id;
        @MongoField("first_name")
        String firstName;
        String lastName;
        @MongoIgnore
        String internalNote;
    }

    @MongoDocument("products")
    record Product(String id, String name) {
    }
}
