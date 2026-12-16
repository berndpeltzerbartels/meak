package dev.meak.context.defaultcomponent.beanmethod;

import dev.meak.context.Bean;
import dev.meak.context.Component;

@Component
public class CustomConfigProvider implements ConfigProvider {
    
    @Bean
    @Override
    public Config getConfig() {
        return new Config("custom");
    }
}
