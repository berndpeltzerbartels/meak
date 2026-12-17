package dev.meak.auth.sql;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import dev.meak.sql.Entity;

@Entity("meak_idp_user_credentials")
@Data
@NoArgsConstructor
@AllArgsConstructor
class IDPUserCredentialsRecord {

    private String userId;
    private String passwordHash;
}
