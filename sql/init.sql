SET NAMES utf8mb4;

CREATE TABLE pbm_order.t_order (
    id                BIGINT         NOT NULL AUTO_INCREMENT COMMENT '自增主键',
    order_no          VARCHAR(64)    NOT NULL COMMENT '订单号',
    member_id         BIGINT         NOT NULL COMMENT '会员 ID',
    drug_name         VARCHAR(128)   NOT NULL COMMENT '药品名称',
    quantity          INT            NOT NULL COMMENT '数量',
    unit_price        DECIMAL(12, 2) NOT NULL COMMENT '单价',
    total_amount      DECIMAL(22, 2) NOT NULL COMMENT '总金额',
    status            VARCHAR(16)    NOT NULL COMMENT '订单状态',
    operator_phone_no VARCHAR(32)    NOT NULL COMMENT '操作人手机号',
    created_at        DATETIME(3)    NOT NULL COMMENT '创建时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_order_no (order_no)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '订单表';

CREATE DATABASE pbm_order_test;
GRANT ALL PRIVILEGES ON pbm_order_test.* TO 'pbm'@'%';
CREATE TABLE pbm_order_test.t_order LIKE pbm_order.t_order;
