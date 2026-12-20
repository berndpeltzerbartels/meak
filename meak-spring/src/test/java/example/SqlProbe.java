package example;

import dev.meak.sql.Repository;
import dev.meak.sql.Select;

@Repository
public interface SqlProbe {
    @Select("select 42")
    Integer answer();
}
