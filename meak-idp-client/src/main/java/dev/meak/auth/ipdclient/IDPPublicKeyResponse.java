package dev.meak.auth.ipdclient;

import lombok.Data;
import lombok.NoArgsConstructor;
import dev.meak.auth.JsonWebKey;

import java.util.Collection;

@Data
@NoArgsConstructor
public class IDPPublicKeyResponse {

    private Collection<JsonWebKey> keys;

}

