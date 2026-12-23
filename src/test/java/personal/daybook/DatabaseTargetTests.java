package personal.daybook;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.core.env.Environment;

/** 옵션을 잊은 실행이 개발용 DB에 마이그레이션을 적용하지 않아야 한다. 비밀번호가 출력되지 않게 비교하지 않는다. */
class DatabaseTargetTests {

	@Test
	void defaultIsLocalDatabase() {
		Environment environment = mainSettings("");

		assertThat(environment.getProperty("spring.datasource.url"))
			.isEqualTo("jdbc:postgresql://127.0.0.1:5434/daybook_local");
		assertThat(environment.getProperty("spring.datasource.username")).isEqualTo("daybook_local");
		assertThat(environment.getProperty("spring.config.import")).isNull();
	}

	@Test
	void realProfileIsDevelopmentDatabase() {
		Environment environment = mainSettings("real");

		assertThat(environment.getProperty("spring.datasource.url"))
			.isEqualTo("jdbc:postgresql://127.0.0.1:5433/daybook");
		assertThat(environment.getProperty("spring.datasource.username")).isEqualTo("daybook");
		assertThat(environment.getProperty("spring.config.import")).isEqualTo("optional:file:.env[.properties]");
	}

	/** classpath:/만 읽어 src/test/resources/config의 차단 설정을 뺀다. 빈 설정이라 DB에는 연결하지 않는다. */
	private static Environment mainSettings(String profile) {
		try (var context = new SpringApplicationBuilder(Object.class).web(WebApplicationType.NONE)
			.run("--spring.config.location=classpath:/", "--spring.profiles.active=" + profile)) {
			return context.getEnvironment();
		}
	}

}
