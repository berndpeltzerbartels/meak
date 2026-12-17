package dev.meak.sql;

import dev.meak.context.Advice;
import dev.meak.context.AdviceInvocation;

/**
 * MEAK interface advice that executes {@link Transactional} methods inside an SQL transaction.
 */
public class SqlTransactionAdvice implements Advice {

    @Override
    public Object around(AdviceInvocation invocation) throws Throwable {
        TransactionManager transactionManager = invocation.appContext().getSingleton(TransactionManager.class);
        return transactionManager.invokeThrowing(invocation::proceed);
    }
}
