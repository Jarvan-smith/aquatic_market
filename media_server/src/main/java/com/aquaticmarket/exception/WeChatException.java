package com.aquaticmarket.exception;

public class WeChatException extends RuntimeException {
    private final int errorCode;

    public WeChatException(String message,int errorCode) {
        super(message);
        this.errorCode = errorCode;
    }

    public int getErrorCode() {
        return errorCode;
    }

    @Override
    public String toString() {
        return String.format("[%d] %s", errorCode, getMessage());
    }
}