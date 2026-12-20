package dev.meak.spring;

import dev.meak.spring.proxytest.TestDependency;
import dev.meak.spring.proxytest.TestRepository;
import example.SqlProbe;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurationPackages;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import static org.assertj.core.api.Assertions.assertThat;

class SpringProxyInterfaceRegistrarTest {

    record Consumer(SqlProbe repository) {}

    @Test
    void springCanInjectAnSqlRepositoryBeforeTheMeakContextIsReady() {
        try (var context = new AnnotationConfigApplicationContext()) {
            AutoConfigurationPackages.register(context.getDefaultListableBeanFactory(), "example");
            context.registerBean(JdbcDataSource.class, () -> {
                var source = new JdbcDataSource();
                source.setURL("jdbc:h2:mem:springproxy");
                return source;
            });
            context.register(SpringContextAdapter.class, Consumer.class);
            context.refresh();
            var repository = context.getBean(Consumer.class).repository();
            assertThat(repository.answer()).isEqualTo(42);
            var meak = context.getBean(SpringContextAdapter.class).getContext();
            assertThat(meak.getSingletons(SqlProbe.class)).hasSize(1);
            Object target = org.springframework.test.util.AopTestUtils.getTargetObject(repository);
            assertThat(target).isSameAs(meak.getSingleton(SqlProbe.class));
        }
    }

    @Test
    void registersInterfacesAnnotatedWithProxyAnnotationsAsSpringBeans() {
        try (var context = new AnnotationConfigApplicationContext()) {
            AutoConfigurationPackages.register(context.getDefaultListableBeanFactory(), "dev.meak.spring.proxytest");
            context.register(SpringProxyInterfaceRegistrar.class, TestConfiguration.class);

            context.refresh();

            assertThat(context.getBean(TestRepository.class).value()).isEqualTo("spring dependency");
        }
    }

    @Configuration(proxyBeanMethods = false)
    static class TestConfiguration {

        @Bean
        TestDependency testDependency() {
            return new TestDependency("spring dependency");
        }
    }
}
