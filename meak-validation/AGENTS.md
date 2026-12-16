# AGENTS

This module contains public validation annotations and validator infrastructure.

End-user relevance:
- Users apply validation annotations to form objects and DTOs.
- Validation examples should stay close to real `@FormData` and action flows.

Working rules:
- Validation failures should remain user-facing form feedback where appropriate.
- Do not use validation as a substitute for authentication or authorization.
- Keep message-key behavior consistent with user documentation and generated examples.

Important files:
- `src/main/java/dev/meak/validation/Validate.java`
- `src/main/java/dev/meak/validation/Validator.java`
- `src/main/java/dev/meak/validation/ValidationPostProcessor.java`
