# AGENTS

This module stores local user password hashes in SQL.

End-user relevance:
- Users add this with `meak-local-credentials` when password hashes should live in a SQL database.

Working rules:
- Keep this as storage for password hashes, not profile/account mapping.
- Schema changes affect real applications; cover migration or DDL behavior with tests.
- Do not log password hashes in normal operation.

Important files:
- `src/main/java/dev/meak/auth/sql/SqlLocalCredentialRepository.java`
- `src/main/java/dev/meak/auth/sql/LocalCredentialsSchema.java`
- `src/main/java/dev/meak/auth/sql/LocalCredentialsRecord.java`
