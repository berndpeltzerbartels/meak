package dev.meak.context;

import java.io.IOException;
import java.io.InputStream;
import java.util.*;

public class ApplicationProperties {

    private static final Map<String, String> PROPERTIES;

    static {
        Map<String, String> props = new HashMap<>();

        // Load base application.properties
        loadPropertiesFromResource("application.properties", props);

        // Load profile-specific properties (they override base properties)
        Set<String> activeProfiles = ActiveProfiles.getProfiles();
        for (String profile : activeProfiles) {
            loadPropertiesFromResource("application-" + profile + ".properties", props);
        }

        PROPERTIES = Collections.unmodifiableMap(props);
    }

    public static String getProperty(String key) {
        return getProperty(key, null);
    }

    public static String getProperty(String key, String defaultValue) {
        String override = System.getProperty(key);
        if (override != null) return override;
        String env = System.getenv(environmentKey(key));
        if (env == null && key.equals("meak.server.port")) env = System.getenv("PORT");
        return env != null ? env : PROPERTIES.getOrDefault(key, defaultValue);
    }

    static String environmentKey(String key) {
        return key.toUpperCase(Locale.ROOT).replace('.', '_').replace('-', '_');
    }

    public static Map<String, String> getAllProperties() {
        // Only enumerate keys declared by the application, never the process environment.
        Map<String, String> values = new HashMap<>();
        PROPERTIES.keySet().forEach(key -> values.put(key, getProperty(key)));
        return Collections.unmodifiableMap(values);
    }

    private static void loadPropertiesFromResource(String resourceName, Map<String, String> targetMap) {
        try (InputStream input = ApplicationProperties.class.getClassLoader().getResourceAsStream(resourceName)) {
            if (input != null) {
                Properties props = new Properties();
                props.load(input);
                for (String key : props.stringPropertyNames()) {
                    targetMap.put(key, props.getProperty(key));
                }
            }
        } catch (IOException e) {
            throw new RuntimeException("Failed to load properties from " + resourceName, e);
        }
    }
}
