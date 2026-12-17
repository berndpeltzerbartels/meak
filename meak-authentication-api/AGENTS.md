# AGENTS

This module contains public authentication extension contracts.

End-user relevance:
- `UserAccountService` is for storing, approving, mapping, or enriching accounts after external OpenID Connect login.
- `LocalCredentialService` is the local username/password boundary.
- `AdditionalLoginFactor` lets modules such as TOTP add another local login factor.

Working rules:
- Keep local credential validation separate from account mapping.
- Do not document `UserAccountService` as the password validator.
- External provider profiles can be persisted or enriched here before MEAK issues local tokens.
- Roles returned by user accounts become local MEAK roles; review authorization tests when changing this flow.

Security notes:
- Passwords should enter through `LocalCredentialService`, not `UserAccountService`.
- Additional factors must be verified after the primary local credential check and before local tokens are issued.

Important files:
- `src/main/java/dev/meak/auth/UserAccountService.java`
- `src/main/java/dev/meak/auth/LocalCredentialService.java`
- `src/main/java/dev/meak/auth/AdditionalLoginFactor.java`
