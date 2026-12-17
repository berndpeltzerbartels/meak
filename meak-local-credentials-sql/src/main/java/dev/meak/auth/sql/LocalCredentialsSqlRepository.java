package dev.meak.auth.sql;

import dev.meak.sql.Repository;
import dev.meak.sql.Param;
import dev.meak.sql.Save;
import dev.meak.sql.Select;

import java.util.Optional;

@Repository
interface LocalCredentialsSqlRepository {

    @Select("select user_id, password_hash from meak_local_credentials where user_id = {userId}")
    Optional<LocalCredentialsRecord> findByUserId(@Param("userId") String userId);

    @Save
    void save(LocalCredentialsRecord record);
}
