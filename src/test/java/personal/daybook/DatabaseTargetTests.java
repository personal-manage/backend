package personal.daybook;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.core.env.Environment;
import org.springframework.core.env.StandardEnvironment;

/** 옵션을 잊거나 잘못 적은 실행이 엉뚱한 DB에 마이그레이션을 적용하지 않아야 한다. 개발용 비밀번호는 출력되지 않게 비교하지 않는다. */
class DatabaseTargetTests {

	private static final String[] PROD_DATABASE = { "--DAYBOOK_DB_URL=jdbc:postgresql://db.invalid/daybook",
			"--DAYBOOK_DB_USERNAME=prod-user", "--DAYBOOK_DB_PASSWORD=prod-password" };

	@Test
	void defaultIsLocalDatabase() {
		Environment environment = mainSettings();

		assertThat(environment.getActiveProfiles()).containsExactly("local");
		assertThat(environment.getProperty("spring.datasource.url"))
			.isEqualTo("jdbc:postgresql://127.0.0.1:5434/daybook_local");
		assertThat(environment.getProperty("spring.datasource.username")).isEqualTo("daybook_local");
		assertThat(environment.getProperty("spring.config.import")).isNull();
	}

	@Test
	void devProfileIsDevelopmentDatabase() {
		Environment environment = mainSettings("--spring.profiles.active=dev");

		assertThat(environment.getActiveProfiles()).containsExactly("dev");
		assertThat(environment.getProperty("spring.datasource.url"))
			.isEqualTo("jdbc:postgresql://127.0.0.1:5433/daybook");
		assertThat(environment.getProperty("spring.datasource.username")).isEqualTo("daybook");
		assertThat(environment.getProperty("spring.config.import")).isEqualTo("optional:file:.env[.properties]");
	}

	@Test
	void prodProfileReadsDatabaseFromEnvironment() {
		Environment environment = mainSettings(with(PROD_DATABASE, "--spring.profiles.active=prod"));

		assertThat(environment.getProperty("spring.datasource.url")).isEqualTo("jdbc:postgresql://db.invalid/daybook");
		assertThat(environment.getProperty("spring.datasource.username")).isEqualTo("prod-user");
		assertThat(environment.getProperty("spring.datasource.password")).isEqualTo("prod-password");
		assertThat(environment.getProperty("spring.config.import")).isNull();
	}

	@Test
	void prodWithoutSettingsNamesEveryMissingVariable() {
		assertThatThrownBy(() -> mainSettings("--spring.profiles.active=prod"))
			.isInstanceOf(IllegalStateException.class)
			.hasMessageEndingWith(": DAYBOOK_DB_URL, DAYBOOK_DB_USERNAME, DAYBOOK_DB_PASSWORD");
	}

	@ParameterizedTest
	@ValueSource(strings = { "DAYBOOK_DB_URL", "DAYBOOK_DB_USERNAME", "DAYBOOK_DB_PASSWORD" })
	void prodWithBlankSettingNamesIt(String name) {
		String[] settings = Stream.of(PROD_DATABASE)
			.map(setting -> setting.startsWith("--" + name + "=") ? "--" + name + "= " : setting)
			.toArray(String[]::new);

		assertThatThrownBy(() -> mainSettings(with(settings, "--spring.profiles.active=prod")))
			.isInstanceOf(IllegalStateException.class)
			.hasMessageEndingWith(": " + name);
	}

	@ParameterizedTest
	@ValueSource(strings = { "prod,local", "dev,prod" })
	void prodWithAnotherProfileIsRejected(String profiles) {
		assertThatThrownBy(() -> mainSettings(with(PROD_DATABASE, "--spring.profiles.active=" + profiles)))
			.isInstanceOf(IllegalStateException.class)
			.hasMessageEndingWith(": " + profiles);
	}

	@Test
	void unknownProfileHasNoDatabase() {
		Environment environment = mainSettings("--spring.profiles.active=real");

		assertThat(environment.getProperty("spring.datasource.url")).isNull();
		assertThat(environment.getProperty("spring.datasource.username")).isNull();
		assertThat(environment.containsProperty("spring.datasource.password")).isFalse();
	}

	/**
	 * classpath:/만 읽어 src/test/resources/config의 차단 설정을 빼고, 실행하는 컴퓨터의 환경 변수도 뺀다. DB에는 연결하지 않는다.
	 */
	private static Environment mainSettings(String... args) {
		var environment = new StandardEnvironment();
		environment.getPropertySources().remove(StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME);
		try (var context = new SpringApplicationBuilder(ProdDatabaseCheck.class).environment(environment)
			.web(WebApplicationType.NONE)
			.run(with(args, "--spring.config.location=classpath:/"))) {
			return context.getEnvironment();
		}
	}

	private static String[] with(String[] args, String extra) {
		return Stream.concat(Stream.of(args), Stream.of(extra)).toArray(String[]::new);
	}

}
