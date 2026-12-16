package test.http;

import dev.meak.http.Controller;
import dev.meak.http.Get;
import dev.meak.http.ResponseEntity;

@Controller
public class HeaderTestController {

    @Get("/test-header")
    ResponseEntity<String> header() {
        return ResponseEntity.ok("ok")
                .addHeader("X-Test-Header", "header-value");
    }

    @Get("/test-redirect")
    ResponseEntity<?> redirect() {
        return ResponseEntity.redirect("/target-page.html");
    }
}
