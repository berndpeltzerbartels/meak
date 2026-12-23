package dev.meak.context;

import lombok.RequiredArgsConstructor;
import org.graalvm.polyglot.Context;
import org.graalvm.polyglot.Value;

@RequiredArgsConstructor
public class JavascriptFunctionContext implements JavascriptFunction {

    private final Value value;
    private final Context context;
    
    @Override
    public void setBinding(String name, Object value) {
        context.getBindings("js").putMember(name, value);
    }

    @Override
    public Object execute(Object... args) {
        return PolyglotPromises.execute(context, () -> value.execute(args));
    }

}
