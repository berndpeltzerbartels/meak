package dev.meak.auth.sql;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import dev.meak.sql.Entity;

@Entity("meak_local_credentials")
@Data
@NoArgsConstructor
@AllArgsConstructor
class LocalCredentialsRecord {

    private String userId;
    private String passwordHash;
}
