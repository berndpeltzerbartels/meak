# Modals

[Documentation map](../../README.md)

Use a modal when the user should edit or confirm something without leaving the current page context. A modal is a normal
MEAK controller with its own template fragment, model data, form data, actions, validation, and parameters.

Give a dialog its own controller. Combining `@Modal` and `@Frontlet` on one class registers the same resource twice, even if you assign different IDs. See [Troubleshooting](troubleshooting.md#duplicate-key-name).

## Define A Modal

The [complete Java example](https://meak.dev/public/quickstart/customer-modal.zip) adds this editor to a customer list. It reuses the service and Customer record from the [customer project](https://meak.dev/ai/examples/customer.md). The service resolves the record by ID on load and again on save. In an application with user accounts, [check record access](security.md#protect-individual-records) for both operations.

`EditCustomerModal.java`

```java
package example.customer;

import dev.meak.Action;
import dev.meak.FormData;
import dev.meak.Modal;
import dev.meak.ModalParameter;
import dev.meak.ModalResponse;

@Modal
class EditCustomerModal {
    private final CustomerService service;

    EditCustomerModal(CustomerService service) {
        this.service = service;
    }

    @FormData("customer")
    Customer form(@ModalParameter("id") Long id) {
        return service.form(id);
    }

    @Action("save")
    ModalResponse save(@ModalParameter("id") Long id, @FormData("customer") Customer form) {
        service.save(id, form);
        return ModalResponse.close().reloadParent();
    }

    @Action("cancel")
    ModalResponse cancel() {
        return ModalResponse.close();
    }
}
```

Create `EditCustomerModal.html` beside the controller. Write this fragment by hand. In 0.5.1 `meakTemplates` generates templates for pages and frontlets.

```html
<div xmlns:m="https://meak.dev/xsd">
    <h2>Customer details</h2>
    <m:form binding="customer">
        <label for="name">Name</label>
        <input id="name" type="text" m:binding="name" maxlength="254"/>
        <m:message message-for="name"/>
        <label for="email">Email</label>
        <input id="email" type="email" m:binding="email" maxlength="254"/>
        <m:message message-for="email"/>
        <button id="modal-save" m:action="save">Save</button>
        <button id="modal-cancel" type="button" m:action="cancel">Cancel</button>
    </m:form>
</div>
```

## Open From HTML

If the ID is already in the current page URL, the modal can [read it directly](howtos.md#link-to-a-record-by-id) with `@PathVariable` or `@QueryParameter`, even when opened from a frontlet. Use `@ModalParameter` when the trigger supplies a value, such as a row ID on a list page.

In the repeated list row, `item` represents the current customer. The modal ID defaults to its class name. With `@ModelData("items")`, wrap the button in `<li m:repeat="item:items">...</li>` inside a list. See [iteration](tags-and-attributes.md#iteration).

```html
<button id="dialog-${item.id}" m:modal="EditCustomerModal">
    <m:parameter name="id" value="${item.id}"/>Edit in dialog
</button>
```

To accept a path, declare `@Modal("/customers/edit")`. The trigger `m:modal="/customers/edit?id=42"` supplies the same `@ModalParameter("id")`. For dynamic values prefer the ID and an explicit parameter.

## Read a note over a list

When the user only needs to read a value, expose it with `@ModelData` and close with `ModalResponse.close()`. Keep the selected row in the list. Binding just a note to a form with mandatory name and date fields can make Save fail validation.

This example uses an observation list. Inside the row for `item`, replace the inline note with this button.

```html
<button id="show-note-${item.id}" m:modal="ObservationNoteModal">
    <m:parameter name="id" value="${item.id}"/>Read note
</button>
```

`ObservationNoteModal.java` uses the generated list service for this small local example. For a large list, expose an authorized lookup by ID on the service instead of loading every row. Check access to the selected record in applications with user accounts.

```java
package com.sternwarte.nachtbuch.observation;

import dev.meak.Action;
import dev.meak.ModelData;
import dev.meak.Modal;
import dev.meak.ModalParameter;
import dev.meak.ModalResponse;

@Modal
class ObservationNoteModal {
    private final ObservationService service;

    ObservationNoteModal(ObservationService service) {
        this.service = service;
    }

    @ModelData("entry")
    Observation entry(@ModalParameter("id") Long id) {
        return service.all().stream().filter(item -> id.equals(item.id())).findFirst().orElseThrow();
    }

    @Action("close")
    ModalResponse close() {
        return ModalResponse.close();
    }
}
```

`ObservationNoteModal.html`

```html
<div xmlns:m="https://meak.dev/xsd">
    <h2>${entry.objectName}</h2>
    <p id="note-text" style="white-space: pre-wrap">${entry.note}</p>
    <button id="modal-close" type="button" m:action="close">Close</button>
</div>
```

### Test a rejected save and the note dialog

This Java example extends the Initializr's `ObservationsPageTest` for a required `objectName`, a required `observationDate` and an optional `note`. Keep the generated test and its `MemoryService`, which assigns ID 1. Add `ObservationNoteModal.class` to the existing `@MeakTest` class list and add this method to the class. It uses JUnit Jupiter's static assertions. For a database-backed service, use the actual saved ID.

```java
import dev.meak.context.IntegrationTestContext;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

@Test
void correctsAnInvalidFormAndReadsTheNote(IntegrationTestContext context) {
    var doc = context.openPage("/observations.html").getDocument();
    doc.getElementById("add").click();
    doc.getInputElementById("objectName").setValue("Saturn");
    doc.getElementById("save").click(); // Missing date
    assertNotNull(doc.getElementById("save"));
    assertEquals("Saturn", doc.getInputElementById("objectName").getValue());

    doc.getInputElementById("observationDate").setValue("2025-03-01");
    doc.getInputElementById("note").setValue("Rings visible");
    doc.getElementById("save").click();
    assertEquals("Saturn", doc.getElementById("objectName-1").getInnerText());

    doc.getElementById("show-note-1").click();
    assertEquals("Rings visible", doc.getElementById("note-text").getInnerText());
    assertNotNull(doc.getElementById("edit-1"));
    doc.getElementById("modal-close").click();
    assertNull(doc.getElementById("note-text"));
    assertEquals("Saturn", doc.getElementById("objectName-1").getInnerText());
}
```

Open Add once. A rejected Save leaves this form open. Correct the missing field there. A second invalid submission is useful when checking a different constraint or whether messages update. After Cancel or a successful Save returns to the list, open Add again for a new record.

Choose different values for the heading and note. Checking `note-text` against the saved note catches a dialog that accidentally displays the title twice. Checking that a row is still in the document covers the UI state. Use a browser to verify visibility and scroll position.

## Open Or Close From Java

Use `m:modal` when the destination is known. When the server decides, return `ModalResponse.open(EditCustomerModal.class).parameter("id", id)` from the action. With the optional path above you can also return `ModalResponse.open("/customers/edit?id=42")`.

Return `void` to refresh the current modal. Return `ModalResponse.close()` to dismiss it. After saving, `ModalResponse.close().reloadParent()` refreshes the opening page or the specific frontlet instance that opened it.

## Validation

Use `@Mandatory` from `dev.meak.validation` on a required input field, for example `@Mandatory String name`. Bind the input with `m:binding="name"` and place `<m:message message-for="name"/>` beside it. See [form validation](forms-and-validation.md#validation). If validation fails, the modal stays open, the action method is not called, and
the validation messages are rendered inside the modal.

## When To Use Events Instead

`ModalResponse.close().reloadParent()` is for the current browser and the immediate parent UI. Use [refresh events](events.md#publish-to-all-clients) when a
change should update other browsers, other users, or unrelated visible parts of the page.

## Tests

Run `./gradlew meakValidate test` in the extracted project. The [CustomerModalTest example](https://meak.dev/ai/modal.md) opens a customer, cancels an edit, rejects an invalid email, saves a valid correction and checks the updated list. Run `./gradlew meakRun`, open [the list](http://localhost:8080/customers.html) and add a customer to compare both editing styles. See also `ModalE2ETest` for browser coverage.
