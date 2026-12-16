package dev.meak.js.functions;

import dev.meak.js.Javascript;
import dev.meak.test.js.JSUtil;
import org.junit.jupiter.api.Test;

import javax.script.ScriptException;

import static dev.meak.js.JavascriptSource.FUNCTIONS;
import static org.assertj.core.api.Assertions.assertThat;

@SuppressWarnings("unchecked")
class UrlParametersTest {
    
    @Test
    void urlParameters() throws ScriptException {
        var result = JSUtil.execute(Javascript.getScript(FUNCTIONS) + "\nurlParameters('xyz.html?a=v1&b=v2&c=v3')");

        assertThat(result.getMember("a").asString()).isEqualTo("v1");
        assertThat(result.getMember("b").asString()).isEqualTo("v2");
        assertThat(result.getMember("c").asString()).isEqualTo("v3");
    }

}
