package test.page.orders;

import dev.meak.Action;
import dev.meak.FormData;
import dev.meak.Page;
import dev.meak.PageResponse;

@Page("/orders/new.html")
class OrderCreatePage {
    private final Orders orders;

    OrderCreatePage(Orders orders) {
        this.orders = orders;
    }

    @FormData("order")
    Orders.OrderForm order() {
        return new Orders.OrderForm("");
    }

    @Action("create")
    PageResponse create(@FormData("order") Orders.OrderForm form) {
        long id = orders.create(form);
        return PageResponse.of(OrderDetailsPage.class, "id", id);
    }
}
