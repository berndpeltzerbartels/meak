# AGENTS

This module creates and verifies local MEAK JWT tokens.

End-user relevance:
- End users usually interact with this through authentication modules and key-provider configuration.
- Distributed MEAK runtimes must share compatible local token verification keys if they should accept cookies issued by a
  shell runtime.

Security-sensitive flows:
- Token signature verification and supported algorithms.
- `kid` extraction and key lookup.
- Expiry, not-before, issuer, and subject handling.
- Access-token versus renew-token lifetimes.
- Local key provider behavior for in-memory, keystore, and Kubernetes-mounted keys.

Working rules:
- Do not accept unsigned or algorithm-confused JWTs.
- Do not treat decoded JWT payloads as trusted until signature and claims have been verified.
- Avoid logging token contents, key material, or secrets.

Important files:
- `src/main/java/dev/meak/auth/TokenServiceImpl.java`
- `src/main/java/dev/meak/auth/LocalTokenServiceImpl.java`
- `src/main/java/dev/meak/auth/LocalKeyProvider.java`
- `src/main/java/dev/meak/auth/LocalInMemoryKeyProvider.java`
- `src/main/java/dev/meak/auth/LocalJavaKeyStoreKeyProvider.java`
- `src/main/java/dev/meak/auth/LocalKubernetesKeyProvider.java`
