package com.example.smartmall.common.exception;

import com.example.smartmall.common.result.ResultCodeEnum;

public class BusinessException extends RuntimeException {

    private final ResultCodeEnum resultCode;

    public BusinessException(ResultCodeEnum resultCode) {
        super(resultCode.getMessage());
        this.resultCode = resultCode;
    }

    public BusinessException(ResultCodeEnum resultCode, String message) {
        super(message);
        this.resultCode = resultCode;
    }

    public ResultCodeEnum getResultCode() {
        return resultCode;
    }
}

