package com.example.mini_db_mind.common;

public class Result<T>{
    private Integer code;
    private String message;
    private T data;

    // 构造方法
    public Result(Integer code, String message, T data) {
        this.code = code;
        this.message = message;
        this.data = data;
    }

    // 为什么使用static: 静态调用，可以直接通过类名调用，不需要先创建对象
    // static 属于类本身 Result.success()

    public static <T> Result<T> success(T data){
        return new Result<>(200, "success", data);
    }

    // 自定义成功消息
    public static <T> Result<T> success(String message, T data){
        return new Result<>(200,message,data);
    }

    //失败
    public static <T> Result<T> error(Integer code, String message){
        return new Result<>(code,message,null);
    }

    public static <T> Result<T> error(Integer code, String message, T data) {
        return new Result<>(code, message, data);
    }
    // Getter 函数
    public Integer getCode() {
        return code;
    }

    public String getMessage() {
        return message;
    }

    public T getData() {
        return data;
    }


}
