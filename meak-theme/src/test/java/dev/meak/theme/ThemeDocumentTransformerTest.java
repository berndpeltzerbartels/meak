package dev.meak.theme;

import dev.meak.html.HtmlParser;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ThemeDocumentTransformerTest {

    private final HtmlParser parser = new HtmlParser();
    private final ThemeDocumentTransformer transformer = new ThemeDocumentTransformer();

    @Test
    void translatesThemeLayoutAttributesToExistingCssClasses() {
        var document = parser.parse("""
                <html>
                  <body>
                    <main xt:wrapper>
                      <section class="customers" xt:grid="3">
                        <div xt:span="2" xt:field>
                          <input>
                        </div>
                      </section>
                    </main>
                  </body>
                </html>
                """);

        var html = transformer.transform(document).toHtml();

        assertTrue(html.contains("class=\"wrapper\""));
        assertTrue(html.contains("class=\"customers col3\""));
        assertTrue(html.contains("class=\"form-field span2\""));
        assertFalse(html.contains("xt:wrapper"));
        assertFalse(html.contains("xt:grid"));
        assertFalse(html.contains("xt:span"));
        assertFalse(html.contains("xt:field"));
    }

    @Test
    void rejectsUnsupportedGridWidths() {
        var document = parser.parse("<div xt:grid=\"12\"></div>");

        assertThrows(IllegalArgumentException.class, () -> transformer.transform(document));
    }

    @Test
    void expandsThemeFormWithInputAndSubmitButton() {
        var document = parser.parse("""
                <html>
                  <body>
                    <xt:form binding="customer" action="saveCustomer" submit-label="Save">
                      <xt:input binding="firstName" title="First name" span="2"/>
                    </xt:form>
                  </body>
                </html>
                """);

        var html = transformer.transform(document).toHtml();

        assertTrue(html.contains("<form m:binding=\"customer\">"));
        assertTrue(html.contains("<div class=\"form-field span2\">"));
        assertTrue(html.contains("<label for=\"firstName\" m:binding=\"firstName\" m:error-class=\"error\">First name</label>"));
        assertTrue(html.contains("<input id=\"firstName\" type=\"text\" m:binding=\"firstName\" m:error-class=\"error\">"));
        assertFalse(html.contains("span=\"2\""));
        assertTrue(html.contains("<div m:message-for=\"firstName\"></div>"));
        assertTrue(html.contains("<button type=\"submit\" m:action=\"saveCustomer\">Save</button>"));
        assertFalse(html.contains("xt:form"));
        assertFalse(html.contains("xt:input"));
    }

    @Test
    void expandsThemeSelectWithGeneratedOptions() {
        var document = parser.parse("""
                <html>
                  <body>
                    <xt:select binding="stage" title="Stage" span="2" options="stages" option-value="code" option-label="label"/>
                  </body>
                </html>
                """);

        var html = transformer.transform(document).toHtml();

        assertTrue(html.contains("<div class=\"form-field span2\">"));
        assertTrue(html.contains("<label for=\"stage\" m:binding=\"stage\" m:error-class=\"error\">Stage</label>"));
        assertTrue(html.contains("<select id=\"stage\" m:binding=\"stage\" m:error-class=\"error\">"));
        assertFalse(html.contains("span=\"2\""));
        assertTrue(html.contains("<option m:repeat=\"option:stages\" value=\"${option.code}\">${option.label}</option>"));
        assertTrue(html.contains("<div m:message-for=\"stage\"></div>"));
        assertFalse(html.contains("xt:select"));
    }

    @Test
    void expandsThemeTextareaCheckboxAndRadioGroup() {
        var document = parser.parse("""
                <html>
                  <body>
                    <xt:textarea binding="notes" title="Notes" rows="5" span="2"/>
                    <xt:checkbox binding="newsletter" title="Newsletter"/>
                    <xt:radio binding="contactType" title="Preferred contact" options="contactTypes" option-value="code" option-label="label" span="3"/>
                  </body>
                </html>
                """);

        var html = transformer.transform(document).toHtml();

        assertTrue(html.contains("<div class=\"form-field span2\">"));
        assertTrue(html.contains("<label for=\"notes\" m:binding=\"notes\" m:error-class=\"error\">Notes</label>"));
        assertTrue(html.contains("<textarea rows=\"5\" id=\"notes\" m:binding=\"notes\" m:error-class=\"error\"></textarea>"));
        assertTrue(html.contains("<label for=\"newsletter\" m:binding=\"newsletter\" m:error-class=\"error\" aria-label=\"Newsletter\">"));
        assertTrue(html.contains("<input id=\"newsletter\" type=\"checkbox\" m:binding=\"newsletter\" m:error-class=\"error\">Newsletter</label>"));
        assertTrue(html.contains("<div class=\"form-field span3 radio-group\">"));
        assertTrue(html.contains("<div m:binding=\"contactType\" m:error-class=\"error\">Preferred contact</div>"));
        assertTrue(html.contains("<label m:repeat=\"option:contactTypes\">"));
        assertTrue(html.contains("<input type=\"radio\" m:binding=\"contactType\" value=\"${option.code}\">"));
        assertTrue(html.contains("<span>${option.label}</span>"));
        assertTrue(html.contains("<div m:message-for=\"contactType\"></div>"));
        assertFalse(html.contains("xt:textarea"));
        assertFalse(html.contains("xt:checkbox"));
        assertFalse(html.contains("xt:radio"));
    }

    @Test
    void expandsThemeFormPageWithoutUserHtmlScaffold() {
        var document = parser.parse("""
                <html>
                  <body>
                    <xt:form-page title="Edit customer" binding="customer" action="saveCustomer" submit-label="Save">
                      <xt:input binding="firstName" title="First name"/>
                    </xt:form-page>
                  </body>
                </html>
                """);

        var html = transformer.transform(document).toHtml();

        assertTrue(html.contains("<main class=\"wrapper\">"));
        assertTrue(html.contains("<h1>Edit customer</h1>"));
        assertTrue(html.contains("<form m:binding=\"customer\">"));
        assertTrue(html.contains("<input id=\"firstName\" type=\"text\" m:binding=\"firstName\" m:error-class=\"error\">"));
        assertTrue(html.contains("<button type=\"submit\" m:action=\"saveCustomer\">Save</button>"));
        assertFalse(html.contains("xt:form-page"));
    }

    @Test
    void expandsThemeNavigationAndGridTags() {
        var document = parser.parse("""
                <html>
                  <body>
                    <xt:navigation logo="/logo.svg" logo-alt="Acme">
                      <xt:nav-item page="/dashboard.html" label="Dashboard"/>
                      <xt:nav-group label="Customers">
                        <xt:nav-item page="/customers.html" label="All customers"/>
                      </xt:nav-group>
                    </xt:navigation>
                    <xt:grid columns="3">
                      <div>One</div>
                      <div>Two</div>
                    </xt:grid>
                  </body>
                </html>
                """);

        var html = transformer.transform(document).toHtml();

        assertTrue(html.contains("<nav class=\"nav\">"));
        assertTrue(html.contains("<img src=\"/logo.svg\" alt=\"Acme\">"));
        assertTrue(html.contains("<a m:page=\"/dashboard.html\">Dashboard</a>"));
        assertTrue(html.contains("<a href=\"#\">Customers</a>"));
        assertTrue(html.contains("<a m:page=\"/customers.html\">All customers</a>"));
        assertTrue(html.contains("<section class=\"col3\">"));
        assertFalse(html.contains("xt:navigation"));
        assertFalse(html.contains("xt:grid"));
    }

    @Test
    void allowsUnbrandedNavigationAndFullWidthFieldsInWideGrids() {
        var document = parser.parse("""
                <html><body>
                    <xt:navigation logo="none"><xt:nav-item href="/" label="Home"/></xt:navigation>
                    <xt:grid columns="11"><xt:input binding="name" title="Name" span="11"/></xt:grid>
                </body></html>
                """);
        var html = transformer.transform(document).toHtml();
        assertTrue(html.contains("data-no-logo="));
        assertFalse(html.contains("<img"));
        assertTrue(html.contains("span11"));
    }

    @Test
    void rendersTheDefaultMeakNavigationLogo() {
        var document = parser.parse("<html><body><xt:navigation></xt:navigation></body></html>");

        var html = transformer.transform(document).toHtml();

        assertTrue(html.contains("<img src=\"/default-theme-logo.svg\" alt=\"MEAK\">"));
    }

    @Test
    void expandsGridWithFieldSpans() {
        var document = parser.parse("""
                <html>
                  <body>
                    <xt:grid id="customer-grid" columns="3">
                      <xt:input id="name" binding="name" title="Name" span="2"/>
                      <xt:input id="city" binding="city" title="City"/>
                      <xt:select id="stage" binding="stage" title="Stage" options="stages" span="3"/>
                    </xt:grid>
                  </body>
                </html>
                """);

        var html = transformer.transform(document).toHtml();

        assertTrue(html.contains("<section id=\"customer-grid\" class=\"col3\">"));
        assertTrue(html.contains("<div class=\"form-field span2\">"));
        assertTrue(html.contains("<input id=\"name\" type=\"text\" m:binding=\"name\" m:error-class=\"error\">"));
        assertTrue(html.contains("<input id=\"city\" type=\"text\" m:binding=\"city\" m:error-class=\"error\">"));
        assertTrue(html.contains("<div class=\"form-field span3\">"));
        assertTrue(html.contains("<select id=\"stage\" m:binding=\"stage\" m:error-class=\"error\">"));
        assertFalse(html.contains("span=\"2\""));
        assertFalse(html.contains("span=\"3\""));
        assertFalse(html.contains("xt:grid"));
        assertFalse(html.contains("xt:input"));
        assertFalse(html.contains("xt:select"));
    }
}
