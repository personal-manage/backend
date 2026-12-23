package personal.daybook;

import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.util.StringUtils;

/** 운영 접속 정보가 빠졌거나 다른 프로필과 섞이면 DB에 연결하기 전에 멈춘다. */
@Configuration(proxyBeanMethods = false)
@Profile("prod")
class ProdDatabaseCheck {

	@Bean
	static BeanFactoryPostProcessor requireProdDatabase(Environment environment) {
		return beanFactory -> {
			String[] profiles = environment.getActiveProfiles();
			if (profiles.length > 1) {
				throw new IllegalStateException("prod 프로필은 다른 프로필과 함께 쓸 수 없습니다: " + String.join(",", profiles));
			}
			List<String> missing = Stream.of("URL", "USERNAME", "PASSWORD")
				.filter(name -> !StringUtils
					.hasText(environment.getProperty("spring.datasource." + name.toLowerCase(Locale.ROOT))))
				.map(name -> "DAYBOOK_DB_" + name)
				.toList();
			if (!missing.isEmpty()) {
				throw new IllegalStateException("prod 프로필에 필요한 환경 변수가 없습니다: " + String.join(", ", missing));
			}
		};
	}

}
