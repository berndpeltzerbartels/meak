package dev.meak.sql;

import dev.meak.context.Component;
import dev.meak.context.ReadinessCheck;
import lombok.RequiredArgsConstructor;
import java.sql.SQLException;

@Component
@RequiredArgsConstructor
class SqlReadinessCheck implements ReadinessCheck {
    private final DataSourceProvider provider;

    @Override
    public boolean ready() throws SQLException {
        try (var connection = provider.dataSource().getConnection()) {
            return connection.isValid(2);
        }
    }
}
