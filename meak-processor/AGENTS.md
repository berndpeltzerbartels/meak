# AGENTS

This module provides shared annotation-processing infrastructure.

End-user relevance:
- Mostly internal infrastructure for processors and generated code.

Working rules:
- Preserve deterministic generated output where possible.
- Processor errors should help users fix their application syntax instead of pointing at framework internals.
- Changes here can affect MEAK Boot runner generation, template validation, and test generation.

Important files:
- `src/main/java/dev/meak/remote/processor/MainProcessor.java`
- `src/main/java/dev/meak/remote/processor/AnnotationProcessor.java`
- `src/main/java/dev/meak/remote/processor/CodeWriter.java`
