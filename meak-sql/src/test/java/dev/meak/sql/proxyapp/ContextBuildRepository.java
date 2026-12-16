package dev.meak.sql.proxyapp;

import dev.meak.sql.Param;
import dev.meak.sql.Repository;
import dev.meak.sql.Select;

@Repository
public interface ContextBuildRepository {

    @Select("select first_name from people where id = {id}")
    String nameById(@Param("id") long id);
}
