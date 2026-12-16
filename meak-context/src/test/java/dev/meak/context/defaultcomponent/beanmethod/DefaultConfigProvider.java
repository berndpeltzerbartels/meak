package dev.meak.context.defaultcomponent.beanmethod;

import dev.meak.context.Bean;
import dev.meak.context.Component;
import dev.meak.context.DefaultComponent;

@Component
@DefaultComponent
public class DefaultConfigProvider implements ConfigProvider {
    
    @Bean
    @Override
    public Config getConfig() {
        return new Config("default");
    }
}
