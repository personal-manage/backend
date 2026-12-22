package personal.daybook;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.Connection;
import java.sql.SQLException;

import javax.sql.DataSource;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.testcontainers.postgresql.PostgreSQLContainer;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class DaybookApplicationTests {

	@Test
	void contextLoads() {
	}

	@Test
	void connectsToPostgres18InTestContainer(@Autowired DataSource dataSource, @Autowired PostgreSQLContainer postgres)
			throws SQLException {
		try (Connection connection = dataSource.getConnection()) {
			assertThat(connection.getMetaData().getDatabaseMajorVersion()).isEqualTo(18);
			assertThat(connection.getMetaData().getURL()).isEqualTo(postgres.getJdbcUrl());
		}
	}

}
