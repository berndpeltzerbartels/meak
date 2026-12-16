package dev.meak.context;

import dev.meak.auth.UserAccount;
import dev.meak.auth.UserAccountImpl;
import dev.meak.auth.UserAccountService;

import java.util.*;


class TestUserAccountService implements UserAccountService<UserAccount> {

    private final Collection<UserAccount> userAccounts = new HashSet<>();

    @Override
    public Optional<UserAccount> getUserAccount(String userId) {
        return userAccounts.stream()
                .filter(userAccount -> userAccount.getUserId().equals(userId))
                .findFirst();
    }

    public void saveUserAccount(UserAccount userAccount) {
        getUserAccount(userAccount.getUserId()).map(UserAccountImpl.class::cast).ifPresentOrElse(
                existingUserAccount -> existingUserAccount.setRoles(userAccount.getRoles()),
                () -> userAccounts.add(userAccount)
        );
    }
}
