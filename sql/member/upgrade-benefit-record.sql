SET NAMES utf8mb4;

CREATE TABLE pbm_member.t_benefit_record (
    id         BIGINT      NOT NULL AUTO_INCREMENT COMMENT '自增主键',
    order_no   VARCHAR(64) COLLATE utf8mb4_0900_bin NOT NULL COMMENT '订单号，防重复扣减',
    member_id  BIGINT      NOT NULL COMMENT '会员 ID',
    count      INT         NOT NULL COMMENT '扣减次数',
    created_at DATETIME(3) NOT NULL COMMENT '创建时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_order_no (order_no),
    KEY idx_member_id (member_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '权益扣减记录表';

CREATE TABLE pbm_member_test.t_benefit_record LIKE pbm_member.t_benefit_record;
