import dev.meak.auth.IDPCredentialService;
import dev.meak.auth.IDPCredentialRepository;
import dev.meak.sql.CrudRepository;

final class IssuerPasswords {
    Class<?>[] api = {IDPCredentialService.class, IDPCredentialRepository.class, CrudRepository.class};
}
