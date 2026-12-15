package com.guille.peluqueria.support;

import org.springframework.test.context.DynamicPropertyRegistry;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.MountableFile;

/**
 * One PostgreSQL 17 container shared by every integration test of the build (RNF-091).
 * It runs the same init script as the development database, so the two accounts exist and the
 * application connects with the runtime account while Flyway uses the migration account.
 * The passwords only protect a throwaway container that is deleted when the tests end.
 */
public final class TestDatabase {

	public static final String MIGRATION_USER = "peluqueria_migration";
	public static final String MIGRATION_PASSWORD = "migration-test-only";
	public static final String APP_USER = "peluqueria_app";
	public static final String APP_PASSWORD = "app-test-only";

	private static final PostgreSQLContainer CONTAINER = new PostgreSQLContainer("postgres:17")
			.withDatabaseName("postgres")
			.withPassword("admin-test-only")
			.withEnv("DB_MIGRATION_PASSWORD", MIGRATION_PASSWORD)
			.withEnv("DB_APP_PASSWORD", APP_PASSWORD)
			// 0755: executable, so the image runs it as its own process.
			.withCopyFileToContainer(MountableFile.forHostPath("docker/postgres/init/01-roles.sh", 0755),
					"/docker-entrypoint-initdb.d/01-roles.sh");

	static {
		// Started once per JVM and removed by Testcontainers when the JVM ends.
		CONTAINER.start();
	}

	private TestDatabase() {
	}

	public static String jdbcUrl() {
		return "jdbc:postgresql://" + CONTAINER.getHost() + ":" + CONTAINER.getMappedPort(5432) + "/peluqueria";
	}

	/** Points Spring at the container, with the same property names used in application.properties. */
	public static void register(DynamicPropertyRegistry registry) {
		registry.add("spring.datasource.url", TestDatabase::jdbcUrl);
		registry.add("spring.datasource.username", () -> APP_USER);
		registry.add("spring.datasource.password", () -> APP_PASSWORD);
		registry.add("spring.flyway.url", TestDatabase::jdbcUrl);
		registry.add("spring.flyway.user", () -> MIGRATION_USER);
		registry.add("spring.flyway.password", () -> MIGRATION_PASSWORD);
	}

}
