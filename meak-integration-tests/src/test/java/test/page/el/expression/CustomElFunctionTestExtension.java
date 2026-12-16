package test.page.el.expression;

import dev.meak.context.IntegrationTestEnvironment;
import dev.meak.context.TestScriptExtension;

import java.util.Map;

public class CustomElFunctionTestExtension implements TestScriptExtension {

    @Override
    public String getAdditionalScript() {
        return """
                MEAK.addElFunction('surround', function(left, value, right) {
                    return left + value + right;
                });
                """;
    }

    @Override
    public Map<String, Object> getAdditionalBindings(IntegrationTestEnvironment environment) {
        return Map.of();
    }
}
