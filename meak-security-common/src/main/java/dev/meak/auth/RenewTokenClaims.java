package dev.meak.auth;

import com.google.gson.annotations.SerializedName;
import lombok.Setter;


@Setter
public class RenewTokenClaims extends TokenClaims {
    @SerializedName("jti")
    private String jwtId;


}
