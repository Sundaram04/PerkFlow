package com.perkflow;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.flywaydb.core.Flyway;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

@SpringBootTest
class FlywayMigrationIntegrationTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private Flyway flyway;

    @Test
    void appliesVersionedCustomerSchemaAndCreatesExpectedTable() {
        Integer appliedVersionOneCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM flyway_schema_history WHERE version = ? AND success = TRUE",
                Integer.class,
                "1");
        Integer appliedVersionTwoCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM flyway_schema_history WHERE version = ? AND success = TRUE",
                Integer.class,
                "2");
        Integer customersTableCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.tables "
                        + "WHERE table_schema = current_schema() AND table_name = ?",
                Integer.class,
                "customers");

        assertEquals(1, appliedVersionOneCount);
        assertEquals(1, appliedVersionTwoCount);
        assertEquals(0, flyway.info().pending().length);
        assertNotNull(flyway.info().current());
        assertEquals("2", flyway.info().current().getVersion().getVersion());
        assertEquals(1, customersTableCount);
        assertEquals(List.of("id", "name", "email", "version"), jdbcTemplate.queryForList(
                "SELECT column_name FROM information_schema.columns "
                        + "WHERE table_schema = current_schema() AND table_name = ? "
                        + "ORDER BY ordinal_position",
                String.class,
                "customers"));

        assertColumn("id", "bigint", "NO", null, null, "YES", "BY DEFAULT");
        assertColumn("name", "character varying", "NO", 100, null, "NO", null);
        assertColumn("email", "character varying", "NO", 254, null, "NO", null);
        assertColumn("version", "bigint", "NO", null, "0", "NO", null);
        assertConstraint("PRIMARY KEY", "id", null);
        assertConstraint("UNIQUE", "email", "uk_customers_email");
    }

    private void assertColumn(
            String columnName,
            String expectedDataType,
            String expectedNullable,
            Integer expectedLength,
            String expectedDefault,
            String expectedIdentity,
            String expectedIdentityGeneration) {
        Map<String, Object> column = jdbcTemplate.queryForMap(
                "SELECT data_type, is_nullable, character_maximum_length, column_default, is_identity, "
                        + "identity_generation "
                        + "FROM information_schema.columns "
                        + "WHERE table_schema = current_schema() AND table_name = ? AND column_name = ?",
                "customers",
                columnName);

        assertEquals(expectedDataType, column.get("data_type"), columnName + " data type");
        assertEquals(expectedNullable, column.get("is_nullable"), columnName + " nullability");
        if (expectedLength == null) {
            assertNull(column.get("character_maximum_length"), columnName + " should not have a character limit");
        } else {
            assertEquals(expectedLength, ((Number) column.get("character_maximum_length")).intValue(),
                    columnName + " maximum length");
        }
        if (expectedDefault == null) {
            assertNull(column.get("column_default"), columnName + " should not have a default");
        } else {
            assertEquals(expectedDefault, column.get("column_default"), columnName + " default");
        }
        assertEquals(expectedIdentity, column.get("is_identity"), columnName + " identity setting");
        assertEquals(expectedIdentityGeneration, column.get("identity_generation"),
                columnName + " identity generation");
    }

    private void assertConstraint(String type, String columnName, String expectedName) {
        String nameClause = expectedName == null ? "" : "AND tc.constraint_name = ? ";
        String sql = "SELECT COUNT(*) FROM information_schema.table_constraints tc "
                + "JOIN information_schema.key_column_usage kcu "
                + "ON tc.constraint_catalog = kcu.constraint_catalog "
                + "AND tc.constraint_schema = kcu.constraint_schema "
                + "AND tc.constraint_name = kcu.constraint_name "
                + "AND tc.table_name = kcu.table_name "
                + "WHERE tc.constraint_schema = current_schema() AND tc.table_name = ? "
                + "AND tc.constraint_type = ? AND kcu.column_name = ? " + nameClause;

        Integer count = expectedName == null
                ? jdbcTemplate.queryForObject(sql, Integer.class, "customers", type, columnName)
                : jdbcTemplate.queryForObject(sql, Integer.class, "customers", type, columnName, expectedName);

        assertEquals(1, count, type + " constraint on " + columnName);
    }
}
