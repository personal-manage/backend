package personal.daybook;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Transactional;

/** 거부 시험은 제약 이름까지 본다. 테이블이 없어서 난 오류를 통과로 세지 않기 위해서다. */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
class SchemaMigrationTests {

	@Autowired
	private JdbcClient jdbc;

	@Test
	void migrationsAreAppliedInOrder() {
		assertThat(strings("SELECT version || ' ' || success FROM flyway_schema_history ORDER BY installed_rank"))
			.containsExactly("1 true", "2 true", "3 true");
	}

	@Test
	void columnsMatchDesign() {
		assertThat(strings("""
				SELECT concat_ws(' ', c.relname, a.attname, format_type(a.atttypid, a.atttypmod),
				       CASE WHEN a.attnotnull THEN 'NOT NULL' ELSE 'NULL' END,
				       CASE a.attidentity WHEN 'a' THEN 'IDENTITY' END,
				       CASE a.attgenerated WHEN 's' THEN 'STORED' WHEN 'v' THEN 'VIRTUAL' END,
				       pg_get_expr(d.adbin, d.adrelid))
				FROM pg_class c
				JOIN pg_attribute a ON a.attrelid = c.oid AND a.attnum > 0 AND NOT a.attisdropped
				LEFT JOIN pg_attrdef d ON d.adrelid = c.oid AND d.adnum = a.attnum
				WHERE c.relnamespace = 'public'::regnamespace AND c.relkind = 'r' AND c.relname <> 'flyway_schema_history'
				"""))
			.containsExactlyInAnyOrder(
					"app_user user_id character varying(50) NOT NULL",
					"app_user nickname character varying(50) NOT NULL",
					"app_user enabled boolean NOT NULL true",
					"app_user deleted boolean NOT NULL false",
					"app_user created_by character varying(50) NOT NULL",
					"app_user created_at timestamp with time zone NOT NULL now()",
					"app_user updated_by character varying(50) NULL",
					"app_user updated_at timestamp with time zone NULL",
					"common_code group_code character varying(50) NOT NULL",
					"common_code group_name character varying(100) NOT NULL",
					"common_code code character varying(50) NOT NULL",
					"common_code code_name character varying(100) NOT NULL",
					"common_code description character varying(500) NULL",
					"common_code enabled boolean NOT NULL true",
					"common_code deleted boolean NOT NULL false",
					"common_code created_by character varying(50) NOT NULL",
					"common_code created_at timestamp with time zone NOT NULL now()",
					"common_code updated_by character varying(50) NULL",
					"common_code updated_at timestamp with time zone NULL",
					"trade_journal journal_id bigint NOT NULL IDENTITY",
					"trade_journal title character varying(200) NOT NULL",
					"trade_journal content text NULL",
					"trade_journal stock_code character varying(20) NOT NULL",
					"trade_journal bought_at timestamp with time zone NOT NULL",
					"trade_journal sold_at timestamp with time zone NULL",
					"trade_journal buy_quantity numeric(20,8) NOT NULL",
					"trade_journal realized_pnl numeric(19,4) NULL",
					"trade_journal currency_code character varying(3) NOT NULL",
					"trade_journal holding_days integer NULL STORED (((sold_at AT TIME ZONE 'Asia/Seoul'::text))::date"
							+ " - ((bought_at AT TIME ZONE 'Asia/Seoul'::text))::date)",
					"trade_journal plan_followed boolean NULL",
					"trade_journal mistake_type_codes character varying(50)[] NOT NULL '{}'::character varying[]",
					"trade_journal created_by character varying(50) NOT NULL",
					"trade_journal created_at timestamp with time zone NOT NULL now()",
					"trade_journal updated_by character varying(50) NULL",
					"trade_journal updated_at timestamp with time zone NULL");
	}

	@Test
	void primaryKeysMatchDesign() {
		assertThat(strings("""
				SELECT conname || ' ' || pg_get_constraintdef(oid)
				FROM pg_constraint
				WHERE connamespace = 'public'::regnamespace AND contype = 'p'
				  AND conrelid <> 'flyway_schema_history'::regclass
				"""))
			.containsExactlyInAnyOrder(
					"pk_app_user PRIMARY KEY (user_id)",
					"pk_common_code PRIMARY KEY (group_code, code)",
					"pk_trade_journal PRIMARY KEY (journal_id)");
	}

	@Test
	void everyTableAndColumnHasKoreanComment() {
		// 행이 없으면 검사할 것이 없어 통과하므로 개수도 본다. 테이블 3개와 컬럼 35개다.
		List<String> comments = strings("""
				SELECT c.relname || '.' || coalesce(a.attname, '') || '=' || coalesce(col_description(c.oid, a.attnum), '')
				FROM pg_class c
				JOIN pg_attribute a ON a.attrelid = c.oid AND a.attnum > 0 AND NOT a.attisdropped
				WHERE c.relnamespace = 'public'::regnamespace AND c.relkind = 'r' AND c.relname <> 'flyway_schema_history'
				UNION ALL
				SELECT c.relname || '=' || coalesce(obj_description(c.oid, 'pg_class'), '')
				FROM pg_class c
				WHERE c.relnamespace = 'public'::regnamespace AND c.relkind = 'r' AND c.relname <> 'flyway_schema_history'
				""");
		assertThat(comments).hasSize(38).allSatisfy(comment -> assertThat(comment).containsPattern("=.*[가-힣]"));
	}

	@Test
	void firstUserIsCreatedByItself() {
		insertUser("me", "me");

		assertThat(strings("SELECT created_by FROM app_user WHERE enabled AND NOT deleted")).containsExactly("me");
	}

	@Test
	void duplicateUserIsRejected() {
		insertUser("me", "me");

		assertRejected("pk_app_user", () -> insertUser("me", "me"));
	}

	@Test
	void sameCodeIsAllowedOnlyInAnotherGroup() {
		insertUser("me", "me");
		insertCode("MISTAKE_TYPE", "ETC");
		insertCode("OTHER", "ETC");

		assertRejected("pk_common_code", () -> insertCode("OTHER", "ETC"));
	}

	@ParameterizedTest
	@ValueSource(strings = { "app_user", "common_code", "trade_journal" })
	void createdByMustBeExistingUser(String table) {
		insertOneRowEach();

		assertRejected("fk_" + table + "_created_by", () -> update("UPDATE " + table + " SET created_by = 'ghost'"));
	}

	@ParameterizedTest
	@ValueSource(strings = { "app_user", "common_code", "trade_journal" })
	void updatedByMustBeExistingUser(String table) {
		insertOneRowEach();

		assertRejected("fk_" + table + "_updated_by", () -> update("UPDATE " + table + " SET updated_by = 'ghost'"));
	}

	@Test
	void userWithRecordsCannotBeDeleted() {
		insertUser("me", "me");
		insertUser("writer", "me");
		update("""
				INSERT INTO trade_journal (title, stock_code, bought_at, buy_quantity, currency_code, created_by)
				VALUES ('제목', '005930', now(), 1, 'KRW', 'writer')
				""");

		assertRejected("fk_trade_journal_created_by", () -> update("DELETE FROM app_user WHERE user_id = 'writer'"));
	}

	@Test
	void openTradeCanBeSavedWithoutResults() {
		insertUser("me", "me");
		long first = insertJournal("2026-01-02T09:00+09", null);
		long second = insertJournal("2026-01-02T09:00+09", null);

		assertThat(second).isGreaterThan(first);
		assertThat(jdbc.sql("""
				SELECT count(*) FROM trade_journal
				WHERE num_nulls(content, sold_at, realized_pnl, holding_days, plan_followed, updated_by, updated_at) = 7
				""").query(Long.class).single()).isEqualTo(2);
	}

	@Test
	void journalIdCannotBeAssigned() {
		insertUser("me", "me");

		assertRejected("cannot insert a non-DEFAULT value into column \"journal_id\"", () -> update("""
				INSERT INTO trade_journal (journal_id, title, stock_code, bought_at, buy_quantity, currency_code, created_by)
				VALUES (1, '제목', '005930', now(), 1, 'KRW', 'me')
				"""));
	}

	@ParameterizedTest
	@ValueSource(strings = { "stock_code", "bought_at", "buy_quantity", "currency_code", "mistake_type_codes" })
	void requiredJournalColumnCannotBeEmpty(String column) {
		insertOneRowEach();

		assertRejected("null value in column \"" + column + "\"",
				() -> update("UPDATE trade_journal SET " + column + " = NULL"));
	}

	@ParameterizedTest
	@ValueSource(strings = { "-1234567.8912", "0", "0.0001", "999999999999999.9999" })
	void realizedPnlKeepsExactAmount(String amount) {
		insertOneRowEach();
		jdbc.sql("UPDATE trade_journal SET realized_pnl = ?").param(new BigDecimal(amount)).update();

		assertThat(jdbc.sql("SELECT realized_pnl FROM trade_journal").query(BigDecimal.class).single())
			.isEqualByComparingTo(amount);
	}

	@Test
	void foreignCurrencyIsAllowed() {
		insertOneRowEach();

		assertThat(update("UPDATE trade_journal SET currency_code = 'USD'")).isEqualTo(1);
	}

	@ParameterizedTest
	@ValueSource(strings = { "krw", "KR", "" })
	void malformedCurrencyIsRejected(String currency) {
		insertOneRowEach();

		assertRejected("ck_trade_journal_currency_code",
				() -> jdbc.sql("UPDATE trade_journal SET currency_code = ?").param(currency).update());
	}

	@ParameterizedTest
	@ValueSource(strings = { "10", "0.00000001", "0.12345678", "999999999999.99999999" })
	void buyQuantityKeepsExactAmount(String quantity) {
		insertOneRowEach();
		jdbc.sql("UPDATE trade_journal SET buy_quantity = ?").param(new BigDecimal(quantity)).update();

		assertThat(jdbc.sql("SELECT buy_quantity FROM trade_journal").query(BigDecimal.class).single())
			.isEqualByComparingTo(quantity);
	}

	@ParameterizedTest
	@ValueSource(strings = { "0", "-1", "-0.00000001" })
	void buyQuantityMustBePositive(String quantity) {
		insertOneRowEach();

		assertRejected("ck_trade_journal_buy_quantity",
				() -> jdbc.sql("UPDATE trade_journal SET buy_quantity = ?").param(new BigDecimal(quantity)).update());
	}

	@ParameterizedTest
	@CsvSource({
			// 당일 매매
			"2026-01-02T09:00+09, 2026-01-02T15:30+09, 0",
			// 같은 시각
			"2026-01-02T09:00+09, 2026-01-02T09:00+09, 0",
			// UTC로는 날짜가 다르지만 한국에서는 같은 날
			"2026-01-02T08:00+09, 2026-01-02T10:00+09, 0",
			// 한국 자정을 넘김
			"2026-01-02T23:59+09, 2026-01-03T00:00+09, 1",
			// 미국 장의 당일 매매도 한국 자정을 넘기면 1일이다. 설계 문서의 '보유기간의 한계'
			"2026-01-02T09:30-05, 2026-01-02T11:00-05, 1",
			"2026-01-30T15:00+09, 2026-02-02T09:00+09, 3",
			"2028-02-28T15:00+09, 2028-03-01T09:00+09, 2" })
	void holdingDaysAreCountedInKoreanDates(String boughtAt, String soldAt, int expected) {
		insertUser("me", "me");
		insertJournal(boughtAt, soldAt);

		assertThat(holdingDays()).isEqualTo(expected);
	}

	@ParameterizedTest
	@ValueSource(strings = { "UTC", "Asia/Seoul", "America/New_York", "Pacific/Kiritimati" })
	void holdingDaysDoNotDependOnSessionTimeZone(String timeZone) {
		insertUser("me", "me");
		update("SET LOCAL TIME ZONE '" + timeZone + "'");
		insertJournal("2026-01-02T08:00+09", "2026-01-02T23:59+09");
		assertThat(holdingDays()).isZero();

		update("UPDATE trade_journal SET sold_at = '2026-01-03T00:00+09'");
		assertThat(holdingDays()).isEqualTo(1);
	}

	@Test
	void holdingDaysFollowDateChanges() {
		insertUser("me", "me");
		insertJournal("2026-01-02T09:00+09", "2026-01-05T09:00+09");
		update("UPDATE trade_journal SET sold_at = '2026-01-12T09:00+09'");
		assertThat(holdingDays()).isEqualTo(10);

		update("UPDATE trade_journal SET sold_at = NULL");
		assertThat(holdingDays()).isNull();
	}

	@Test
	void holdingDaysCannotBeWritten() {
		insertOneRowEach();

		assertRejected("column \"holding_days\" can only be updated to DEFAULT",
				() -> update("UPDATE trade_journal SET holding_days = 5"));
	}

	@Test
	void soldAtBeforeBoughtAtIsRejected() {
		insertUser("me", "me");

		assertRejected("ck_trade_journal_sold_at",
				() -> insertJournal("2026-01-02T09:00:01+09", "2026-01-02T09:00:00+09"));
	}

	@Test
	void journalCanHaveSeveralMistakes() {
		insertOneRowEach();
		insertJournal("2026-01-02T09:00+09", null);
		update("""
				UPDATE trade_journal SET mistake_type_codes = '{CHASING,NO_STOP_LOSS}'
				WHERE journal_id = (SELECT min(journal_id) FROM trade_journal)
				""");

		assertThat(strings("SELECT unnest(mistake_type_codes) FROM trade_journal"))
			.containsExactly("CHASING", "NO_STOP_LOSS");
		assertThat(strings("SELECT title FROM trade_journal WHERE 'NO_STOP_LOSS' = ANY (mistake_type_codes)")).hasSize(1);
	}

	@Test
	void journalWithoutMistakesHasEmptyArray() {
		insertOneRowEach();

		assertThat(strings("SELECT mistake_type_codes::text FROM trade_journal")).containsExactly("{}");
	}

	@ParameterizedTest
	@ValueSource(strings = { "{NULL}", "{CHASING,NULL}" })
	void mistakesCannotContainNull(String codes) {
		insertOneRowEach();

		assertRejected("ck_trade_journal_mistake_type_codes",
				() -> update("UPDATE trade_journal SET mistake_type_codes = '" + codes + "'"));
	}

	private void insertOneRowEach() {
		insertUser("me", "me");
		insertCode("OTHER", "ETC");
		insertJournal("2026-01-02T09:00+09", null);
	}

	private void insertUser(String userId, String createdBy) {
		jdbc.sql("INSERT INTO app_user (user_id, nickname, created_by) VALUES (?, '별명', ?)")
			.params(userId, createdBy)
			.update();
	}

	private void insertCode(String groupCode, String code) {
		jdbc.sql("""
				INSERT INTO common_code (group_code, group_name, code, code_name, created_by)
				VALUES (?, '그룹', ?, '코드', 'me')
				""").params(groupCode, code).update();
	}

	private long insertJournal(String boughtAt, String soldAt) {
		return jdbc.sql("""
				INSERT INTO trade_journal (title, stock_code, bought_at, sold_at, buy_quantity, currency_code, created_by)
				VALUES ('제목', '005930', ?::timestamptz, ?::timestamptz, 10, 'KRW', 'me')
				RETURNING journal_id
				""").params(boughtAt, soldAt).query(Long.class).single();
	}

	private Integer holdingDays() {
		return jdbc.sql("SELECT holding_days FROM trade_journal")
			.query((row, number) -> row.getObject(1, Integer.class))
			.list()
			.getFirst();
	}

	private List<String> strings(String sql) {
		return jdbc.sql(sql).query(String.class).list();
	}

	private int update(String sql) {
		return jdbc.sql(sql).update();
	}

	private static void assertRejected(String reason, Runnable action) {
		assertThatThrownBy(action::run).rootCause().hasMessageContaining(reason);
	}

}
