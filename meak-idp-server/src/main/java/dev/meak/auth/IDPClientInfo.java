package dev.meak.auth;

import java.util.Set;

public interface IDPClientInfo {

    String getClientId();

    Set<String> getPermittedRedirectUrls();

}
