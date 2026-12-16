package dev.meak.processor;

import java.util.List;

record TemplateFormData(String name, String actionName, List<TemplateField> fields) {
}
