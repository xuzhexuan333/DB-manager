package com.example.mini_db_mind.vo;

/**
 * 数据源连接测试结果。
 */
public class ConnectionTestResult {

    private boolean success;
    private long latencyMs;
    private String message;

    public ConnectionTestResult() {
    }

    public ConnectionTestResult(boolean success, long latencyMs, String message) {
        this.success = success;
        this.latencyMs = latencyMs;
        this.message = message;
    }

    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public long getLatencyMs() {
        return latencyMs;
    }

    public void setLatencyMs(long latencyMs) {
        this.latencyMs = latencyMs;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
