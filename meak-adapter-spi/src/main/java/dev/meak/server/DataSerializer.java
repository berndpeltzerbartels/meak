package dev.meak.server;

import java.util.Map;

public interface DataSerializer {
    String serialize(Map<String, Object> data);
}
