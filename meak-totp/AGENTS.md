# AGENTS

This module adds TOTP as an additional local login factor.

End-user relevance:
- Users add this when local username/password login should require or support TOTP.
- It integrates through `AdditionalLoginFactor`.

Security rules:
- TOTP secrets are sensitive; do not log or expose them.
- Enrollment, QR-code generation, and verification must stay tied to the correct authenticated/local user flow.
- Verification should tolerate intended time windows only; avoid broad acceptance.

Important files:
- `src/main/java/dev/meak/totp/TOTPLoginFactor.java`
- `src/main/java/dev/meak/totp/TOTPEnrollmentService.java`
- `src/main/java/dev/meak/totp/TOTPProvisioningService.java`
- `src/main/java/dev/meak/totp/TOTPGenerator.java`
- `src/main/java/dev/meak/totp/TOTPSecretEncryption.java`
