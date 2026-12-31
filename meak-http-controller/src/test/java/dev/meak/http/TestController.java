package dev.meak.http;

import dev.meak.Roles;
import dev.meak.UserContext;

// Ein Controller für Testzwecke
@Controller("/api")
class TestController {

    @Roles("ADMIN")
    @Post("/protected")
    public String protectedPost(@RequestBody String body, UserContext user) {
        return user.getUserId();
    }

    @Get("/identity")
    public boolean anonymous(UserContext user) {
        return user == UserContext.getInstance() && !user.isAuthenticated() && user.getRoles().isEmpty();
    }

    @Get("/users")
    public String getAllUsers() {
        return "all-users";
    }

    @Get("/users/{id}")
    public String getUserById(@PathVariable("id") String id) {
        return "user-" + id;
    }

    @Post("/users")
    public String createUser(@RequestBody(BodyType.TEXT) String user) {
        return "created-" + user;
    }

    @Get("/info")
    public String getInfo(@RequestHeader("X-Test-Header") String headerValue, @CookieValue("test_cookie") String cookieValue) {
        return "header:" + headerValue + ";cookie:" + cookieValue;
    }

    @Head("/users")
    public String headUsers() {
        return "head-users";
    }

    @Options("/users")
    public String optionsUsers() {
        return "options-users";
    }

    @Trace("/trace")
    public String trace() {
        return "trace";
    }
}
