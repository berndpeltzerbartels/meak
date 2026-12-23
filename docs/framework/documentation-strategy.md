# Documentation Strategy

This repository uses three documentation layers.

## User Layer

Files:

- `README.md`
- `docs/user/*`

Audience:

- application developers using MEAK
- people evaluating the framework
- future users who have no forum, blog posts, or external examples available

Rules:

- Organize by public API behavior, not by repository module.
- Prefer copyable Java and HTML examples.
- Every stable public API should eventually have at least one executable example.
- Avoid internal implementation detail unless it changes how a user writes an application.

## Framework Developer Layer

Files:

- module README files
- `docs/framework/*`
- `docs/architecture.md`

Audience:

- maintainers of MEAK itself
- contributors changing internals

Rules:

- Explain module responsibilities, design trade-offs, internal contracts, and extension points.
- It is acceptable for this layer to be module-oriented.
- Link to user docs when a public behavior is affected.

## Agent Layer

Files:

- `AGENTS.md`
- `docs/agent/*`

Audience:

- automated coding agents working in this repository

Rules:

- State where the canonical documentation lives.
- State how examples should be treated.
- Keep instructions concrete and operational.

## Website Policy

The Complete Guide is built in the sibling `meak-web` checkout by `scripts/build-guide.py` from `docs/user`. Select the framework checkout for the release being documented. Run the website checks before publishing. The two chapter indexes, Concepts, tutorials, search, optional web introductions and interactive tools are maintained on the website. Keep published fragments stable.

The root README starts with a short introduction and then holds the complete index: features, chapters, how-tos, the working map, template attributes and tags, annotations, troubleshooting messages and the glossary. Readers search it with one browser search instead of following link chains. The website build checks that every annotation, template symbol, how-to, diagnostic, glossary term and user chapter appears there.

Preferred model:

```text
Markdown documentation in this repository
        |
        +-- GitHub README/docs
        |
        +-- website rendering/importing the same content
```

The website can add navigation, design, examples, and interactive features such as a project wizard. It should not
replace the Markdown knowledge base.

## Example Policy

Documentation examples are part of the public API.

A good example should:

- compile or be close enough to compile with only obvious application-specific services missing
- name files and packages
- include both Java and template code when behavior crosses that boundary
- avoid pseudocode for public API mechanics
- become covered by tests when the API stabilizes

When a documented example cannot yet be tested, mark that as documentation debt rather than silently accepting it.

## Template Documentation Policy

Template documentation must be checked against runtime behavior:

- Use `DomNormalizer.js` to confirm tag and attribute spellings.
- Use `HandlerBuilder.js` to confirm which constructs actually receive behavior.
- Use `ELFunctions.js` to confirm built-in expression-language functions.

The old documentation app is useful for content and reader flow, but runtime files decide the current public surface.
Use [old-docs-coverage.md](old-docs-coverage.md) as the checklist for this comparison so missing chapters do not
resurface as scattered TODOs.
