package dev.meak.processor;

import java.util.Map;

record TemplateDataModel(String name, Map<String, TemplateDataModel> fields, TemplateDataModel elementModel, boolean serverOnly) {

    TemplateDataModel(String name, Map<String, TemplateDataModel> fields, TemplateDataModel elementModel) {
        this(name, fields, elementModel, false);
    }

    static TemplateDataModel serverOnly(String name) {
        return new TemplateDataModel(name, Map.of(), null, true);
    }

    boolean hasField(String fieldName) {
        return fields.containsKey(fieldName);
    }

    TemplateDataModel field(String fieldName) {
        return fields.get(fieldName);
    }
}
