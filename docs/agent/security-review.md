# Security Review Notes for Agents

This file is a checklist for reviewing MEAK. It is not a vulnerability report by itself.

## Scope

Review dependency CVEs and MEAK-owned risks separately:

- Dependency risk: Gradle dependencies, transitive versions, vulnerable runtime stacks.
- MEAK-owned risk: security mistakes introduced by framework code or examples.

## MEAK-Owned Areas to Inspect

- Authentication callbacks, state parameters, login-code lifetime and single-use behavior.
- Local token creation and verification: algorithm checks, signature verification, issuer, expiry, not-before, key id,
  key rotation, and distributed key-sharing assumptions.
- Cookie settings for access and renew tokens: secure, HTTP-only, same-site, path, expiry, and distributed credentials.
- Redirect handling after login and forbidden flows; avoid open redirects.
- Authorization enforcement for `@Authenticated`, `@Roles`, protected parameters, DTOs, pages, frontlets, modals, and
  actions.
- Browser visibility helpers such as `isUserInRole(...)`; verify they are not treated as authorization.
- Template rendering, dynamic attributes, HTML injection, and early browser requests for raw template expressions.
- Upload handling: request limits, per-file limits, file name/content-type trust, and memory pressure.
- SQL and MongoDB APIs: parameter binding, generated SQL, raw query annotations, transactions, and sensitive SQL logging.
- Distributed runtime behavior: host-list trust, CORS, credentialed XHR/SSE, and token verification across runtimes.
- Error handling and logging: stack traces should be server-visible during development, but tokens/passwords/secrets
  should not be logged.

## Reporting Style

- Lead with findings and concrete file paths.
- Separate confirmed vulnerabilities from hardening ideas.
- Include reproduction steps or a focused test idea when possible.
- Mention dependency scan limitations separately from source-review limitations.
