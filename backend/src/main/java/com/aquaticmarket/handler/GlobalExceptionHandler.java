package com.aquaticmarket.handler;

import com.aquaticmarket.exception.BusinessException;
import com.aquaticmarket.exception.WeChatException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.HttpRequestMethodNotSupportedException;

import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);
    
    /**
     * 统一响应格式封装
     */
    private <T> Map<String, Object> buildResponse(int code, String message, T data) {
        Map<String, Object> response = new HashMap<>();
        response.put("code", code);
        response.put("message", message);
        response.put("data", data);
        return response;
    }

    /**
     * 处理验证异常
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<?> handleValidationExceptions(MethodArgumentNotValidException ex) {
        Map<String, String> errors = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .collect(Collectors.toMap(
                    FieldError::getField,
                    FieldError::getDefaultMessage
                ));
        
        Map<String, Object> response = buildResponse(HttpStatus.BAD_REQUEST.value(), 
                "参数验证失败", errors);
        
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                .body(response);
    }

    /**
     * 处理微信相关异常
     */
    @ExceptionHandler(WeChatException.class)
    public ResponseEntity<?> handleWeChatException(WeChatException ex) {
        Map<String, Object> response = buildResponse(ex.getErrorCode(), 
                ex.getMessage(), null);
        
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                .body(response);
    }

    /**
     * 处理业务异常
     */
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<?> handleBusinessException(BusinessException ex) {
        int code = ex.getCode() != 0 ? ex.getCode() : HttpStatus.BAD_REQUEST.value();
        
        Map<String, Object> response = buildResponse(code, 
                ex.getMessage(), null);
        
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                .body(response);
    }

    /**
     * 错误的HTTP方法（如把POST写成GET等）统一返回400: method invalid
     */
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<?> handleHttpMethodNotSupported(HttpRequestMethodNotSupportedException ex) {
        Map<String, Object> response = buildResponse(HttpStatus.BAD_REQUEST.value(), 
                "method invalid", null);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                .body(response);
    }

    /**
     * 处理所有其他未捕获的异常
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<?> handleGlobalException(Exception ex, WebRequest request) {
        // 记录异常信息到日志
        log.error("服务器内部错误: {}", ex.getMessage(), ex);
        
        Map<String, Object> response = buildResponse(HttpStatus.INTERNAL_SERVER_ERROR.value(), 
                "服务器内部错误" , null);
        
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                .body(response);
    }
}