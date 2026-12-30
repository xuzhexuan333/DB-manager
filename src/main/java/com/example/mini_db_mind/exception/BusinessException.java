package com.example.mini_db_mind.exception;

public class BusinessException extends RuntimeException{
    private final Integer code;

    public BusinessException(Integer code, String message) {
        //super 继承自RuntimeException，调用父类的构造方法
        super(message);
        this.code = code;
    }

    public Integer getCode() {
        return code;
    }
}
