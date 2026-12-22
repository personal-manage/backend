package personal.daybook;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.core.env.Environment;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

/** TestcontainersConfiguration을 빠뜨린 시험이 테스트용·개발용 DB에 붙지 않아야 한다. */
@SpringJUnitConfig(initializers = ConfigDataApplicationContextInitializer.class)
class TestDatabaseGuardTests {

	@Test
	void testsDoNotKnowDevelopmentDatabase(@Autowired Environment environment) {
		assertThat(environment.getProperty("spring.datasource.url")).contains(".invalid/");
	}

	@Nested
	@ActiveProfiles("real")
	class WhenRealProfileIsActive {

		@Test
		void testsDoNotKnowDevelopmentDatabase(@Autowired Environment environment) {
			assertThat(environment.getProperty("spring.datasource.url")).contains(".invalid/");
		}

	}

}
