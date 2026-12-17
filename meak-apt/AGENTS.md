# AGENTS

This module contains annotation processors that validate MEAK applications and generate helper code.

End-user relevance:
- Users experience this through compile-time validation, generated runners, and generated tests.
- For MEAK Boot, applications need exactly one `@MeakBootApplication` so the generated runner can delegate correctly.

Working rules:
- Do not relax validation just to make generated examples compile; fix the example or the public API usage.
- Template validation should reflect the actual runtime parser and JavaScript handlers.
- When documentation shows copyable examples, prefer having processor or integration coverage for the same syntax.

Important files:
- `src/main/java/dev/meak/processor/MeakBootRunnerProcessor.java`
- `src/main/java/dev/meak/processor/MeakTemplateProcessor.java`
- `src/main/java/dev/meak/processor/MeakValidateProcessor.java`
- `src/main/java/dev/meak/processor/MeakTemplateValidator.java`
