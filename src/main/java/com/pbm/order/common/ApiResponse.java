package com.pbm.order.common;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ApiResponse<T> {

    private String code;
    private String message;
    private String subMessage;
    private T result;
    private boolean success;

    public static <T> ApiResponse<T> ok(T result) {
        ApiResponse<T> response = new ApiResponse<>();
        response.setCode("200000");
        response.setMessage("消息处理成功");
        response.setSubMessage("");
        response.setResult(result);
        response.setSuccess(true);
        return response;
    }

    public static <T> ApiResponse<T> fail(ErrorCode errorCode, String subMessage) {
        ApiResponse<T> response = new ApiResponse<>();
        response.setCode(errorCode.getCode());
        response.setMessage(errorCode.getMessage());
        response.setSubMessage(subMessage);
        response.setSuccess(false);
        return response;
    }
}
