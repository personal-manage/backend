CREATE TABLE trade_journal (
    journal_id         bigint GENERATED ALWAYS AS IDENTITY,
    title              varchar(200)   NOT NULL,
    content            text,
    stock_code         varchar(20)    NOT NULL,
    bought_at          timestamptz    NOT NULL,
    sold_at            timestamptz,
    buy_quantity       numeric(20, 8) NOT NULL,
    realized_pnl       numeric(19, 4),
    currency_code      varchar(3)     NOT NULL,
    -- 시간대를 고정해야 접속 시간대에 따라 날짜가 달라지지 않는다.
    holding_days       integer GENERATED ALWAYS AS (
        (sold_at AT TIME ZONE 'Asia/Seoul')::date - (bought_at AT TIME ZONE 'Asia/Seoul')::date
    ) STORED,
    plan_followed      boolean,
    mistake_type_codes varchar(50)[]  NOT NULL DEFAULT '{}',
    created_by         varchar(50)    NOT NULL,
    created_at         timestamptz    NOT NULL DEFAULT now(),
    updated_by         varchar(50),
    updated_at         timestamptz,
    CONSTRAINT pk_trade_journal PRIMARY KEY (journal_id),
    CONSTRAINT fk_trade_journal_created_by FOREIGN KEY (created_by) REFERENCES app_user (user_id),
    CONSTRAINT fk_trade_journal_updated_by FOREIGN KEY (updated_by) REFERENCES app_user (user_id),
    CONSTRAINT ck_trade_journal_sold_at CHECK (sold_at >= bought_at),
    CONSTRAINT ck_trade_journal_buy_quantity CHECK (buy_quantity > 0),
    CONSTRAINT ck_trade_journal_currency_code CHECK (currency_code ~ '^[A-Z]{3}$'),
    CONSTRAINT ck_trade_journal_mistake_type_codes CHECK (array_position(mistake_type_codes, NULL) IS NULL)
);

COMMENT ON TABLE trade_journal IS '매매일지';
COMMENT ON COLUMN trade_journal.journal_id IS '일지아이디';
COMMENT ON COLUMN trade_journal.title IS '일지 제목';
COMMENT ON COLUMN trade_journal.content IS '일지 내용';
COMMENT ON COLUMN trade_journal.stock_code IS '종목코드. 국내 종목코드 또는 해외 티커';
COMMENT ON COLUMN trade_journal.bought_at IS '매수일시. 나눠 샀으면 첫 매수 시각';
COMMENT ON COLUMN trade_journal.sold_at IS '매도일시. 나눠 팔았으면 마지막 매도 시각. 보유 중이면 NULL';
COMMENT ON COLUMN trade_journal.buy_quantity IS '매수 수량(주). 나눠 샀으면 합계. 해외 소수점 거래를 위해 소수 8자리까지 저장';
COMMENT ON COLUMN trade_journal.realized_pnl IS '실현손익. currency_code 통화의 누적 금액이며 손실은 음수. 매도한 적이 없으면 NULL';
COMMENT ON COLUMN trade_journal.currency_code IS '실현손익의 통화. ISO 4217 코드(KRW, USD 등)';
COMMENT ON COLUMN trade_journal.holding_days IS '보유기간(일). 한국 날짜 기준 매수일부터 매도일까지의 달력 일수로 자동 계산. 당일 매매는 0, 보유 중이면 NULL';
COMMENT ON COLUMN trade_journal.plan_followed IS '계획 준수 여부. 아직 평가하지 않았으면 NULL';
COMMENT ON COLUMN trade_journal.mistake_type_codes IS '실수유형. 공통 코드 MISTAKE_TYPE 그룹의 코드 목록이며 없으면 빈 배열. 없는 코드와 중복을 DB가 막지 못하므로 앱이 확인한다';
COMMENT ON COLUMN trade_journal.created_by IS '생성자(사용자 아이디). 일지의 주인';
COMMENT ON COLUMN trade_journal.created_at IS '생성일시';
COMMENT ON COLUMN trade_journal.updated_by IS '수정자(사용자 아이디). 수정한 적이 없으면 NULL';
COMMENT ON COLUMN trade_journal.updated_at IS '수정일시. 수정한 적이 없으면 NULL';
