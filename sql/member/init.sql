SET NAMES utf8mb4;

CREATE DATABASE pbm_member;
CREATE DATABASE pbm_member_test;
GRANT ALL PRIVILEGES ON pbm_member.* TO 'pbm'@'%';
GRANT ALL PRIVILEGES ON pbm_member_test.* TO 'pbm'@'%';

CREATE TABLE pbm_member.t_member_card (
    id              BIGINT      NOT NULL AUTO_INCREMENT COMMENT '自增主键',
    card_no         VARCHAR(64) COLLATE utf8mb4_0900_bin NOT NULL COMMENT '权益卡号',
    member_id       BIGINT      NOT NULL COMMENT '会员 ID',
    remaining_count INT         NOT NULL COMMENT '剩余次数',
    status          VARCHAR(16) NOT NULL COMMENT '状态：ACTIVE 有效，FROZEN 冻结，USED_UP 已用完',
    created_at      DATETIME(3) NOT NULL COMMENT '创建时间',
    updated_at      DATETIME(3) NOT NULL COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_card_no (card_no),
    UNIQUE KEY uk_member_id (member_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '会员权益卡表';

CREATE TABLE pbm_member_test.t_member_card LIKE pbm_member.t_member_card;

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

INSERT INTO pbm_member.t_member_card (card_no, member_id, remaining_count, status, created_at, updated_at)
VALUES ('CARD-1001', 1001, 10, 'ACTIVE', NOW(3), NOW(3)),
       ('CARD-1002', 1002, 10, 'FROZEN', NOW(3), NOW(3)),
       ('CARD-1003', 1003, 0, 'USED_UP', NOW(3), NOW(3));
