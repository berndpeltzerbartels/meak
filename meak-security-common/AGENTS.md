# AGENTS

This module holds shared security models, exceptions, and authorization helpers.

End-user relevance:
- Mostly internal/transitive, but it defines behavior visible through authentication and authorization.
- Public docs should usually mention `@Authenticated`, `@Roles`, and user-facing auth modules instead of this module.

Security-sensitive areas:
- `SecurityUtil` random values.
- `StateParameter` encoding/verification.
- `RoleRequirement` and `UserSecurityService` decisions.
- Exception handlers that decide login, forbidden, and invalid-state responses.

Working rules:
- Keep invalid/expired token and invalid-state failures explicit.
- Be careful not to turn authentication failures into broad catch-all runtime handling that hides backend errors.
- Do not leak secrets or token bodies in exception messages.

Important files:
- `src/main/java/dev/meak/auth/StateParameter.java`
- `src/main/java/dev/meak/auth/token/UserSecurityService.java`
- `src/main/java/dev/meak/security/RoleRequirement.java`
- `src/main/java/dev/meak/security/SecurityUtil.java`
