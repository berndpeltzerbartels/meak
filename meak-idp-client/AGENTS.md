# AGENTS

This module connects MEAK to external OpenID Connect providers.

End-user relevance:
- Users configure `ExternalIDPConfig` for external login providers.
- External login is normalized into local MEAK tokens after callback.

Working rules:
- Fetch provider metadata and keys through the configured provider flow.
- Verify ID tokens before trusting provider identity claims.
- Opaque provider access tokens may not expose roles; examples should not promise roles from providers such as Google
  unless the app maps them through `UserAccountService`.
- The remote provider's access/refresh tokens are not the same as local MEAK access/renew tokens.

Security-sensitive areas:
- Authorization-code exchange.
- Provider key lookup.
- State parameter issuer/redirect handling.
- Role extraction from readable provider access tokens.

Important files:
- `src/main/java/dev/meak/auth/idp/ExternalIDPConfig.java`
- `src/main/java/dev/meak/auth/idp/ExternalIDPServiceImpl.java`
- `src/main/java/dev/meak/auth/idp/ExternalIDPServicesImpl.java`
- `src/main/java/dev/meak/auth/ipdclient/IDPClientImpl.java`
