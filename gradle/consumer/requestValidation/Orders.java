package probe;

import dev.meak.http.Controller;
import dev.meak.http.Post;
import dev.meak.http.RequestBody;
import dev.meak.validation.Mandatory;

@Controller
public class Orders {
    public record Order(@Mandatory String name) {}

    @Post("/check")
    public String check(@RequestBody(validate = true) Order order) {
        return order.name();
    }
}
