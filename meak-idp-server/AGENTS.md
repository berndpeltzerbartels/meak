# AGENTS

This module implements MEAK as an OpenID Connect-like IDP server.

End-user relevance:
- Users add this module when MEAK itself should be the identity provider.
- User passwords and client secrets belong to `IDPCredentialService`, not `IDPService`.

Working rules:
- Keep identity data (`IDPService`) separate from credential verification/storage (`IDPCredentialService`).
- Validate redirect URIs and client identity before issuing codes or tokens.
- Treat authorization codes as short-lived and single-use.

Security-sensitive areas:
- Client authentication.
- User login and credential validation.
- Authorization-code issuance and token exchange.
- Public key/JWK exposure.

Important files:
- `src/main/java/dev/meak/auth/IDPController.java`
- `src/main/java/dev/meak/auth/IDPAuthenticationServiceImpl.java`
- `src/main/java/dev/meak/auth/IDPLoginController.java`
- `src/main/java/dev/meak/auth/IDPCodeStore.java`
- `src/main/java/dev/meak/auth/IDPConfig.java`
- `src/main/java/dev/meak/auth/IDPService.java`
