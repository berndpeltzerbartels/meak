package dev.meak.context;

import dev.meak.auth.LocalCredentialService;
import dev.meak.auth.UserAccountImpl;
import dev.meak.auth.UserAccountService;
import dev.meak.context.springlike.SpringLikeBean;
import dev.meak.context.springlike.SpringLikeConfiguration;
import dev.meak.context.springlike.SpringLikeProductCatalog;
import dev.meak.context.springlike.SpringLikeProductConfig;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class IntegrationTestContextBuilderTest {

    @Test
    void ignoredPackageSkipsDiscoveredConfigurationButKeepsExplicitFixture() {
        var replacement = new SpringLikeProductCatalog("fixture");
        var context = IntegrationTestContext.builder()
                .withBasePackageClass(IntegrationTestContextBuilderTest.class)
                .withComponentAnnotation(SpringLikeConfiguration.class)
                .withBeanMethodAnnotation(SpringLikeBean.class)
                .withoutPackage(SpringLikeProductConfig.class.getPackageName())
                .withSingleton(replacement)
                .build();
        assertThat(context.getSingleton(SpringLikeProductCatalog.class)).isSameAs(replacement);
    }

    @Test
    void principalOnlyDoesNotSeedAccountsOrCredentials() {
        var user = new UserAccountImpl();
        user.setUserId("alice");
        var context = IntegrationTestContext.builder().withLoggedInUser(user, "unused")
                .withLoggedInUser(user).build();
        assertThat(context.getSingleton(UserAccountService.class).getUserAccount("alice")).isEmpty();
        assertThat(context.getSingleton(LocalCredentialService.class).validateCredentials("alice", "unused")).isFalse();
    }

    @Test
    void explicitPasswordSeedsTestAccountAndTestCredentials() {
        var user = new UserAccountImpl();
        user.setUserId("alice");
        var context = IntegrationTestContext.builder().withLoggedInUser(user, "fixture").build();
        assertThat(context.getSingleton(UserAccountService.class).getUserAccount("alice")).isPresent();
        assertThat(context.getSingleton(LocalCredentialService.class).validateCredentials("alice", "fixture")).isTrue();
    }

    @Test
    void acceptsCustomComponentAndBeanMethodAnnotations() {
        var context = IntegrationTestContext.builder()
                .withBasePackageClass(SpringLikeProductConfig.class)
                .withComponentAnnotation(SpringLikeConfiguration.class)
                .withBeanMethodAnnotation(SpringLikeBean.class)
                .build();

        assertThat(context.getSingleton(SpringLikeProductCatalog.class).name()).isEqualTo("test catalog");
    }

    @Test
    void acceptsNestedCustomConfigurationClasses() {
        var context = IntegrationTestContext.builder()
                .withBasePackageClass(IntegrationTestContextBuilderTest.class)
                .withComponentAnnotation(SpringLikeConfiguration.class)
                .withBeanMethodAnnotation(SpringLikeBean.class)
                .build();

        assertThat(context.getSingleton(NestedCatalog.class).name()).isEqualTo("nested catalog");
    }

    @SpringLikeConfiguration
    static class NestedProductConfig {

        @SpringLikeBean
        NestedCatalog nestedCatalog() {
            return new NestedCatalog("nested catalog");
        }
    }

    record NestedCatalog(String name) {
    }
}
