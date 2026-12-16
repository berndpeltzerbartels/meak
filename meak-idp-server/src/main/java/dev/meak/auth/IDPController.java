package dev.meak.auth;

import lombok.RequiredArgsConstructor;
import dev.meak.http.*;

import java.util.Collection;

@Controller
@RequiredArgsConstructor
class IDPController {

    private final IDPAuthenticationService idpAuthenticationService;

    @Get("/.well-known/openid-configuration")
    @Produces(ContentType.JSON_UTF8)
    ResponseEntity<IDPWellKnownOpenIdConfig> getOpenIdConfig() {
        return ResponseEntity.ok(idpAuthenticationService.getOpenIdConfigJson());
    }

    @Get("/.well-known/jwks.json")
    @Produces(ContentType.JSON_UTF8)
    ResponseEntity<Collection<JsonWebKey>> getPublicJsonWebKey() {
        return ResponseEntity.ok(idpAuthenticationService.getPublicJsonWebKeys());
    }

    @Post("/meak/idp/tokens")
    ResponseEntity<IDPTokenResponse> fetchNewTokens(@RequestBody(BodyType.FORM_URLENCODED) IDPTokenRequest request) throws AuthenticationException {
        try {
            IDPTokenResponse response = idpAuthenticationService.provideTokens(request);
            return ResponseEntity.ok(response);
        } catch (AuthenticationException e) {
            return ResponseEntity.status(401);
        }
    }


}
