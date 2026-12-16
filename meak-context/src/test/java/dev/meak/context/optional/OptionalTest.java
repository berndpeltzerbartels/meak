package dev.meak.context.optional;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import dev.meak.context.AppContext;
import dev.meak.context.Bean;
import dev.meak.context.Component;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

public class OptionalTest {


    @Nested
    class EmptyTest {

        private AppContext context;

        @BeforeEach
        void setup() {
            context = AppContext.builder()
                    .withBasePackageClass(OptionalTest.class)
                    .build();
        }

        @Test
        void test() {
            var bean1 = context.getSingleton(Bean1.class);
            var bean2 = context.getOptionalSingleton(Bean2.class);
            var bean3 = context.getOptionalSingleton(Bean3.class);

            assertThat(bean1).isNotNull();
            assertThat(bean2).isEmpty();
            assertThat(bean3).isPresent();
            assertThat(bean3.get().getBean2List()).isEmpty();
        }

        @Component
        static class Bean1 {

            @Bean
            Optional<Bean2> bean2() {
                return Optional.empty();
            }
        }

        static class Bean2 {

        }

        @Component
        @RequiredArgsConstructor
        static class Bean3 {
            @Getter
            private final List<Bean2> bean2List;
        }
    }


}
