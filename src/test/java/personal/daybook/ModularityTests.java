package personal.daybook;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

class ModularityTests {

	private final ApplicationModules modules = ApplicationModules.of(DaybookApplication.class);

	@Test
	void domainsAreStockLedgerAndSchedule() {
		assertThat(modules.stream().map(module -> module.getIdentifier().toString()))
			.containsExactlyInAnyOrder("stock", "ledger", "schedule");
	}

	@Test
	void domainsRespectBoundaries() {
		modules.verify();
	}

}
