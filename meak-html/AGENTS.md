# AGENTS

This module parses and represents HTML used by XIS template tooling.

End-user relevance:
- Users usually do not depend on this directly, but parser behavior affects template validation and examples.

Working rules:
- XIS templates should remain plain HTML-friendly.
- If parser behavior changes, check template validation and browser runtime normalization together.
- Do not document a tag or attribute as public just because the parser accepts it; confirm runtime support.

Security-sensitive areas:
- HTML parsing edge cases.
- Template text and attribute handling.
- Interaction with dynamic attributes that the browser could request before XIS initializes.

Important files:
- `src/main/java/dev/meak/html/HtmlParser.java`
- `src/main/java/dev/meak/html/document/Element.java`
- `src/main/java/dev/meak/html/validation/TemplateValidationExtension.java`
