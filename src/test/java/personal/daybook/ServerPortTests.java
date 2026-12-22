package personal.daybook;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.core.env.Environment;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

/** 8080은 다른 프로젝트가 쓴다. */
@SpringJUnitConfig(initializers = ConfigDataApplicationContextInitializer.class)
class ServerPortTests {

	@Test
	void defaultPortIs8081(@Autowired Environment environment) {
		assertThat(environment.getProperty("server.port")).isEqualTo("8081");
	}

}
