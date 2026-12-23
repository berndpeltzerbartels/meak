package test.page.orders;

import dev.meak.context.Component;
import dev.meak.validation.Mandatory;
import java.util.ArrayList;
import java.util.List;

// In-memory demo store for the "Navigate to another page after an action" how-to.
@Component
class Orders {
    public record OrderForm(@Mandatory String customer) {}

    private final List<String> customers = new ArrayList<>();

    synchronized long create(OrderForm form) {
        customers.add(form.customer().strip());
        return customers.size();
    }

    synchronized int count() {
        return customers.size();
    }
}
