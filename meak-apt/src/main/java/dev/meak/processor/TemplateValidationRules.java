package dev.meak.processor;

import dev.meak.html.document.Element;

import java.util.Set;

class TemplateValidationRules {

    private static final Set<String> LINK_TAGS = Set.of("a", "button");
    private static final Set<String> FORM_FIELD_TAGS = Set.of("input", "textarea", "select", "form", "label");
    private static final Set<String> STORE_NAMES = Set.of("localStorage", "sessionStorage", "clientState");
    static final Set<String> FRAMEWORK_ATTRIBUTES = Set.of(
            "m:action", "m:binding", "m:default-frontlet", "m:drag", "m:drop",
            "m:error-binding", "m:error-class", "m:error-style", "m:foreach",
            "m:frontlet", "m:frontlet-container", "m:if", "m:include", "m:message-for",
            "m:logout", "m:modal", "m:onchange-action", "m:page", "m:repeat", "m:scroll-to-top", "m:selection-class",
            "m:selection-group", "m:src", "m:storage-binding", "m:target-container"
    );
    static final Set<String> FRAMEWORK_ELEMENTS = Set.of(
            "m:a",
            "m:action",
            "m:button",
            "m:checkbox",
            "m:foreach",
            "m:form",
            "m:frontlet",
            "m:frontlet-container",
            "m:global-messages",
            "m:if",
            "m:include",
            "m:input",
            "m:message",
            "m:parameter",
            "m:radio",
            "m:raw",
            "m:select",
            "m:storage-binding",
            "m:submit",
            "m:template",
            "m:textarea"
    );

    void validateElement(TemplateElement element, ValidationErrorCollector errors) {
        validateKnownFrameworkElement(element, errors);
        for (String name : element.raw().getAttributes().keySet()) {
            if (name.startsWith("m:") && !FRAMEWORK_ATTRIBUTES.contains(name)) {
                errors.add(element.line(), "Unknown MEAK attribute " + name + " on <" + element.raw().getLocalName() + ">.");
            }
        }
        validateRequiredAttributes(element, errors);
        validateRequiredAlternativeAttributes(element, errors);
        validateRequiredAttributeValues(element, errors);
        validateAttributeDependencies(element, errors);
        validateAttributePlacement(element, errors);
        validateKnownValueSets(element, errors);
    }

    private void validateKnownFrameworkElement(TemplateElement element, ValidationErrorCollector errors) {
        String localName = element.raw().getLocalName();
        if (localName.startsWith("m:") && !FRAMEWORK_ELEMENTS.contains(localName)) {
            errors.add(element.line(), "Unknown MEAK element <" + localName + ">.");
        }
    }

    private void validateRequiredAttributes(TemplateElement element, ValidationErrorCollector errors) {
        for (RequiredTagAttribute rule : RequiredTagAttribute.values()) {
            if (rule.matches(element.raw())) {
                errors.add(element.line(), rule.message());
            }
        }
    }

    private void validateAttributeDependencies(TemplateElement element, ValidationErrorCollector errors) {
        for (RequiredPeerAttribute rule : RequiredPeerAttribute.values()) {
            if (rule.matches(element.raw())) {
                errors.add(element.line(), rule.message());
            }
        }
        if (hasSelectionClassWithoutGroup(element.raw())) {
            errors.add(element.line(), "m:selection-class requires a surrounding element with m:selection-group or selection-group.");
        }
    }

    private void validateRequiredAlternativeAttributes(TemplateElement element, ValidationErrorCollector errors) {
        for (RequiredAlternativeTagAttribute rule : RequiredAlternativeTagAttribute.values()) {
            if (rule.matches(element.raw())) {
                errors.add(element.line(), rule.message());
            }
        }
    }

    private void validateAttributePlacement(TemplateElement element, ValidationErrorCollector errors) {
        for (AttributePlacement rule : AttributePlacement.values()) {
            if (rule.violatedBy(element.raw())) {
                errors.add(element.line(), rule.message());
            }
        }
    }

    private void validateRequiredAttributeValues(TemplateElement element, ValidationErrorCollector errors) {
        for (RequiredAttributeValue rule : RequiredAttributeValue.values()) {
            if (rule.violatedBy(element.raw())) {
                errors.add(element.line(), rule.message());
            }
        }
    }

    private void validateKnownValueSets(TemplateElement element, ValidationErrorCollector errors) {
        String storageBinding = element.raw().getAttributes().get("m:storage-binding");
        if (storageBinding != null && !STORE_NAMES.contains(storageBinding)) {
            errors.add(element.line(), "m:storage-binding must be one of localStorage, sessionStorage, or clientState.");
        }
        String storageTagStore = element.raw().getAttributes().get("store");
        if ("m:storage-binding".equals(element.raw().getLocalName()) && storageTagStore != null && !STORE_NAMES.contains(storageTagStore)) {
            errors.add(element.line(), "<m:storage-binding> store must be one of localStorage, sessionStorage, or clientState.");
        }
    }

    private boolean hasSelectionClassWithoutGroup(Element element) {
        if (!hasAttribute(element, "m:selection-class") && !hasAttribute(element, "selection-class")) {
            return false;
        }
        Element parent = element.getParentNode();
        while (parent != null) {
            if (hasAttribute(parent, "m:selection-group") || hasAttribute(parent, "selection-group")) {
                return false;
            }
            parent = parent.getParentNode();
        }
        return true;
    }

    private static boolean hasAttribute(Element element, String attributeName) {
        return element.getAttributes().containsKey(attributeName);
    }

    private enum RequiredPeerAttribute {
        ERROR_CLASS_BINDING("m:error-class", Set.of("m:binding", "m:error-binding"), "m:error-class requires m:binding or m:error-binding on the same element."),
        ERROR_STYLE_BINDING("m:error-style", Set.of("m:binding", "m:error-binding"), "m:error-style requires m:binding or m:error-binding on the same element."),
        DEFAULT_FRONTLET_CONTAINER("m:default-frontlet", Set.of("m:frontlet-container"), "m:default-frontlet requires m:frontlet-container on the same element."),
        SCROLL_TO_TOP_CONTAINER("m:scroll-to-top", Set.of("m:frontlet-container"), "m:scroll-to-top requires m:frontlet-container on the same element.");

        private final String attributeName;
        private final Set<String> requiredAlternatives;
        private final String message;

        RequiredPeerAttribute(String attributeName, Set<String> requiredAlternatives, String message) {
            this.attributeName = attributeName;
            this.requiredAlternatives = requiredAlternatives;
            this.message = message;
        }

        boolean matches(Element element) {
            return hasAttribute(element, attributeName) && requiredAlternatives.stream().noneMatch(attribute -> hasAttribute(element, attribute));
        }

        String message() {
            return message;
        }
    }

    private enum RequiredAttributeValue {
        IF_ATTRIBUTE("m:if", "m:if requires a condition expression."),
        FOREACH_ATTRIBUTE("m:foreach", "m:foreach must use var:array syntax. Example: m:foreach=\"item:items\"."),
        REPEAT_ATTRIBUTE("m:repeat", "m:repeat must use var:array syntax. Example: m:repeat=\"item:items\"."),
        DRAG_ATTRIBUTE("m:drag", "m:drag must use name:expression syntax."),
        DROP_ATTRIBUTE("m:drop", "m:drop must use actionName(arg1, arg2) syntax."),
        SELECTION_CLASS_ATTRIBUTE("m:selection-class", "m:selection-class requires a CSS class expression."),
        SELECTION_CLASS_ALIAS("selection-class", "selection-class requires a CSS class expression."),
        INCLUDE_ATTRIBUTE("m:include", "m:include requires an include name."),
        FRONTLET_CONTAINER_ATTRIBUTE("m:frontlet-container", "m:frontlet-container requires a container id."),
        MESSAGE_FOR_ATTRIBUTE("m:message-for", "m:message-for requires a binding name."),
        STORAGE_BINDING_ATTRIBUTE("m:storage-binding", "m:storage-binding requires a store name."),
        PAGE_ATTRIBUTE("m:page", "m:page requires a page URL or page id."),
        FRONTLET_ATTRIBUTE("m:frontlet", "m:frontlet requires a frontlet URL or frontlet id."),
        MODAL_ATTRIBUTE("m:modal", "m:modal requires a modal URL or modal id."),
        ACTION_ATTRIBUTE("m:action", "m:action requires an action name."),
        TARGET_CONTAINER_ATTRIBUTE("m:target-container", "m:target-container requires a container id."),
        DEFAULT_FRONTLET_ATTRIBUTE("m:default-frontlet", "m:default-frontlet requires a frontlet id."),
        PAGE_ELEMENT("page", "page requires a page URL or page id."),
        FRONTLET_ELEMENT("frontlet", "frontlet requires a frontlet URL or frontlet id."),
        ACTION_ELEMENT("action", "action requires an action name."),
        BINDING_ELEMENT("binding", "binding requires a binding expression."),
        DEFAULT_FRONTLET_ELEMENT("default-frontlet", "default-frontlet requires a frontlet id.");

        private final String attributeName;
        private final String message;

        RequiredAttributeValue(String attributeName, String message) {
            this.attributeName = attributeName;
            this.message = message;
        }

        boolean violatedBy(Element element) {
            String value = element.getAttributes().get(attributeName);
            if (value == null) {
                return false;
            }
            if (value.isBlank()) {
                return true;
            }
            if ("m:foreach".equals(attributeName) || "m:repeat".equals(attributeName) || "m:drag".equals(attributeName)) {
                return !hasNameAndExpression(value);
            }
            if ("m:drop".equals(attributeName)) {
                return !hasActionCall(value);
            }
            return false;
        }

        String message() {
            return message;
        }

        private boolean hasNameAndExpression(String value) {
            int separator = value.indexOf(':');
            return separator > 0 && separator < value.length() - 1;
        }

        private boolean hasActionCall(String value) {
            int open = value.indexOf('(');
            int close = value.lastIndexOf(')');
            return open > 0 && close > open;
        }
    }

    private enum RequiredTagAttribute {
        IF_CONDITION("m:if", Set.of("condition"), "m:if requires condition."),
        FOREACH_VAR("m:foreach", Set.of("var"), "m:foreach requires var."),
        FOREACH_ARRAY("m:foreach", Set.of("array"), "m:foreach requires array."),
        MESSAGE_FOR("m:message", Set.of("message-for"), "m:message requires message-for."),
        INCLUDE_NAME("m:include", Set.of("name"), "m:include requires name."),
        FRONTLET_CONTAINER_ID("m:frontlet-container", Set.of("container-id"), "m:frontlet-container requires container-id."),
        PARAMETER_NAME("m:parameter", Set.of("name"), "m:parameter requires name."),
        STORAGE_BINDING_STORE("m:storage-binding", Set.of("store"), "m:storage-binding requires store."),
        FRAMEWORK_FORM_BINDING("m:form", Set.of("binding"), "m:form requires binding. Use <m:form binding=\"customer\"> for @FormData(\"customer\")."),
        FRAMEWORK_INPUT_BINDING("m:input", Set.of("binding"), "m:input requires binding."),
        FRAMEWORK_TEXTAREA_BINDING("m:textarea", Set.of("binding"), "m:textarea requires binding."),
        FRAMEWORK_SELECT_BINDING("m:select", Set.of("binding"), "m:select requires binding."),
        FRAMEWORK_CHECKBOX_BINDING("m:checkbox", Set.of("binding"), "m:checkbox requires binding."),
        FRAMEWORK_RADIO_BINDING("m:radio", Set.of("binding"), "m:radio requires binding."),
        FRAMEWORK_SUBMIT_ACTION("m:submit", Set.of("action"), "m:submit requires action."),
        SHORT_FRONTLET_NAME("m:frontlet", Set.of("name"), "m:frontlet requires name.");

        private final String tagName;
        private final Set<String> requiredAttributes;
        private final String message;

        RequiredTagAttribute(String tagName, Set<String> requiredAttributes, String message) {
            this.tagName = tagName;
            this.requiredAttributes = requiredAttributes;
            this.message = message;
        }

        boolean matches(Element element) {
            return tagName.equals(element.getLocalName()) && requiredAttributes.stream().noneMatch(attribute -> hasAttribute(element, attribute));
        }

        String message() {
            return message;
        }
    }

    private enum RequiredAlternativeTagAttribute {
        FRAMEWORK_LINK("m:a", Set.of("page", "frontlet", "modal"), "m:a requires page, frontlet, or modal."),
        FRAMEWORK_BUTTON("m:button", Set.of("page", "frontlet", "modal", "action"), "m:button requires page, frontlet, modal, or action."),
        FRAMEWORK_ACTION("m:action", Set.of("action"), "m:action requires action.");

        private final String tagName;
        private final Set<String> alternatives;
        private final String message;

        RequiredAlternativeTagAttribute(String tagName, Set<String> alternatives, String message) {
            this.tagName = tagName;
            this.alternatives = alternatives;
            this.message = message;
        }

        boolean matches(Element element) {
            return tagName.equals(element.getLocalName()) && alternatives.stream().noneMatch(attribute -> hasAttribute(element, attribute));
        }

        String message() {
            return message;
        }
    }

    private enum AttributePlacement {
        LOGOUT("m:logout is only supported on <button>.", Set.of("m:logout"), Set.of("button")),
        LINK_TARGETS("m:page, m:frontlet, and m:modal are only supported on <a> and <button>.", Set.of("m:page", "m:frontlet", "m:modal"), LINK_TAGS),
        ACTION_TARGET("m:action is only supported on <a>, <button>, and <submit>.", Set.of("m:action"), Set.of("a", "button", "submit")),
        ONCHANGE_ACTION("m:onchange-action is only supported on <form>.", Set.of("m:onchange-action"), Set.of("form", "m:form")),
        FORM_BINDING("m:binding on form fields is only supported on <form>, <input>, <textarea>, <select>, and <label>.", Set.of("m:binding"), FORM_FIELD_TAGS);

        private final String message;
        private final Set<String> attributes;
        private final Set<String> allowedTags;

        AttributePlacement(String message, Set<String> attributes, Set<String> allowedTags) {
            this.message = message;
            this.attributes = attributes;
            this.allowedTags = allowedTags;
        }

        boolean violatedBy(Element element) {
            return attributes.stream().anyMatch(attribute -> hasAttribute(element, attribute))
                    && !allowedTags.contains(element.getLocalName());
        }

        String message() {
            return message;
        }
    }
}
