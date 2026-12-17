package dev.meak.auth.sql;

import dev.meak.ddl.Change;
import dev.meak.ddl.ChangeSet;
import dev.meak.ddl.DDL;

@ChangeSet("meak-local-credentials")
class LocalCredentialsSchema {

    @Change("001-create-local-credentials")
    void createLocalCredentials(DDL ddl) {
        var table = ddl.createTableIfNotExists("meak_local_credentials");
        table.addColumn("user_id").varchar(255).notNull().primaryKey();
        table.addColumn("password_hash").text().notNull();
    }
}
