package dev.meak.sql;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

// H2 Java aliases return function results but do not implement JDBC OUT parameters.
abstract class SqlProcedureSystemTestSupport extends SqlSystemTestSupport {
    @Test
    void callsStoredProcedureWithOutParameter() {
        assertThat(repository.addFive(7)).isEqualTo(12);
    }
}
