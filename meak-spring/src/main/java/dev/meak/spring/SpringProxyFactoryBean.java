package dev.meak.spring;

import dev.meak.context.Component;
import dev.meak.context.ProxyFactory;
import org.springframework.aop.target.AbstractLazyCreationTargetSource;
import dev.meak.utils.lang.ClassUtils;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.BeanFactory;
import org.springframework.beans.factory.BeanFactoryAware;
import org.springframework.beans.factory.FactoryBean;
import org.springframework.beans.factory.config.AutowireCapableBeanFactory;

class SpringProxyFactoryBean<I> implements FactoryBean<I>, BeanFactoryAware {

    private final String proxyInterfaceName;
    private final String proxyFactoryClassName;
    private BeanFactory beanFactory;
    private Class<I> proxyInterface;
    private Class<? extends ProxyFactory<I>> proxyFactoryClass;
    private I proxy;

    SpringProxyFactoryBean(String proxyInterfaceName, String proxyFactoryClassName) {
        this.proxyInterfaceName = proxyInterfaceName;
        this.proxyFactoryClassName = proxyFactoryClassName;
    }

    @Override
    public I getObject() {
        if (proxy == null) {
            proxy = createProxy();
        }
        return proxy;
    }

    @Override
    public Class<?> getObjectType() {
        return proxyInterface();
    }

    @Override
    public boolean isSingleton() {
        return true;
    }

    @Override
    public void setBeanFactory(BeanFactory beanFactory) throws BeansException {
        this.beanFactory = beanFactory;
    }

    static boolean isMeakFactory(Class<?> factory) {
        return factory.isAnnotationPresent(Component.class);
    }

    private I createProxy() {
        // Spring constructs consumers before the MEAK context is built on ContextRefreshedEvent.
        // Defer only MEAK component factories. Custom Spring factories still use Spring injection.
        if (isMeakFactory(proxyFactoryClass())) {
            return org.springframework.aop.framework.ProxyFactory.getProxy(proxyInterface(),
                    new AbstractLazyCreationTargetSource() {
                        @Override
                        protected Object createObject() {
                            var context = beanFactory.getBean(SpringContextAdapter.class).getContext();
                            if (context == null) {
                                throw new IllegalStateException("Cannot use " + proxyInterfaceName
                                        + " before MEAK context initialization. Call it after application startup.");
                            }
                            return context.getSingleton(proxyInterface());
                        }
                    });
        }
        return createFactory().createProxy(proxyInterface());
    }

    @SuppressWarnings("unchecked")
    private ProxyFactory<I> createFactory() {
        if (beanFactory instanceof AutowireCapableBeanFactory autowireCapableBeanFactory) {
            return (ProxyFactory<I>) autowireCapableBeanFactory.createBean(proxyFactoryClass());
        }
        return instantiateFactoryDirectly();
    }

    private ProxyFactory<I> instantiateFactoryDirectly() {
        try {
            return proxyFactoryClass().getDeclaredConstructor().newInstance();
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Could not instantiate proxy factory " + proxyFactoryClassName, e);
        }
    }

    @SuppressWarnings("unchecked")
    private Class<I> proxyInterface() {
        if (proxyInterface == null) {
            proxyInterface = (Class<I>) ClassUtils.classForName(proxyInterfaceName);
        }
        return proxyInterface;
    }

    @SuppressWarnings("unchecked")
    private Class<? extends ProxyFactory<I>> proxyFactoryClass() {
        if (proxyFactoryClass == null) {
            proxyFactoryClass = (Class<? extends ProxyFactory<I>>) ClassUtils.classForName(proxyFactoryClassName);
        }
        return proxyFactoryClass;
    }
}
