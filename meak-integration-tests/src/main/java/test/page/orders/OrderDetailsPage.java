package test.page.orders;

import dev.meak.ModelData;
import dev.meak.Page;
import dev.meak.PathVariable;

@Page("/orders/{id}/details.html")
class OrderDetailsPage {
    @ModelData("orderId")
    long orderId(@PathVariable("id") long id) {
        return id;
    }
}
