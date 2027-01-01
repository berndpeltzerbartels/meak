// Datei: meak-test/src/test/java/dev/meak/test/dom/ElementJsIntegrationTest.java

package dev.meak.test.dom;

import dev.meak.test.js.JSUtil;
import dev.meak.test.js.LocalStorage;
import dev.meak.test.js.SessionStorage;
import dev.meak.utils.xml.XmlUtil;
import org.graalvm.polyglot.Context;
import org.graalvm.polyglot.Value;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ElementJsIntegrationTest {

    static DocumentImpl document;
    static Context context;

    @BeforeEach
    void setUp() {
        document = (DocumentImpl) Document.of("<html><head><title>Initial</title></head><body><div id=\"main\"></div></body></html>");
        var localStorage = new LocalStorage();
        var sessionStorage = new SessionStorage();
        var window = new Window(document.getLocation(), document, localStorage, sessionStorage, null);
        document.setDefaultView(window);
        context = JSUtil.context(Map.of(
                "document", document,
                "window", window,
                "localStorage", localStorage,
                "sessionStorage", sessionStorage
        ));
    }

    @Test
    void renderingASelectionIsSilentAndChangingBackClearsThePreviousOption() {
        JSUtil.execute("""
                document.getElementById('main').innerHTML = '<select id="choice"><option value="a">A</option><option id="b" value="b">B</option></select>';
                const choice = document.getElementById('choice');
                let edits = 0;
                choice.addEventListener('change', () => { edits++; });
                choice.value = 'b';
                """, context);
        var select = (SelectElement) document.getElementById("choice");
        var second = (OptionElement) document.getElementById("b");
        assertThat(second.isSelected()).isTrue();
        select.setValue("a");
        assertThat(second.isSelected()).isFalse();
        second.select();
        assertThat(JSUtil.execute("choice.value", context).asString()).isEqualTo("b");
        assertThat(JSUtil.execute("edits", context).asInt()).isEqualTo(2);
    }

    @Test
    void renderingInputValueDoesNotFireChangeButUserEditDoes() {
        var result = JSUtil.execute("""
                const main = document.getElementById('main');
                main.innerHTML = '<input id="field"/>';
                const field = document.getElementById('field');
                let edits = 0;
                field.addEventListener('change', () => { edits++; });
                field.value = 'loaded';
                field.value + '/' + edits;
                """, context);
        assertThat(result.asString()).isEqualTo("loaded/0");
        document.getInputElementById("field").setValue("edited");
        assertThat(JSUtil.execute("field.value + '/' + edits", context).asString()).isEqualTo("edited/1");
    }

    @Test
    void detachedTreeRetainsItsChildrenButLosesDocumentConnection() {
        var result = JSUtil.execute("""
                const main = document.getElementById('main');
                const dialog = document.createElement('section');
                const input = document.createElement('input');
                dialog.appendChild(input);
                const states = [input.isConnected];
                main.appendChild(dialog);
                states.push(input.isConnected, main.contains(input));
                dialog.remove();
                states.push(input.isConnected, main.contains(input), dialog.contains(input), dialog.contains(dialog));
                main.appendChild(dialog);
                states.push(input.isConnected, dialog.contains(null));
                states.join(',');
                """, context);
        assertThat(result.asString()).isEqualTo("false,true,true,false,false,true,true,true,false");
    }

    @Test
    void replacingMarkupDetachesOldNodesAndLinksReplacementText() {
        var result = JSUtil.execute("""
                const main = document.getElementById('main');
                main.innerHTML = '<div>Old</div>';
                const old = main.firstChild;
                main.innerHTML = '<b>New</b>';
                const replacement = main.firstChild;
                const states = [main.childNodes.length, replacement.localName, old.parentNode === null];
                main.textContent = 'Text';
                states.push(replacement.parentNode === null, main.firstChild.parentNode === main);
                main.textContent = '';
                states.push(main.childNodes.length);
                states.join(',');
                """, context);
        assertThat(result.asString()).isEqualTo("1,b,true,true,true,0");
    }

    @Test
    void movingFragmentInsertsItsChildrenInOrderAndEmptiesIt() {
        var result = JSUtil.execute("""
                const main = document.getElementById('main');
                const buffer = document.createDocumentFragment();
                const label = document.createElement('label');
                buffer.appendChild(label);
                buffer.appendChild(document.createElement('input'));
                main.appendChild(buffer);
                const fields = document.createDocumentFragment();
                fields.appendChild(document.createElement('span'));
                main.insertBefore(fields, label);
                [buffer.childNodes.length, fields.childNodes.length, main.childNodes.length,
                    main.firstChild.localName, label.nextSibling.localName, label.parentNode === main].join(',');
                """, context);
        assertThat(result.asString()).isEqualTo("0,0,3,span,input,true");
    }

    @Test
    void testCreateElementSetAttributeGetAttribute() {
        JSUtil.execute("var div = document.createElement('div'); div.setAttribute('data-test', 'abc'); div.getAttribute('data-test');", context);
        var div = document.getElementById("main");
        div.setAttribute("data-test", "abc");
        assertThat(div.getAttribute("data-test")).isEqualTo("abc");
    }

    @Test
    void testGetElementById() {
        Value result = JSUtil.execute("document.getElementById('main') !== null;", context);
        assertThat(result.asBoolean()).isTrue();
    }

    @Test
    void testGetElementsByTagName() {
        Value result = JSUtil.execute("document.getElementsByTagName('div').length;", context);
        assertThat(result.asInt()).isEqualTo(1);
    }

    @Test
    void testChildNodes() {
        JSUtil.execute("var span = document.createElement('span'); document.getElementById('main').appendChild(span);", context);
        Value result = JSUtil.execute("document.getElementById('main').childNodes.length;", context);
        assertThat(result.asInt()).isEqualTo(1);
    }

    @Test
    void testInsertBefore() {
        JSUtil.execute("var div = document.getElementById('main'); var span = document.createElement('span'); var p = document.createElement('p'); div.appendChild(span); div.insertBefore(p, span);", context);
        Value result = JSUtil.execute("document.getElementById('main').childNodes.item(0).localName;", context);
        assertThat(result.asString()).isEqualTo("p");
    }

    @Test
    void testInnerText() {
        JSUtil.execute("var div = document.getElementById('main'); div.innerText = 'Hallo';", context);
        Value result = JSUtil.execute("document.getElementById('main').innerText;", context);
        assertThat(result.asString()).isEqualTo("Hallo");
    }

    @Test
    void testElementAttributePropertyAssignment() {
        Value result = JSUtil.execute("""
                var div = document.createElement('div');
                div.id = 'customer-form';
                div.id;
                """, context);

        assertThat(result.asString()).isEqualTo("customer-form");
    }

    @Test
    void testInnerHTML() {
        JSUtil.execute("var div = document.getElementById('main'); div.innerHTML = '<span>Text</span>';", context);
        Value result = JSUtil.execute("document.getElementById('main').innerHTML;", context);
        var doc = XmlUtil.loadDocument(result.asString());
        assertThat(doc.getDocumentElement().getTagName()).isEqualTo("span");
    }

    @Test
    void testCreateTextNodeAndNodeValue() {
        JSUtil.execute("var text = document.createTextNode('abc'); document.getElementById('main').appendChild(text);", context);
        Value result = JSUtil.execute("document.getElementById('main').childNodes.item(0).nodeValue;", context);
        assertThat(result.asString()).isEqualTo("abc");
    }

    @Test
    void testLocalName() {
        Value result = JSUtil.execute("document.getElementById('main').localName;", context);
        assertThat(result.asString()).isEqualTo("div");
    }

    @Test
    void testCommonDocumentProperties() {
        Value result = JSUtil.execute("""
                document.title = 'Changed';
                document.cookie = 'sid=123';
                document.cookies = document.cookie + '; legacy=1';
                [
                    document.body.localName,
                    document.head.localName,
                    document.title,
                    document.cookie,
                    document.cookies,
                    document.defaultView === window,
                    window.document === document,
                    window.localStorage === localStorage,
                    window.sessionStorage === sessionStorage
                ].join('|');
                """, context);

        assertThat(result.asString()).isEqualTo("body|head|Changed|sid=123; legacy=1|sid=123; legacy=1|true|true|true|true");
    }

    @Test
    void testCommonWindowProperties() {
        Value result = JSUtil.execute("""
                window.localStorage.setItem('mode', 'test');
                window.sessionStorage.setItem('step', '1');
                [
                    window.localStorage.getItem('mode'),
                    window.sessionStorage.getItem('step'),
                    window.location === document.location
                ].join('|');
                """, context);

        assertThat(result.asString()).isEqualTo("test|1|true");
    }
}
