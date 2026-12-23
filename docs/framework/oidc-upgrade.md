# Upgrading OIDC and rotating signing keys

Use this procedure when upgrading from MEAK 0.5.1 to 0.6.0. Applications using only local passwords can skip the OIDC steps.

## Upgrade order

1. Upgrade the MEAK identity provider first. Its login action reads `client_id` and `nonce` from the authorization URL. Keep those query parameters when customizing the login page. The default provider associates the single-use authorization code with the client, callback URL and nonce. A custom `IDPAuthenticationService.login` must accept the client ID and nonce after the login object and enforce the same checks.
2. Check each client registration. Set `getIdpServerUrl()` to the exact issuer in discovery, including any path and trailing slash. Register the callback under `/meak/auth/callback/{idpId}`. Use HTTPS in production. For custom implementations, implement `ExternalIDPService.getClientId()` and `IDPClient.getPublicKey(String kid)`.
3. Upgrade clients. Start a fresh login after the rollout. A callback must match the provider, signed state and ID token. MEAK checks issuer, subject, audience and nonce before account access. The only trusted audience is the configured client, as a string or a one-element array. Additional audiences are rejected even with a matching authorized party. If present, `azp` and `client_id` must each match the client. See [OpenID Connect Core](https://openid.net/specs/openid-connect-core-1_0.html#IDTokenValidation).
4. Test login through the portal and an authenticated action in each remote. Keep login initiation and callback on the same client replica. The default state signature key is process-local. The default IDP code store also lives in one process, so code issuance and redemption need the same IDP instance. Sharing token keys alone does not share these values.

## Rotate keys without interrupting existing sessions

Use a fresh key ID for each key pair. Keep the IDP keys separate from the shared keys of the portal and its remote applications. Renew the HTTPS certificate independently.

1. Choose the active key explicitly. Pass the alias as the fourth argument to `LocalJavaKeyStoreKeyProvider(path, storePassword, keyPassword, activeKeyId)` or as the second argument to `LocalKubernetesKeyProvider(directory, activeKeyId)`. Use the alias as returned by the JKS keystore. With no explicit ID the first private key in lexicographic ID order signs. Custom providers can override `signingKeyId()`.
2. Distribute the new public key to all verifiers while retaining the old signer. A JKS trusted certificate entry or a Kubernetes `<id>.pub` file is sufficient for verification. The Kubernetes provider reads DER X.509 public keys and DER PKCS#8 private keys in `<id>.key`. Restart each replica to load changes. Check that all publish both IDs.
3. Deploy the new private key to signers and select the new active ID. Restart in stages. Retain the old public key. Verify an existing session, a new login and token renewal across replicas.
4. After the last old token has expired, including refresh tokens and clock tolerance, remove its public key and restart again. In an emergency, remove compromised keys promptly and plan for reauthentication.

External JWKS are refreshed on demand after five minutes or on an unknown key ID. One provider can trigger at most one automatic refresh per 30 seconds. A successful response replaces the complete set. During outages, previously cached keys remain usable only until their original expiry. Publish a new key before switching signers and allow a cache interval for the transition.
