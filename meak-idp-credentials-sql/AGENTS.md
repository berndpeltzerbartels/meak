# AGENTS

This module stores MEAK IDP password and client-secret hashes in SQL.

End-user relevance:
- Users add this with `meak-idp-credentials` when IDP credentials should live in a SQL database.

Working rules:
- Treat user password hashes and client secret hashes as sensitive.
- Keep schema and repository behavior aligned with `IDPCredentialService`.
- Do not merge this responsibility into `IDPService`.

Important files:
- `src/main/java/dev/meak/auth/sql/SqlIDPCredentialRepository.java`
- `src/main/java/dev/meak/auth/sql/IDPCredentialsSchema.java`
- `src/main/java/dev/meak/auth/sql/IDPUserCredentialsRecord.java`
- `src/main/java/dev/meak/auth/sql/IDPClientCredentialsRecord.java`
