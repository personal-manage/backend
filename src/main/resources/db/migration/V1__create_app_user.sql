CREATE TABLE app_user (
    user_id    varchar(50) NOT NULL,
    nickname   varchar(50) NOT NULL,
    enabled    boolean     NOT NULL DEFAULT true,
    deleted    boolean     NOT NULL DEFAULT false,
    created_by varchar(50) NOT NULL,
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_by varchar(50),
    updated_at timestamptz,
    CONSTRAINT pk_app_user PRIMARY KEY (user_id),
    CONSTRAINT fk_app_user_created_by FOREIGN KEY (created_by) REFERENCES app_user (user_id),
    CONSTRAINT fk_app_user_updated_by FOREIGN KEY (updated_by) REFERENCES app_user (user_id)
);

COMMENT ON TABLE app_user IS '사용자';
COMMENT ON COLUMN app_user.user_id IS '사용자 아이디. 사용자가 직접 정한다';
COMMENT ON COLUMN app_user.nickname IS '닉네임';
COMMENT ON COLUMN app_user.enabled IS '사용여부. false면 잠시 사용 중지';
COMMENT ON COLUMN app_user.deleted IS '삭제여부. true면 사용여부와 관계없이 삭제된 것으로 본다';
COMMENT ON COLUMN app_user.created_by IS '생성자(사용자 아이디). 첫 사용자는 자기 자신';
COMMENT ON COLUMN app_user.created_at IS '생성일시';
COMMENT ON COLUMN app_user.updated_by IS '수정자(사용자 아이디). 수정한 적이 없으면 NULL';
COMMENT ON COLUMN app_user.updated_at IS '수정일시. 수정한 적이 없으면 NULL';
