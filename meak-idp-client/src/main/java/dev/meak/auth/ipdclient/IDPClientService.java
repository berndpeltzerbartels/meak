package dev.meak.auth.ipdclient;

import dev.meak.auth.ApiTokens;
import dev.meak.auth.UserAccountImpl;

public interface IDPClientService {
    String loginFormUrl(String idpId, String redirectUri);

    ApiTokens fetchNewTokens(String idpId, String code, String state);

    ApiTokens fetchRenewedTokens(String idpId, String refreshToken);

    UserAccountImpl fetchUserInfoFromIdp(String idpId, String accessToken);

    UserAccountImpl verifyAndDecodeToken(String idpId, String accessToken);
}
