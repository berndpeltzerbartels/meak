# Public API Orientation for Agents

This file is an agent map, not public user documentation. Keep public explanations in `README.md`, `docs/user/`, Javadoc,
and tested examples.

## First Principles

- MEAK apps are normally plain Java controllers plus plain HTML templates.
- A new example app should use either `meak-boot` or `meak-spring`.
- Use MEAK annotations and response types before inventing raw endpoints, custom JavaScript, or direct browser plumbing.
- Use `frontlet` in new public text, examples, and tests.
- If syntax is uncertain, inspect the annotation Javadoc, runtime parser, or tests before writing an example.

## Public API Entry Points

- Controller/page/frontlet/modal API: `meak-controller-api/src/main/java/dev/meak`.
- Authentication extension API: `meak-authentication-api/src/main/java/dev/meak/auth`.
- Local tokens and key providers: `meak-token/src/main/java/dev/meak/auth`.
- SQL user-facing annotations and repositories: `meak-sql/src/main/java/dev/meak/sql`.
- MongoDB user-facing annotations and repositories: `meak-mongodb/src/main/java/dev/meak/mongodb`.
- Template validation annotation processors: `meak-apt/src/main/java/dev/meak/processor`.
- Template parser/normalizer support: `meak-html` and `meak-javascript`.

## Example App Guardrails

- Put navigation and UI behavior in `@Page`, `@Frontlet`, `@Modal`, `@Action`, `PageResponse`, `FrontletResponse`, and
  `ModalResponse` where possible.
- Use `@FormData` for forms, `@ActionParameter` for action values, `@PathVariable` and `@QueryParameter` for URL data,
  and `@FrontletParameter` or `@ModalParameter` for component instance data.
- Use `@Authenticated` for login-required examples without named roles. Use `@Roles` only for named role requirements.
- Browser-side role helpers such as `isUserInRole(...)` are visibility helpers only; the server-side controller/action
  still needs `@Authenticated` or `@Roles`.
- For existing MEAK forms triggered from custom browser code, use `MEAK.submitForm(htmlFormId, actionName)`.
- Prefer `m:*` dynamic resource attributes such as `m:src` for values that would otherwise cause early browser
  requests with unevaluated template expressions.

## Where to Verify Syntax

- Annotation usage: Javadocs in `meak-controller-api`.
- Template tags/attributes: `meak-javascript/src/main/js/classes/init/DomNormalizer.js` and `HandlerBuilder.js`.
- EL functions: `meak-javascript/src/main/js/classes/parse/ELFunctions.js`.
- Integration-test browser behavior: `meak-test/src/main/java/dev/meak/test/dom`,
  `meak-test/src/main/java/dev/meak/test/js`, and `meak-test/src/main/java/dev/meak/context/HtmlObjects.java`.
- Public examples: `docs/user/` plus tests that cover the same behavior.
