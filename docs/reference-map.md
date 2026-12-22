# MEAK API map

[User documentation](user/README.md)

## Working Map

Use this map while building or reviewing an application. The root README shows the feature surface; this map is more
complete and intentionally detailed.

### Application Structure

- [Runtime choices and dependencies](user/runtime-and-dependencies.md)
- [Cloud Native and native images](user/cloud-native.md)
- [MEAK Boot applications with `@MeakBootApplication`](user/annotations.md#class-annotations)
- [Spring Boot integration](user/runtime-and-dependencies.md#runtime-choice)
- [Groovy 4+ controllers and forms](user/groovy.md)
- [Kotlin controllers, forms, and native executables](user/kotlin.md)
- [Template location, `@HtmlFile`, `@DefaultHtmlFile`, generated templates, generated tests](user/template-location-and-mapping.md)
- [Static resources](user/runtime-and-dependencies.md#static-resources)
- [Reusable web artifacts with replaceable templates](user/advanced/reusable-web-artifacts.md)
- [Microfrontend Architecture and distributed mode](user/advanced/microfrontend-architecture.md)

### Pages, Components, And UI Composition

- [Pages with `@Page` and `@WelcomePage`](user/core-model.md#pages)
- [Frontlets with `@Frontlet`](user/core-model.md#frontlets)
- [Frontlet containers](user/core-model.md#frontlet-containers)
- [Includes with `@Include`](user/core-model.md#includes)
- [Modals with `@Modal`](user/modals.md)
- [Routers with `@Router` and `@Route`](user/routers.md)
- [Page and frontlet titles with `@Title`](user/annotations.md#method-annotations)

### Controller Data And Actions

- [Model data with `@ModelData`](user/core-model.md#model-data)
- [Form data with `@FormData`](user/forms-and-validation.md#basic-form-binding)
- [Actions with `@Action`](user/core-model.md#actions)
- [Action results as model data with `@Action` plus `@ModelData`](user/annotations.md#action-results-as-model-data)
- [Shared values with `@SharedValue`](user/annotations.md#shared-values)
- [Path variables with `@PathVariable`](user/annotations.md#parameter-field-and-record-component-annotations)
- [Query parameters with `@QueryParameter`](user/annotations.md#parameter-field-and-record-component-annotations)
- [Action parameters with `@ActionParameter`](user/annotations.md#parameter-field-and-record-component-annotations)
- [Frontlet parameters with `@FrontletParameter`](user/annotations.md#parameter-field-and-record-component-annotations)
- [Modal parameters with `@ModalParameter`](user/annotations.md#parameter-field-and-record-component-annotations)
- [Client id with `@ClientId`](user/annotations.md#parameter-field-and-record-component-annotations)
- [User id with `@UserId`](user/annotations.md#parameter-field-and-record-component-annotations)
- [Current user context with `UserContext`](user/annotations.md#parameter-field-and-record-component-annotations)

### Navigation And Responses

- [Page links and `m:page`](user/navigation.md#page-links)
- [Action links, buttons, and `m:action`](user/navigation.md#action-links-and-buttons)
- [Form actions and validation-aware submit behavior](user/navigation.md#form-actions)
- [Returning page classes](user/navigation.md#return-a-page-class)
- [Returning `PageResponse`](user/navigation.md#return-pageresponse)
- [Returning `PageUrlResponse`](user/navigation.md#return-pageurlresponse)
- [Frontlet navigation and `FrontletResponse`](user/navigation.md#frontlet-navigation)
- [Writing browser store data from responses](user/navigation.md#store-data-on-responses)
- [Returning `ModalResponse`](user/navigation.md#return-modalresponse)
- [Deep linking](user/navigation.md#deep-linking)
- [`void` actions and automatic refresh](user/navigation.md#void-actions)

### Templates, Tags, And Attributes

- [Expression language](user/templates.md#expression-language)
- [Property and index access](user/templates.md#property-and-index-access)
- [Operators and conditions](user/templates.md#operators-and-conditions)
- [Built-in EL functions](user/templates.md#built-in-el-functions)
- [Formatting helpers such as `formatDate`, `formatDateTime`, and `formatTime`](user/templates.md#built-in-el-functions)
- [Iteration with `m:foreach`, `m:repeat`, and `<m:foreach>`](user/templates.md#iteration)
- [Conditions with `m:if` and `<m:if>`](user/templates.md#conditions)
- [MEAK navigation tags and attributes](user/tags-and-attributes.md#page-navigation)
- [MEAK action tags and attributes](user/tags-and-attributes.md#actions)
- [Drag and drop attributes `m:drag` and `m:drop`](user/tags-and-attributes.md#drag-and-drop-actions)
- [Modal tag and attribute syntax](user/tags-and-attributes.md#modals)
- [Frontlet tag and attribute syntax](user/tags-and-attributes.md#frontlets)
- [Includes](user/tags-and-attributes.md#includes)
- [Forms](user/tags-and-attributes.md#forms)
- [Validation message tags and attributes](user/tags-and-attributes.md#validation-messages)
- [Error highlighting with `m:error-class` and `m:error-style`](user/tags-and-attributes.md#validation-messages)
- [Dynamic classes with `m:class`](user/tags-and-attributes.md#dynamic-classes)
- [Client state and storage bindings](user/tags-and-attributes.md#client-state)
- [Raw trusted content with `m:raw`](user/tags-and-attributes.md#raw-content)

### Template Attribute Index

- [`m:src`](user/tags-and-attributes.md#tags-and-attributes)
- [`m:if`](user/tags-and-attributes.md#conditions)
- [`m:foreach`](user/tags-and-attributes.md#iteration)
- [`m:repeat`](user/tags-and-attributes.md#iteration)
- [`m:page`](user/tags-and-attributes.md#page-navigation)
- [`m:action`](user/tags-and-attributes.md#actions)
- [`m:drag`](user/tags-and-attributes.md#drag-and-drop-actions)
- [`m:drop`](user/tags-and-attributes.md#drag-and-drop-actions)
- [`m:logout`](user/security.md#sign-out-of-the-current-browser)
- [`m:modal`](user/tags-and-attributes.md#modals)
- [`m:frontlet-container`](user/tags-and-attributes.md#frontlets)
- [`m:default-frontlet`](user/tags-and-attributes.md#frontlets)
- [`m:scroll-to-top`](user/tags-and-attributes.md#frontlets)
- [`m:frontlet`](user/tags-and-attributes.md#frontlets)
- [`m:target-container`](user/tags-and-attributes.md#frontlets)
- [`m:include`](user/tags-and-attributes.md#includes)
- [`m:binding`](user/tags-and-attributes.md#forms)
- [`m:message-for`](user/tags-and-attributes.md#validation-messages)
- [`m:error-class`](user/tags-and-attributes.md#validation-messages)
- [`m:error-binding`](user/tags-and-attributes.md#validation-messages)
- [`m:error-style`](user/tags-and-attributes.md#validation-messages)
- [`m:selection-group`](user/tags-and-attributes.md#dynamic-classes)
- [`selection-group`](user/tags-and-attributes.md#dynamic-classes)
- [`m:selection-class`](user/tags-and-attributes.md#dynamic-classes)
- [`selection-class`](user/tags-and-attributes.md#dynamic-classes)
- [`m:storage-binding`](user/tags-and-attributes.md#client-state)

### Template Tag Index

- [`<m:if>`](user/tags-and-attributes.md#conditions)
- [`<m:foreach>`](user/tags-and-attributes.md#iteration)
- [`<m:a>`](user/tags-and-attributes.md#page-navigation)
- [`<m:button>`](user/tags-and-attributes.md#page-navigation)
- [`<m:action>`](user/tags-and-attributes.md#actions)
- [`<m:parameter>`](user/tags-and-attributes.md#actions)
- [`<m:frontlet-container>`](user/tags-and-attributes.md#frontlets)
- [`<m:frontlet>`](user/tags-and-attributes.md#frontlets)
- [`<m:include>`](user/tags-and-attributes.md#includes)
- [`<m:form>`](user/tags-and-attributes.md#forms)
- [`<m:input>`](user/tags-and-attributes.md#forms)
- [`<m:textarea>`](user/tags-and-attributes.md#forms)
- [`<m:select>`](user/tags-and-attributes.md#forms)
- [`<m:checkbox>`](user/tags-and-attributes.md#forms)
- [`<m:radio>`](user/tags-and-attributes.md#forms)
- [`<m:submit>`](user/tags-and-attributes.md#forms)
- [`<m:message>`](user/tags-and-attributes.md#validation-messages)
- [`<m:global-messages>`](user/tags-and-attributes.md#validation-messages)
- [`<m:storage-binding>`](user/tags-and-attributes.md#client-state)
- [`<m:template>`](user/core-model.md#when-to-use-a-frontlet)
- [`<m:raw>`](user/tags-and-attributes.md#raw-content)

### Forms, Validation, And Formatting

- [Basic form binding](user/forms-and-validation.md#basic-form-binding)
- [Multiple submit actions](user/forms-and-validation.md#multiple-submit-actions)
- [Nested objects and lists](user/forms-and-validation.md#nested-objects-and-lists)
- [File uploads with `@Upload`](user/forms-and-validation.md#file-uploads)
- [Type conversion](user/forms-and-validation.md#type-conversion)
- [Custom formatters with `@UseFormatter`](user/forms-and-validation.md#custom-formatters)
- [Validation annotations `@Mandatory`, `@AllElementsMandatory`, `@EMail`, `@MinLength`, `@MaxLength`, `@RegExpr`, `@Validate`, `@LabelKey`, `@NullAllowed`](user/annotations.md#parameter-field-and-record-component-annotations)
- [Validation messages, global messages, and field messages](user/forms-and-validation.md)
- [Validation highlighting](user/tags-and-attributes.md#validation-messages)

### Events, Push, And Client Refresh

- [Refresh events](user/events.md)
- [Server-triggered refresh events](user/request-lifecycle.md#server-triggered-refresh-events)
- [`@RefreshOnUpdateEvents`](user/annotations.md#class-annotations)
- [`RefreshEventPublisher`](user/events.md)
- [Publishing to all clients](user/events.md)
- [Publishing to one client](user/events.md)
- [Visible page and frontlet refresh behavior](user/events.md)
- [Scheduled jobs with `@Scheduled`](user/scheduled-jobs.md)
- [Run a job at a specific time or on a cron schedule (0.5.0 preview)](user/howtos.md#schedule-a-background-job)

### Client State

- [`@LocalStorage`](user/annotations.md#browser-storage-parameters)
- [`@SessionStorage`](user/annotations.md#browser-storage-parameters)
- [`@ClientState`](user/annotations.md#browser-storage-parameters)
- [`localStorage(...)`, `sessionStorage(...)`, and `clientState(...)` on response objects](user/navigation.md#store-data-on-responses)
- [Storage bindings in templates](user/tags-and-attributes.md#client-state)
- [Integration-test browser storage](user/advanced/integration-test-browser.md#storage)

### Persistence

- [SQL overview](user/sql.md)
- [SQL DDL builder and change sets](user/sql.md#ddl-builder-and-change-sets)
- [SQL `dev.meak.ddl.DDL`](user/sql.md#ddl-builder-and-change-sets)
- [SQL `dev.meak.ddl.@ChangeSet`](user/sql.md#ddl-builder-and-change-sets)
- [SQL `dev.meak.ddl.@Change`](user/sql.md#ddl-builder-and-change-sets)
- [SQL `@Entity`](user/sql.md#entity-mapping)
- [SQL `@Column`](user/sql.md#entity-mapping)
- [SQL `@Ignore`](user/sql.md#entity-mapping)
- [SQL `@JsonColumn`](user/sql.md#entity-mapping)
- [SQL `@NoColumn`](user/sql.md#entity-mapping)
- [SQL `@OptionalColumn`](user/sql.md#entity-mapping)
- [SQL `@Repository`](user/sql.md#repositories)
- [SQL `@Param`](user/sql.md#select)
- [SQL `@Select`](user/sql.md#select)
- [SQL `@Insert`](user/sql.md#insert-and-update)
- [SQL `@Update`](user/sql.md#insert-and-update)
- [SQL `@Save`](user/sql.md#save)
- [SQL `@Delete`](user/sql.md#delete)
- [SQL `@Transactional`](user/sql.md#transactions)
- [SQL `@Function`](user/sql.md#functions-and-stored-procedures)
- [SQL `@StoredProcedure`](user/sql.md#functions-and-stored-procedures)
- [MongoDB overview](user/mongodb.md)
- [MongoDB `@MongoDocument`](user/mongodb.md#documents)
- [MongoDB `@MongoId`](user/mongodb.md#documents)
- [MongoDB `@MongoField`](user/mongodb.md#documents)
- [MongoDB `@MongoIgnore`](user/mongodb.md#documents)
- [MongoDB `@MongoRepository`](user/mongodb.md#repositories)
- [MongoDB `@MongoQuery`](user/mongodb.md#repositories)
- [MongoDB `@MongoWatch`](user/mongodb.md#change-streams)

### Security

- [Local authentication](user/security.md#local-authentication)
- [`@Authenticated`](user/security.md#page-and-action-roles)
- [`@Roles`](user/security.md#page-and-action-roles)
- [`@OwnedBy`](user/security.md#ownership-checks)
- [Role-based template visibility](user/security.md#role-based-visibility-in-templates)
- [DTO roles](user/security.md#dto-roles)
- [Custom login template](user/security.md#custom-login-template)
- [External OpenID Connect providers](user/security.md#external-idp)
- [Keycloak](user/security.md#keycloak)
- [Google](user/security.md#google)
- [MEAK as an OpenID Connect provider](user/security.md#meak-as-an-openid-connect-provider)
- [SSO in distributed MEAK applications](user/security.md#sso-in-distributed-meak-applications)

### Plain HTTP Endpoints For External Clients

- [Plain endpoint annotations](user/annotations.md#plain-http-endpoint-annotations)
- [`@Controller`](user/annotations.md#plain-http-endpoint-annotations)
- [`@Get`, `@Post`, `@Put`, `@Delete`, `@Head`, `@Options`, `@Trace`](user/annotations.md#plain-http-endpoint-annotations)
- [`@RequestBody`](user/annotations.md#plain-http-endpoint-annotations)
- [`@RequestHeader`, `@ResponseHeader`, `@CookieValue`, `@BearerToken`](user/annotations.md#plain-http-endpoint-annotations)
- [`@UrlParameter` and `dev.meak.http.PathVariable`](user/annotations.md#plain-http-endpoint-annotations)
- [`@Produces`](user/annotations.md#plain-http-endpoint-annotations)
- [`@PublicResources`](user/annotations.md#plain-http-endpoint-annotations)

### Context, Configuration, And Extension Points

- [`@Component`, `@Service`, `@DefaultComponent`](user/annotations.md#class-annotations)
- [`@Bean`](user/annotations.md#method-annotations)
- [`@Inject`](user/annotations.md#parameter-field-and-record-component-annotations)
- [`@Value`](user/annotations.md#configuration-values)
- [`@Init`](user/annotations.md#method-annotations)
- [`@EventListener`](user/annotations.md#method-annotations)
- [`@Scheduled`](user/scheduled-jobs.md)
- [`@Proxy`](user/advanced/custom-proxies.md)
- [`@UseAdvice`](user/advanced/aspects.md)
- [`@ImportInstances`](user/annotations.md#advanced-and-rarely-needed-annotations)
- [Custom proxies](user/advanced/custom-proxies.md)
- [Aspects and interface advice](user/advanced/aspects.md)
- [Custom JavaScript extension files](user/advanced/custom-javascript.md#register-extension-files)
- [JavaScript extension dependency artifacts, including `meak-javascript-jquery`](user/advanced/custom-javascript.md#add-a-javascript-extension-dependency)
- [Custom EL functions](user/advanced/custom-javascript.md#add-custom-el-functions)
- [Submitting MEAK forms from JavaScript](user/advanced/custom-javascript.md#submit-a-meak-form-from-javascript)

### Testing And Tools

- [Examples and tests](user/examples-and-tests.md)
- [Integration-test browser model](user/advanced/integration-test-browser.md)
- [Drag and drop integration tests](user/drag-and-drop.md#testing)
- [`@MeakTest`](user/examples-and-tests.md)
- [`dev.meak.test.Mock`, `dev.meak.test.Spy`, and `dev.meak.test.Captor`](user/examples-and-tests.md)
- [Gradle plugin and tools](user/gradle-plugin.md)
- [`meakTemplates`](user/gradle-plugin.md#meaktemplates)
- [`meakDomain`](user/gradle-plugin.md#meakdomain)
- [`meakTests`](user/gradle-plugin.md#meaktests)
- [`meakValidate`](user/gradle-plugin.md#meakvalidate)
- [`meakJar`](user/gradle-plugin.md#meakjar)
- [`meakRun`](user/gradle-plugin.md#meakrun)

## Annotation Index

This index lists the public annotations a user can encounter. When two modules use the same simple name, the package is
shown in the link text.

### MEAK Controller API

- [`@Action`](user/annotations.md#method-annotations)
- [`@ActionParameter`](user/annotations.md#parameter-field-and-record-component-annotations)
- [`@Authenticated`](user/annotations.md#class-annotations)
- [`@ClientId`](user/annotations.md#parameter-field-and-record-component-annotations)
- [`@ClientState`](user/annotations.md#browser-storage-parameters)
- [`@DefaultHtmlFile`](user/template-location-and-mapping.md#default-templates)
- [`@FormData`](user/forms-and-validation.md#basic-form-binding)
- [`@Frontlet`](user/core-model.md#frontlets)
- [`@FrontletParameter`](user/annotations.md#parameter-field-and-record-component-annotations)
- [`@HtmlFile`](user/template-location-and-mapping.md#explicit-template-with-htmlfile)
- [`@ImportInstances`](user/annotations.md#advanced-and-rarely-needed-annotations)
- [`@Include`](user/core-model.md#includes)
- [`@LocalStorage`](user/annotations.md#browser-storage-parameters)
- [`@ModalParameter`](user/modals.md#define-a-modal)
- [`@Modal`](user/modals.md)
- [`@ModelData`](user/core-model.md#model-data)
- [`@NullAllowed`](user/annotations.md#parameter-field-and-record-component-annotations)
- [`@OwnedBy`](user/security.md#ownership-checks)
- [`@Page`](user/core-model.md#pages)
- [`@PathVariable`](user/annotations.md#parameter-field-and-record-component-annotations)
- [`@QueryParameter`](user/annotations.md#parameter-field-and-record-component-annotations)
- [`@RefreshOnUpdateEvents`](user/events.md)
- [`@Roles`](user/security.md#page-and-action-roles)
- [`@Route`](user/routers.md#how-routing-works)
- [`@Router`](user/routers.md)
- [`@SessionStorage`](user/annotations.md#browser-storage-parameters)
- [`@SharedValue`](user/annotations.md#shared-values)
- [`@Title`](user/annotations.md#method-annotations)
- [`@Upload`](user/forms-and-validation.md#file-uploads)
- [`@UseFormatter`](user/forms-and-validation.md#custom-formatters)
- [`@UserId`](user/annotations.md#parameter-field-and-record-component-annotations)
- [`@WelcomePage`](user/core-model.md#pages)

### Local authentication

- [`@Login`](user/annotations.md#recognize-the-built-in-login-marker) marks the built-in login data.

### Validation

- [`@AllElementsMandatory`](user/annotations.md#parameter-field-and-record-component-annotations)
- [`@EMail`](user/annotations.md#parameter-field-and-record-component-annotations)
- [`@LabelKey`](user/annotations.md#parameter-field-and-record-component-annotations)
- [`@Mandatory`](user/annotations.md#parameter-field-and-record-component-annotations)
- [`@MinLength`](user/annotations.md#parameter-field-and-record-component-annotations)
- [`@MaxLength`](user/annotations.md#parameter-field-and-record-component-annotations)
- [`@RegExpr`](user/annotations.md#parameter-field-and-record-component-annotations)
- [`@Validate`](user/annotations.md#parameter-field-and-record-component-annotations)

### Context And Boot

- [`@Bean`](user/annotations.md#method-annotations)
- [`@Component`](user/annotations.md#class-annotations)
- [`@DefaultComponent`](user/annotations.md#class-annotations)
- [`@EventListener`](user/annotations.md#method-annotations)
- [`@Inject`](user/annotations.md#parameter-field-and-record-component-annotations)
- [`@Init`](user/annotations.md#method-annotations)
- [`@Proxy`](user/advanced/custom-proxies.md)
- [`@UseAdvice`](user/advanced/aspects.md)
- [`@Scheduled`](user/scheduled-jobs.md)
- [`@Service`](user/annotations.md#class-annotations)
- [`@Value`](user/annotations.md#configuration-values)
- [`@MeakBootApplication`](user/annotations.md#class-annotations)

### Plain HTTP Controller API For External Clients

- [`@Controller`](user/annotations.md#plain-http-endpoint-annotations)
- [`@Get`](user/annotations.md#plain-http-endpoint-annotations)
- [`@Post`](user/annotations.md#plain-http-endpoint-annotations)
- [`@Put`](user/annotations.md#plain-http-endpoint-annotations)
- [`@MeakHttpApplication`](user/howtos.md#build-an-http-service)
- [`dev.meak.http.@Delete`](user/annotations.md#plain-http-endpoint-annotations)
- [`@Head`](user/annotations.md#plain-http-endpoint-annotations)
- [`@Options`](user/annotations.md#plain-http-endpoint-annotations)
- [`@Trace`](user/annotations.md#plain-http-endpoint-annotations)
- [`@RequestBody`](user/annotations.md#plain-http-endpoint-annotations)
- [`@RequestHeader`](user/annotations.md#plain-http-endpoint-annotations)
- [`@ResponseHeader`](user/annotations.md#plain-http-endpoint-annotations)
- [`@CookieValue`](user/annotations.md#plain-http-endpoint-annotations)
- [`@BearerToken`](user/annotations.md#plain-http-endpoint-annotations)
- [`@UrlParameter`](user/annotations.md#plain-http-endpoint-annotations)
- [`dev.meak.http.@PathVariable`](user/annotations.md#plain-http-endpoint-annotations)
- [`@Produces`](user/annotations.md#plain-http-endpoint-annotations)
- [`@PublicResources`](user/annotations.md#plain-http-endpoint-annotations)

### SQL

- [`dev.meak.ddl.@Change`](user/sql.md#ddl-builder-and-change-sets)
- [`dev.meak.ddl.@ChangeSet`](user/sql.md#ddl-builder-and-change-sets)
- [`@Column`](user/sql.md#entity-mapping)
- [`dev.meak.sql.@Delete`](user/sql.md#delete)
- [`dev.meak.ddl.DDL`](user/sql.md#ddl-builder-and-change-sets)
- [`@Entity`](user/sql.md#entity-mapping)
- [`@Function`](user/sql.md#functions-and-stored-procedures)
- [`@Ignore`](user/sql.md#entity-mapping)
- [`@Insert`](user/sql.md#insert-and-update)
- [`@JsonColumn`](user/sql.md#entity-mapping)
- [`@NoColumn`](user/sql.md#entity-mapping)
- [`@OptionalColumn`](user/sql.md#entity-mapping)
- [`@Param`](user/sql.md#select)
- [`@Repository`](user/sql.md#repositories)
- [`@Save`](user/sql.md#save)
- [`@Select`](user/sql.md#select)
- [`@StoredProcedure`](user/sql.md#functions-and-stored-procedures)
- [`@Transactional`](user/sql.md#transactions)
- [`@Update`](user/sql.md#insert-and-update)

### MongoDB

- [`@MongoDocument`](user/mongodb.md#documents)
- [`@MongoField`](user/mongodb.md#documents)
- [`@MongoId`](user/mongodb.md#documents)
- [`@MongoIgnore`](user/mongodb.md#documents)
- [`@MongoQuery`](user/mongodb.md#repositories)
- [`@MongoRepository`](user/mongodb.md#repositories)
- [`@MongoWatch`](user/mongodb.md#change-streams)

### Test Support

- [`@MeakTest`](user/examples-and-tests.md)
- [`dev.meak.test.@Mock`](user/examples-and-tests.md)
- [`dev.meak.test.@Spy`](user/examples-and-tests.md)
- [`dev.meak.test.@Captor`](user/examples-and-tests.md)
