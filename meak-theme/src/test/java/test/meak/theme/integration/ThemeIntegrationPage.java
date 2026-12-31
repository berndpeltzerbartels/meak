package test.meak.theme.integration;

import dev.meak.Action;
import dev.meak.FormData;
import dev.meak.ModelData;
import dev.meak.Page;

import java.util.List;

@Page("/theme-integration.html")
class ThemeIntegrationPage {

    private CustomerForm savedCustomer;

    @FormData("customer")
    CustomerForm customer() {
        var customer = new CustomerForm();
        customer.name = "Ada";
        customer.status = Status.ACTIVE;
        customer.stage = "LEAD";
        return customer;
    }

    @ModelData("stages")
    List<StageOption> stages() {
        return List.of(
                new StageOption("LEAD", "Lead"),
                new StageOption("CUSTOMER", "Customer")
        );
    }

    @Action
    void save(@FormData("customer") CustomerForm customer) {
        savedCustomer = customer;
    }

    CustomerForm savedCustomer() {
        return savedCustomer;
    }

    static class CustomerForm {
        Status status;
        String name;
        String stage;
    }

    enum Status {
        PENDING("Pending"), ACTIVE("Active");

        final String displayName;

        Status(String displayName) {
            this.displayName = displayName;
        }
    }

    @ModelData("statuses")
    List<Status> statuses() {
        return List.of(Status.values());
    }

    record StageOption(String code, String label) {
    }
}
