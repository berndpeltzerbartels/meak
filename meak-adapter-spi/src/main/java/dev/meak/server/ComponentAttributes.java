package dev.meak.server;

import lombok.Data;

import java.util.Collection;
import java.util.HashSet;

@Data
class ComponentAttributes {
    private final Collection<String> sessionStorageKeys = new HashSet<>();
    private final Collection<String> localStorageKeys = new HashSet<>();
    private final Collection<String> clientStateKeys = new HashSet<>();
    private final Collection<String> globalVariableKeys = new HashSet<>();
    private final Collection<String> updateEventKeys = new HashSet<>();
}
