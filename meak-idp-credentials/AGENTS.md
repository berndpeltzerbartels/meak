# AGENTS

This module provides credential handling for MEAK-as-IDP users and clients.

End-user relevance:
- Users add this when `meak-idp-server` should validate IDP user passwords or client secrets with the default
  Password4j/Argon2id implementation.
- SQL persistence is provided separately by `meak-idp-credentials-sql`.

Security rules:
- Keep IDP user passwords and OAuth client secrets separate from `IDPService`.
- Store hashes only.
- Preserve rehash/upgrade behavior.

Important files:
- `src/main/java/dev/meak/auth/Password4jIDPCredentialService.java`
- `src/main/java/dev/meak/auth/IDPCredentialService.java`
- `src/main/java/dev/meak/auth/IDPCredentialRepository.java`
