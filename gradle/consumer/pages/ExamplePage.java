import dev.meak.Action;
import dev.meak.Page;
import dev.meak.validation.EMail;
import dev.meak.validation.Mandatory;

@Page("/example")
class ExamplePage {
    @Mandatory @EMail String address;
    @Action void submit() {}
}
