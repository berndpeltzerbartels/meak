import dev.meak.auth.LocalCredentialService;
import dev.meak.auth.LocalCredentialRepository;
import dev.meak.auth.UserAccountService;
import dev.meak.sql.CrudRepository;

final class LocalPasswords {
    Class<?>[] api = {LocalCredentialService.class, LocalCredentialRepository.class, UserAccountService.class, CrudRepository.class};
}
