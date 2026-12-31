package test.api.shop;

import dev.meak.Action;
import dev.meak.ActionParameter;
import dev.meak.ModelData;
import dev.meak.Page;
import dev.meak.WelcomePage;
import test.api.rates.PriceList;

@WelcomePage
@Page("/checkout.html")
public record CheckoutPage(PriceList prices, Calculator calculator, Orders orders, Currency currency) {
    public interface Orders {
        void save(Order order);
    }

    public record Order(int seats, int total) {}

    public static class Calculator {
        public int total(int seats, int price) {
            return seats * price;
        }
    }

    public static class Currency {
        public String format(int total) {
            return "€" + total;
        }
    }

    @Action("buy")
    @ModelData("receipt")
    String buy(@ActionParameter("seats") int seats) {
        int total = calculator.total(seats, prices.price());
        orders.save(new Order(seats, total));
        return currency.format(total);
    }
}
