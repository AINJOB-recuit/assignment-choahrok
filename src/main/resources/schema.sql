-- 상태값은 문자열 대신 SMALLINT 코드로 저장
--   approval_document.status   : 1 진행, 2 보류, 3 승인완료, 4 반려, 5 회수
--   approval_line.result       : 0 대기, 1 승인, 2 반려, 3 보류
--   approval_history.action    : 0 상신, 1 승인, 2 반려, 3 보류, 4 보류해제, 5 회수

CREATE TABLE IF NOT EXISTS employee (
    id   BIGSERIAL   PRIMARY KEY,
    name VARCHAR(50) NOT NULL
);

CREATE TABLE IF NOT EXISTS approval_document (
    id           BIGSERIAL    PRIMARY KEY,
    title        VARCHAR(200) NOT NULL,
    drafter_id   BIGINT       NOT NULL,
    status       SMALLINT     NOT NULL,
    current_step SMALLINT     NOT NULL,
    version      BIGINT       NOT NULL DEFAULT 0,
    created_at   TIMESTAMP    NOT NULL DEFAULT now(),
    updated_at   TIMESTAMP    NOT NULL DEFAULT now(),
    CONSTRAINT fk_document_drafter FOREIGN KEY (drafter_id) REFERENCES employee (id),
    CONSTRAINT ck_document_status  CHECK (status BETWEEN 1 AND 5),
    CONSTRAINT ck_document_step    CHECK (current_step >= 1)
);

CREATE TABLE IF NOT EXISTS approval_line (
    id           BIGSERIAL PRIMARY KEY,
    document_id  BIGINT    NOT NULL,
    step_order   SMALLINT  NOT NULL,
    approver_id  BIGINT    NOT NULL,
    result       SMALLINT  NOT NULL DEFAULT 0,
    processed_at TIMESTAMP,
    CONSTRAINT fk_line_document FOREIGN KEY (document_id) REFERENCES approval_document (id),
    CONSTRAINT fk_line_approver FOREIGN KEY (approver_id) REFERENCES employee (id),
    CONSTRAINT uk_line_step     UNIQUE (document_id, step_order),
    CONSTRAINT ck_line_result   CHECK (result BETWEEN 0 AND 3),
    CONSTRAINT ck_line_step     CHECK (step_order >= 1)
);

CREATE TABLE IF NOT EXISTS approval_history (
    id          BIGSERIAL    PRIMARY KEY,
    document_id BIGINT       NOT NULL,
    step_order  SMALLINT     NOT NULL,
    actor_id    BIGINT       NOT NULL,
    action      SMALLINT     NOT NULL,
    from_status SMALLINT,                     -- 상신 이력은 이전 상태가 없으므로 NULL
    to_status   SMALLINT     NOT NULL,
    comment     VARCHAR(500),
    created_at  TIMESTAMP    NOT NULL DEFAULT now(),
    CONSTRAINT fk_history_document FOREIGN KEY (document_id) REFERENCES approval_document (id),
    CONSTRAINT fk_history_actor    FOREIGN KEY (actor_id)    REFERENCES employee (id),
    CONSTRAINT ck_history_action   CHECK (action BETWEEN 0 AND 5),
    CONSTRAINT ck_history_from     CHECK (from_status BETWEEN 1 AND 5),
    CONSTRAINT ck_history_to       CHECK (to_status BETWEEN 1 AND 5)
);

-- 문서별 처리 이력을 시간순으로 조회
CREATE INDEX IF NOT EXISTS idx_history_document ON approval_history (document_id, created_at);
