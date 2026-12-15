package com.guille.peluqueria;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import com.guille.peluqueria.support.AbstractIntegrationTest;
import com.guille.peluqueria.support.TestDatabase;

/** Checks what the init script and migration V001 must leave in the database. */
class DatabaseSetupIT extends AbstractIntegrationTest {

	@Autowired
	JdbcTemplate jdbc;

	@Test
	@DisplayName("The application connects with the runtime account, not the owner")
	void applicationUsesTheRuntimeAccount() {
		assertThat(jdbc.queryForObject("select current_user", String.class)).isEqualTo(TestDatabase.APP_USER);
	}

	@Test
	@DisplayName("Flyway applied the migrations with the migration account")
	void flywayUsedTheMigrationAccount() throws SQLException {
		// The runtime account has no access to Flyway's bookkeeping table, so ask as the owner.
		List<String> accounts = new ArrayList<>();
		try (Connection owner = DriverManager.getConnection(TestDatabase.jdbcUrl(), TestDatabase.MIGRATION_USER,
				TestDatabase.MIGRATION_PASSWORD); Statement statement = owner.createStatement();
				ResultSet rows = statement
						.executeQuery("select distinct installed_by from flyway_schema_history where success")) {
			while (rows.next()) {
				accounts.add(rows.getString(1));
			}
		}
		assertThat(accounts).containsExactly(TestDatabase.MIGRATION_USER);
	}

	@Test
	@DisplayName("modelo-de-datos 1.1: one schema per module plus the technical 'events' schema")
	void oneSchemaPerModule() {
		List<String> schemas = jdbc.queryForList(
				"select schema_name from information_schema.schemata where schema_name = any(?)", String.class,
				(Object) new String[] { "appointment", "catalog", "barber", "customer", "notification", "security",
						"events" });
		assertThat(schemas).containsExactlyInAnyOrder("appointment", "catalog", "barber", "customer", "notification",
				"security", "events");
	}

	@Test
	@DisplayName("RNF-030: the btree_gist extension needed by the exclusion constraint is installed")
	void btreeGistIsInstalled() {
		Integer count = jdbc.queryForObject("select count(*) from pg_extension where extname = 'btree_gist'",
				Integer.class);
		assertThat(count).isEqualTo(1);
	}

	@Test
	@DisplayName("modelo-de-datos 4.1: the runtime account cannot change the schema")
	void runtimeAccountCannotCreateTables() {
		assertThatThrownBy(() -> jdbc.execute("create table catalog.forbidden (id int)"))
				.rootCause().hasMessageContaining("permission denied");
	}

	@Test
	@DisplayName("modelo-de-datos 4.1: the runtime account can use tables that migrations create later")
	void runtimeAccountCanUseTablesCreatedByMigrations() throws SQLException {
		try (Connection owner = DriverManager.getConnection(TestDatabase.jdbcUrl(), TestDatabase.MIGRATION_USER,
				TestDatabase.MIGRATION_PASSWORD); Statement statement = owner.createStatement()) {
			statement.execute("create table catalog.privilege_probe (id int primary key, label text)");
			try {
				jdbc.update("insert into catalog.privilege_probe values (1, 'a')");
				jdbc.update("update catalog.privilege_probe set label = 'b' where id = 1");
				assertThat(jdbc.queryForObject("select label from catalog.privilege_probe where id = 1", String.class))
						.isEqualTo("b");
				jdbc.update("delete from catalog.privilege_probe where id = 1");
			}
			finally {
				statement.execute("drop table catalog.privilege_probe");
			}
		}
	}

}
