import dev.meak.auth.IDPService;
import dev.meak.auth.AccessTokenClaims;
import dev.meak.auth.IDTokenClaims;

final class IdentityProvider {
    Class<?>[] api = {IDPService.class, AccessTokenClaims.class, IDTokenClaims.class};
}
