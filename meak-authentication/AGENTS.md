# AGENTS

This module implements MEAK application login flows.

End-user relevance:
- Users normally add this module for authentication behavior, then optionally add local credentials, external IDP, TOTP,
  or account persistence modules.
- User-facing docs should describe login as normalized into local MEAK tokens after callback.

Security-sensitive flows:
- Login callback state verification.
- Local login code creation, expiry, and consumption.
- Redirect URL validation after login.
- Cookie creation for access and renew tokens.
- Role extraction from external access tokens when no custom `UserAccountService` is present.
- Mapping through `UserAccountService` before local tokens are issued.

Working rules:
- Do not mix up external provider tokens with local MEAK tokens.
- A single external IDP may redirect directly only when no local credential service is present.
- Keep server-side authorization failures distinct from browser-visible login flow.

Important files:
- `src/main/java/dev/meak/auth/AuthenticationController.java`
- `src/main/java/dev/meak/auth/LoginFormController.java`
- `src/main/java/dev/meak/auth/LoginValidator.java`
- `src/main/java/dev/meak/auth/AccessForbiddenExceptionHandler.java`
- `src/main/java/dev/meak/auth/CodeStore.java`
- `src/main/java/dev/meak/server/UserSecurityServiceImpl.java`
