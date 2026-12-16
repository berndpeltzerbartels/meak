package dev.meak.context.all;

import dev.meak.context.Advice;
import dev.meak.context.AdviceInvocation;

public class OverallTimingAdvice implements Advice {
    static int invocations;

    @Override
    public Object around(AdviceInvocation invocation) throws Throwable {
        invocations++;
        return "advised:" + invocation.proceed();
    }
}
