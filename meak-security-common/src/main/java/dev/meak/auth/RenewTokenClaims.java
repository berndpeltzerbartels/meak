package dev.meak.auth;

import com.google.gson.annotations.SerializedName;
import lombok.Setter;


@Setter
public class RenewTokenClaims extends TokenClaims {
    @SerializedName("token_use")
    private String tokenUse;

    public boolean isLocalRefresh() {
        return "refresh".equals(tokenUse);
    }

    @SerializedName("jti")
    private String jwtId;


}
