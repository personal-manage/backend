package personal.daybook;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.core.env.Environment;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

/**
 * TestcontainersConfiguration을 빠뜨린 시험이 로컬·개발용·운영 DB에 붙지 않아야 한다.
 * {@code @ActiveProfiles}는 기본 프로필 local과 합쳐져 local의 차단 주소만 확인하게 되므로 쓰지 않는다.
 */
@SpringJUnitConfig(initializers = ConfigDataApplicationContextInitializer.class)
class TestDatabaseGuardTests {

	@Test
	void testsDoNotKnowRealDatabase(@Autowired Environment environment) {
		assertBlocked(environment);
	}

	@Nested
	@TestPropertySource(properties = "spring.profiles.active=local")
	class WhenLocalProfileIsActive {

		@Test
		void testsDoNotKnowRealDatabase(@Autowired Environment environment) {
			assertThat(environment.getActiveProfiles()).containsExactly("local");
			assertBlocked(environment);
		}

	}

	@Nested
	@TestPropertySource(properties = "spring.profiles.active=dev")
	class WhenDevProfileIsActive {

		@Test
		void testsDoNotKnowRealDatabase(@Autowired Environment environment) {
			assertThat(environment.getActiveProfiles()).containsExactly("dev");
			assertBlocked(environment);
		}

	}

	@Nested
	@TestPropertySource(properties = "spring.profiles.active=prod")
	class WhenProdProfileIsActive {

		@Test
		void testsDoNotKnowRealDatabase(@Autowired Environment environment) {
			assertThat(environment.getActiveProfiles()).containsExactly("prod");
			assertBlocked(environment);
		}

	}

	@Nested
	@TestPropertySource(properties = "spring.profiles.active=unknown")
	class WhenUnknownProfileIsActive {

		@Test
		void testsDoNotKnowRealDatabase(@Autowired Environment environment) {
			assertThat(environment.getActiveProfiles()).containsExactly("unknown");
			assertBlocked(environment);
		}

	}

	private static void assertBlocked(Environment environment) {
		assertThat(environment.getProperty("spring.datasource.url")).contains(".invalid/");
	}

}
