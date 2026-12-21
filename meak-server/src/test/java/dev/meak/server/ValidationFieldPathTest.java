package dev.meak.server;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ValidationFieldPathTest {
    record Address(String city) {}
    record Registration(Address home, List<Address> addresses) {}

    @Test
    void resolvesNestedAndIndexedFieldsAndRejectsTypos() throws Exception {
        var method = Registration.class.getDeclaredMethod("home");
        Map<String, Class<?>> one = Map.of("user", Registration.class);
        assertThat(ValidationFieldPath.resolve(method, one, "home/city")).isEqualTo("/user/home/city");
        assertThat(ValidationFieldPath.resolve(method, one, "addresses[2]/city")).isEqualTo("/user/addresses[2]/city");
        for (String invalid : List.of("home/citty", "/other/home", "/user/", "home[0]", "addresses[-1]")) {
            assertThatThrownBy(() -> ValidationFieldPath.resolve(method, one, invalid))
                    .isInstanceOf(IllegalArgumentException.class).hasMessageContaining(invalid).hasMessageContaining("Registration.home");
        }
        Map<String, Class<?>> two = Map.of("from", Address.class, "to", Address.class);
        assertThatThrownBy(() -> ValidationFieldPath.resolve(method, two, "city"))
                .hasMessageContaining("exactly one form").hasMessageContaining("from").hasMessageContaining("to");
        assertThat(ValidationFieldPath.resolve(method, two, "/to/city")).isEqualTo("/to/city");
    }
}
