package dev.meak.auth;

import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import dev.meak.UserContext;
import dev.meak.context.AppContext;
import dev.meak.context.Component;
import dev.meak.validation.Validator;
import dev.meak.validation.ValidatorException;

import java.lang.reflect.AnnotatedElement;
import java.util.Collection;


@Component
@RequiredArgsConstructor
class LoginValidator implements Validator<LoginData> {

    private final AppContext appContext;
    private final Collection<AdditionalLoginFactor> additionalLoginFactors;

    @Override
    public void validate(@NonNull LoginData login, @NonNull AnnotatedElement annotatedElement, @NonNull UserContext userContext) throws ValidatorException {
        var credentialService = appContext.getOptionalSingleton(LocalCredentialService.class)
                .orElseThrow(() -> new IllegalStateException("Local credentials are not configured"));
        if (!credentialService.validateCredentials(login.getUsername(), login.getPassword())) {
            throw new ValidatorException();
        }
        for (AdditionalLoginFactor factor : additionalLoginFactors) {
            if (factor.isRequired(login.getUsername()) && !factor.verify(login.getUsername(), login.additionalFactorValue(factor.fieldName()))) {
                throw new ValidatorException();
            }
        }
    }
}
