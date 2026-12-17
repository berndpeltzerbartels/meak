# AGENTS

This module provides the default local username/password credential service.

End-user relevance:
- Users add this when MEAK should offer local username/password login.
- SQL persistence is provided separately by `meak-local-credentials-sql`.

Security rules:
- Store password hashes only, never raw passwords.
- Use Password4j/Argon2id behavior provided here unless replacing credentials with an explicitly different system.
- Keep `needsRehash` behavior working so old hashes can be upgraded after successful login.

Important files:
- `src/main/java/dev/meak/auth/Password4jLocalCredentialService.java`
- `src/main/java/dev/meak/auth/LocalCredentialRepository.java`
- `src/main/java/dev/meak/auth/StoredCredentials.java`
