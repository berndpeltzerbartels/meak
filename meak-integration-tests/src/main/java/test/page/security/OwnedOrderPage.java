package test.page.security;

import dev.meak.Action;
import dev.meak.FormData;
import dev.meak.OwnedBy;
import dev.meak.OwnershipGuard;
import dev.meak.Page;
import dev.meak.UserContext;

import java.util.HashMap;
import java.util.Map;

@Page("/owned-order.html")
class OwnedOrderPage {
    record Order(long id) {}

    @OwnedBy(InvoiceGuard.class)
    record Invoice(long id, @OwnedBy(OrderGuard.class) Order order) {}

    static class Shipment {
        @OwnedBy(OrderGuard.class)
        Order order;
    }

    static class OrderGuard implements OwnershipGuard<Order> {
        final Map<Long, String> owners = new HashMap<>(Map.of(42L, "alice", 43L, "bob"));

        public boolean mayAccess(Order order, UserContext user) {
            return user.getUserId().equals(owners.get(order.id()));
        }
    }

    static class InvoiceGuard implements OwnershipGuard<Invoice> {
        public boolean mayAccess(Invoice invoice, UserContext user) {
            return invoice.id() == 7 && "alice".equals(user.getUserId());
        }
    }

    int saves;

    @FormData("order")
    Order currentOrder() {
        return new Order(42);
    }

    @Action("save")
    void save(@FormData("order") @OwnedBy(OrderGuard.class) Order order) {
        saves++;
    }

    @Action("invoice")
    void invoice(@FormData("invoice") Invoice invoice) {
        saves++;
    }

    @Action("ship")
    void ship(@FormData("shipment") Shipment shipment) {
        saves++;
    }
}
