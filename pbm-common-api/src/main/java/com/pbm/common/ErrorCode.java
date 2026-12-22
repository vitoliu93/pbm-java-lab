package com.pbm.common;

import lombok.Getter;

@Getter
public enum ErrorCode {

    PARAM_INVALID("400001", "参数错误"),
    REQUEST_NOT_SUPPORTED("400002", "请求路径、方法或格式不支持"),
    OPERATOR_INVALID("401001", "操作人信息缺失或不合法"),
    ORDER_NOT_FOUND("404001", "订单不存在"),
    MEMBER_CARD_NOT_FOUND("404002", "会员权益卡不存在"),
    REQUEST_ID_CONFLICT("409001", "requestId 已用于另一笔订单"),
    ORDER_STATUS_INVALID("409002", "订单当前状态不允许此操作"),
    BENEFIT_NOT_ENOUGH("409003", "权益次数不足"),
    MEMBER_CARD_FROZEN("409004", "会员权益卡已冻结"),
    DEDUCT_CONFLICT("409005", "该订单号已用于另一笔扣减"),
    DEDUCT_RESULT_UNKNOWN("500001", "权益扣减结果未确定，请用同一个 requestId 重试"),
    ORDER_CREATE_DISABLED("503001", "下单功能已暂停，请稍后再试"),
    SYSTEM_ERROR("500000", "系统异常，请稍后重试");

    private final String code;
    private final String message;

    ErrorCode(String code, String message) {
        this.code = code;
        this.message = message;
    }
}
