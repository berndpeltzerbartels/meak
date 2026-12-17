package dev.meak.auth.sql;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import dev.meak.sql.Entity;

@Entity("meak_idp_client_credentials")
@Data
@NoArgsConstructor
@AllArgsConstructor
class IDPClientCredentialsRecord {

    private String clientId;
    private String clientSecretHash;
}
