# Action Buttons Documentation

## Übersicht
Action Buttons erweitern das Action-System von MEAK um Button-Elemente, die sich kontextabhängig verhalten.

## Verwendung

### Standalone Buttons
Buttons außerhalb von Formularen verhalten sich wie Action Links:

```html
<div>
    <button m:action="deleteItem">Löschen</button>
    <button m:action="showDetails">Details anzeigen</button>
</div>
```

### Buttons mit Parametern
```html
<button m:action="editItem">
    <m:parameter name="id" value="${item.id}"/>
    <m:parameter name="mode" value="edit"/>
    Bearbeiten
</button>
```

### Buttons in Formularen
Buttons innerhalb von Formularen führen Form-Submit mit der angegebenen Action durch:

```html
<form m:binding="userData">
    <input m:binding="name" type="text"/>
    <input m:binding="email" type="email"/>
    <button m:action="saveUser">Benutzer speichern</button>
</form>
```

## Vergleich: Button vs Link

| Szenario | Button | Link |
|----------|---------|------|
| Außerhalb Form | `<button m:action="action">` | `<a m:action="action">` |
| Styling | Button-Styling | Link-Styling |
| Semantik | Aktion/Befehl | Navigation |
| Accessibility | Button-Semantik | Link-Semantik |

## Technische Details

### Automatische type="button" Setzung
- Buttons mit `m:action` erhalten automatisch `type="button"`
- Verhindert ungewollte Form-Submits
- User muss nicht über HTML-Button-Semantik nachdenken

### Kontextabhängiges Verhalten
- **Außerhalb Form**: Direkte Frontlet/Page-Action (wie ActionLink)
- **Innerhalb Form**: Form-Submit mit Action (wie Submit-Button)

### Handler-Architektur
- `ActionButtonHandler` für Buttons mit `m:action`
- `FormSubmitterHandler` für spezielle Submit-Elemente
- Automatische Erkennung im `HandlerBuilder`

## Best Practices

### Wann Button vs Link verwenden?
- **Button**: Für Aktionen, Befehle, Operationen
- **Link**: Für Navigation, Verweise, Downloads

### Beispiele
```html
<!-- Gut: Aktionen als Buttons -->
<button m:action="save">Speichern</button>
<button m:action="delete">Löschen</button>
<button m:action="calculate">Berechnen</button>

<!-- Gut: Navigation als Links -->
<a m:page="/details.html">Details ansehen</a>
<a m:frontlet="DetailFrontlet">Details laden</a>
```

## Integration mit Reactive State
Action Buttons sind vollständig in das Reactive State System integriert:

```html
<p>Zähler: ${state.counter}</p>
<button m:action="increment">+1</button>
<button m:action="decrement">-1</button>
```

Siehe auch: [Reactive State Documentation]