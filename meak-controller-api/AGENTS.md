# AGENTS

This module is the main public Java API for MEAK applications.

End-user relevance:
- Users write pages, frontlets, modals, actions, forms, routers, uploads, and security declarations with these types.
- Treat the Javadoc here as an important source for examples; do not invent syntax when an annotation already documents
  the intended usage.
- Public examples should use `frontlet`, not `widget`.

Example guidance:
- Use `@Page`, `@Frontlet`, `@Modal`, `@Action`, `@FormData`, `@ModelData`, `@SharedValue`, response types, and template
  parameters before raw HTTP or custom browser code.
- Use `@ActionParameter` for values submitted by action elements and drag/drop actions.
- Use `@PathVariable` and `@QueryParameter` for URL data.
- Use `@FrontletParameter` and `@ModalParameter` for values that belong to a concrete frontlet or modal instance.
- Use `@Authenticated` for login-required access without named roles; use `@Roles` for named roles.
- `@Authenticated` and `@Roles` protect server-side controllers/actions/parameters/DTOs. Browser visibility helpers do
  not replace server-side annotations.

Security-sensitive API:
- `@OwnedBy` and `OwnershipGuard` are authorization-related; changes should include tests for bypass and denial cases.
- `@Upload`, `UploadedFile`, and `UploadConfiguration` define upload limits and file data exposure.
- Client-side stores (`@LocalStorage`, `@SessionStorage`, `@ClientState`) are convenience state, not trusted authority.

Important files:
- `src/main/java/dev/meak/Page.java`
- `src/main/java/dev/meak/Frontlet.java`
- `src/main/java/dev/meak/Modal.java`
- `src/main/java/dev/meak/Action.java`
- `src/main/java/dev/meak/FormData.java`
- `src/main/java/dev/meak/Authenticated.java`
- `src/main/java/dev/meak/Roles.java`
- `src/main/java/dev/meak/Upload.java`
