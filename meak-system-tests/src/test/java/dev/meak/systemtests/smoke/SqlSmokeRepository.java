package dev.meak.systemtests.smoke;

import dev.meak.sql.Select;

@SqlSmokeRepositoryProxy
interface SqlSmokeRepository {
    @Select("select 1")
    int one();
}
