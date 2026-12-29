package com.pulseops.database;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.HashSet;
import java.util.Set;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@Testcontainers(disabledWithoutDocker = true)
class MySqlMigrationIntegrationTests {

    @Container
    private static final MySQLContainer<?> MYSQL = new MySQLContainer<>("mysql:8.4")
        .withDatabaseName("pulseops")
        .withUsername("pulseops")
        .withPassword("pulseops-test-password");

    @Test
    void appliesCoreMigrationToMySql84() throws Exception {
        Flyway flyway = Flyway.configure()
            .dataSource(MYSQL.getJdbcUrl(), MYSQL.getUsername(), MYSQL.getPassword())
            .locations("classpath:db/migration")
            .load();

        assertThat(flyway.migrate().migrationsExecuted).isEqualTo(1);
        flyway.validate();

        try (Connection connection = DriverManager.getConnection(
                MYSQL.getJdbcUrl(),
                MYSQL.getUsername(),
                MYSQL.getPassword()
            )) {
            assertThat(queryValues(connection, """
                SELECT table_name
                FROM information_schema.tables
                WHERE table_schema = DATABASE()
                """))
                .contains("workspace_settings", "users", "refresh_tokens", "flyway_schema_history");

            assertThat(queryValues(connection, """
                SELECT column_name
                FROM information_schema.columns
                WHERE table_schema = DATABASE() AND table_name = 'users'
                """))
                .contains("id", "email", "password_hash", "role", "status");

            assertThat(queryValues(connection, """
                SELECT constraint_name
                FROM information_schema.table_constraints
                WHERE constraint_schema = DATABASE() AND table_name = 'users'
                """))
                .contains("uk_users_email", "chk_users_role", "chk_users_status");

            assertThat(queryValues(connection, """
                SELECT constraint_name
                FROM information_schema.table_constraints
                WHERE constraint_schema = DATABASE() AND table_name = 'refresh_tokens'
                """))
                .contains("uk_refresh_tokens_hash", "fk_refresh_tokens_user");

            assertThat(queryValues(connection, """
                SELECT index_name
                FROM information_schema.statistics
                WHERE table_schema = DATABASE() AND table_name = 'refresh_tokens'
                """))
                .contains("idx_refresh_tokens_user_id", "idx_refresh_tokens_expires_at");

            try (Statement statement = connection.createStatement();
                ResultSet resultSet = statement.executeQuery(
                    "SELECT COUNT(*) FROM workspace_settings WHERE singleton_lock = 1 AND setup_completed = FALSE"
                )) {
                assertThat(resultSet.next()).isTrue();
                assertThat(resultSet.getInt(1)).isEqualTo(1);
            }
        }
    }

    private Set<String> queryValues(Connection connection, String sql) throws Exception {
        Set<String> values = new HashSet<>();
        try (Statement statement = connection.createStatement();
            ResultSet resultSet = statement.executeQuery(sql)) {
            while (resultSet.next()) {
                values.add(resultSet.getString(1));
            }
        }
        return values;
    }
}
