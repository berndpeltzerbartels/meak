# MEAK Framework - AI Coding Agent Instructions

MEAK is a Java web framework for server-side rendered HTML with plain HTML templates and explicit Java controllers. Avoid template engines - MEAK promotes clear separation between Java logic and HTML structure.

## Core Architecture

### Controllers & Annotations
- **`@Page("/path.html")`** - Marks page controllers with URL mapping
- **`@Frontlet`** - Marks reusable pagelet controllers (ID defaults to class SimpleName)
- Controllers map 1:1 with HTML files in same package structure

### Controller Methods
- **`@ModelData`** - Provides data to templates (key = method name or annotation value)
- **`@FormData("key")`** - Handles form binding and validation
- **`@Action("name")`** - Handles user interactions (buttons, links)
- **`@RequestScope`**, **`@ClientState`**, **`@LocalStorage`** - Different data scopes

### HTML Template Integration
- Use `xmlns:m="https://meak.dev/xsd"` namespace
- **`<m:frontlet-container container-id="id" default-frontlet="FrontletClass"/>`** - Embeds pagelets
- **`m:action="methodName"`** with **`<m:parameter name="key" value="${value}"/>`**
- **`m:foreach="item:${items}"`** or **`<m:foreach array="${items}" var="item">`**
- **`m:frontlet="FrontletClass"`** loads pagelets, **`m:page="/url"`** navigates

## Key Patterns

### Request Flow
1. `ClientRequest` → `ControllerService` → `ControllerWrapper`
2. Controller methods return `PageResponse`, `FrontletResponse`, `Class<?>`, or `void`
3. `ControllerMethodResultMapper` handles navigation logic
4. Frontlets/Pages resolved via `PageControllerWrappers`/`FrontletControllerWrappers`

### Multi-Framework Support
- **Spring**: Use `@Component` + MEAK annotations
- **Micronaut**: Controllers implement framework-specific interfaces
- Framework adapters (`MicronautController`, Spring equivalents) bridge to `FrontendService`

### JavaScript Integration
- Auto-generated JS in `meak-javascript` module compiles to single file
- `FrontletContainerHandler`, `PageLinkHandler` handle client-side interactions
- No manual JavaScript required for standard interactions

## Development Workflow

### Build & Test
- **Gradle multi-project**: Root + ~30 modules (core: `meak-server`, `meak-context`, `meak-controller-api`)
- **Integration tests**: Use `IntegrationTestContext.builder().withSingleton(PageClass.class).build()`
- **Browser tests**: Run the shared end-to-end suite and the Chess and CRM example suites.

### File Organization
```
MyPage.java          // @Page("/mypage.html") 
MyPage.html          // In same package, uses ${modelData}
MyFrontlet.java        // @Frontlet, embedded in pages
MyFrontlet.html        // Frontlet template
```

### Common Response Patterns
```java
import dev.meak.Action;
import dev.meak.FrontletResponse;

@Action 
void simpleAction() { } // Stay on current page

@Action
Class<?> navigate() { return OtherPage.class; } // Page navigation

@Action  
FrontletResponse updateFrontlet() { return new FrontletResponse(SomeFrontlet.class); }
```

### Testing Controllers
Use `IntegrationTestContext` - no web server needed:
```java 
import dev.meak.context.IntegrationTestContext;

import static org.junit.jupiter.api.Assertions.assertEquals;

var context = IntegrationTestContext.builder()
    .withSingleton(MyPage.class).build();
var result = context.openPage(MyPage.class);
assertEquals("expected", result.getDocument().getElementById("test").getInnerText());
```

## Critical Implementation Details
- `ControllerWrapper` handles method invocation lifecycle
- `PathResolver` manages URL routing and path variables  
- `HtmlResourcePathResolver` locates HTML files by convention
- Framework-agnostic core (`meak-server`) with adapter pattern for Spring/Micronaut
- Frontlet containers use `container-id` for dynamic content replacement
- All framework configuration via Java annotations - no XML/YAML config files