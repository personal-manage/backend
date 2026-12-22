CREATE TABLE common_code (
    group_code  varchar(50)  NOT NULL,
    group_name  varchar(100) NOT NULL,
    code        varchar(50)  NOT NULL,
    code_name   varchar(100) NOT NULL,
    description varchar(500),
    enabled     boolean      NOT NULL DEFAULT true,
    deleted     boolean      NOT NULL DEFAULT false,
    created_by  varchar(50)  NOT NULL,
    created_at  timestamptz  NOT NULL DEFAULT now(),
    updated_by  varchar(50),
    updated_at  timestamptz,
    CONSTRAINT pk_common_code PRIMARY KEY (group_code, code),
    CONSTRAINT fk_common_code_created_by FOREIGN KEY (created_by) REFERENCES app_user (user_id),
    CONSTRAINT fk_common_code_updated_by FOREIGN KEY (updated_by) REFERENCES app_user (user_id)
);

COMMENT ON TABLE common_code IS '공통 코드';
COMMENT ON COLUMN common_code.group_code IS '그룹코드. 매매 실수유형은 MISTAKE_TYPE';
COMMENT ON COLUMN common_code.group_name IS '그룹코드명. 같은 그룹의 모든 행에 같은 이름을 적는다';
COMMENT ON COLUMN common_code.code IS '코드';
COMMENT ON COLUMN common_code.code_name IS '코드명';
COMMENT ON COLUMN common_code.description IS '설명';
COMMENT ON COLUMN common_code.enabled IS '사용여부. false면 잠시 사용 중지';
COMMENT ON COLUMN common_code.deleted IS '삭제여부. true면 사용여부와 관계없이 삭제된 것으로 본다';
COMMENT ON COLUMN common_code.created_by IS '생성자(사용자 아이디)';
COMMENT ON COLUMN common_code.created_at IS '생성일시';
COMMENT ON COLUMN common_code.updated_by IS '수정자(사용자 아이디). 수정한 적이 없으면 NULL';
COMMENT ON COLUMN common_code.updated_at IS '수정일시. 수정한 적이 없으면 NULL';
