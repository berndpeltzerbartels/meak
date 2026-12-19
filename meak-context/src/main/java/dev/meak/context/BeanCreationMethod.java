package dev.meak.context;

import lombok.extern.slf4j.Slf4j;
import dev.meak.utils.lang.MethodUtils;

import java.lang.reflect.Method;
import java.util.Optional;

@Slf4j
class BeanCreationMethod extends SingletonMethod {
    private BeanOverrides overrides;
    private boolean fallback;

    void checkRuntimeOverrides(BeanOverrides overrides, boolean fallback) {
        this.overrides = overrides;
        this.fallback = fallback;
    }

    @Override
    protected Object invoke(Object[] args) {
        var result = super.invoke(args);
        // A factory declared as an interface can return a more specific overridden type.
        // An empty result also releases pending collection consumers.
        if (overrides != null) {
            var value = result instanceof Optional<?> optional ? optional.orElse(null) : result;
            if (value != null && overrides.replaces(value.getClass(), getMethod(), fallback)) {
                return Optional.empty();
            }
        }
        return result;
    }

    BeanCreationMethod(Method method, SingletonWrapper parent, ParameterFactory parameterFactory) {
        super(method, parent, parameterFactory);
    }

    @Override
    public void invoke() {
        if (log.isDebugEnabled()) {
            log.debug("invoking bean method {} of {}", getMethod().getName(), getParent().getBeanClass().getName());
        }
        super.invoke();
    }

    @Override
    public boolean isInvocable() {
        if (getParent().getBean() == null) return false;
        if (!getParent().getSingletonFields().isEmpty()) return false;
        if (!getParent().getInitMethods().isEmpty()) return false;
        return super.isInvocable();
    }

    @Override
    public Class<?> getSingletonClass() {
        var returnType = getMethod().getReturnType();
        if (returnType.equals(Optional.class)) {
            return MethodUtils.getGenericTypeParameterOfReturnType(getMethod());
        }
        return returnType;
    }

    @Override
    public String toString() {
        return "BeanCreationMethod{" + getMethod().getDeclaringClass().getSimpleName() + "." + getMethod().getName() + "}";
    }
}
