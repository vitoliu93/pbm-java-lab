SET NAMES utf8mb4;

CREATE TABLE pbm_order.t_order (
    id                BIGINT         NOT NULL AUTO_INCREMENT COMMENT '自增主键',
    order_no          VARCHAR(64)    COLLATE utf8mb4_0900_bin NOT NULL COMMENT '订单号',
    request_id        VARCHAR(64)    COLLATE utf8mb4_0900_bin NOT NULL COMMENT '请求号，防重复下单',
    member_id         BIGINT         NOT NULL COMMENT '会员 ID',
    drug_name         VARCHAR(128)   NOT NULL COMMENT '药品名称',
    quantity          INT            NOT NULL COMMENT '数量',
    unit_price        DECIMAL(12, 2) NOT NULL COMMENT '单价',
    total_amount      DECIMAL(22, 2) NOT NULL COMMENT '总金额',
    status            VARCHAR(16)    NOT NULL COMMENT '订单状态',
    close_reason      VARCHAR(255)   NULL COMMENT '关单原因',
    operator_phone_no VARCHAR(32)    NOT NULL COMMENT '操作人手机号',
    created_at        DATETIME(3)    NOT NULL COMMENT '创建时间',
    updated_at        DATETIME(3)    NOT NULL COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_order_no (order_no),
    UNIQUE KEY uk_request_id (request_id),
    KEY idx_member_id (member_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '订单表';

CREATE TABLE pbm_order.t_order_log (
    id                BIGINT      NOT NULL AUTO_INCREMENT COMMENT '自增主键',
    order_no          VARCHAR(64) COLLATE utf8mb4_0900_bin NOT NULL COMMENT '订单号',
    from_status       VARCHAR(16) NULL COMMENT '变更前状态，新建时为空',
    to_status         VARCHAR(16) NOT NULL COMMENT '变更后状态',
    operator_phone_no VARCHAR(32) NOT NULL COMMENT '操作人手机号',
    created_at        DATETIME(3) NOT NULL COMMENT '创建时间',
    PRIMARY KEY (id),
    KEY idx_order_no (order_no)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '订单状态日志表';

CREATE DATABASE pbm_order_test;
GRANT ALL PRIVILEGES ON pbm_order_test.* TO 'pbm'@'%';
CREATE TABLE pbm_order_test.t_order LIKE pbm_order.t_order;
CREATE TABLE pbm_order_test.t_order_log LIKE pbm_order.t_order_log;
