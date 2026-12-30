package com.example.mini_db_mind.support;

import com.example.mini_db_mind.exception.BusinessException;
import com.example.mini_db_mind.vo.ConnectionTestResult;
import org.springframework.stereotype.Component;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.concurrent.TimeUnit;

/**
 * 使用 JDBC 测试目标数据源是否可连接。
 */
@Component
public class DatasourceConnectionTester {

    private static final int VALIDATION_TIMEOUT_SECONDS = 3;
    private static final int MAX_ERROR_LENGTH = 500;
    private static final String ERROR_PREFIX = "连接失败：";

    private final JdbcUrlBuilder jdbcUrlBuilder;

    public DatasourceConnectionTester(JdbcUrlBuilder jdbcUrlBuilder) {
        this.jdbcUrlBuilder = jdbcUrlBuilder;
    }

    public ConnectionTestResult test(
            String dbType,
            String host,
            Integer port,
            String databaseName,
            String username,
            String password) {

        if (username == null || username.isBlank()) {
            throw new BusinessException(400, "用户名不能为空");
        }
        if (password == null || password.isEmpty()) {
            throw new BusinessException(400, "密码不能为空");
        }

        String jdbcUrl = jdbcUrlBuilder.build(
                dbType, host, port, databaseName);

        long startNanos = System.nanoTime();

        try (Connection connection =
                     DriverManager.getConnection(jdbcUrl, username, password)) {

            boolean valid = connection.isValid(VALIDATION_TIMEOUT_SECONDS);
            long latencyMs = elapsedMillis(startNanos);

            if (!valid) {
                return new ConnectionTestResult(
                        false, latencyMs, "连接无效");
            }

            return new ConnectionTestResult(
                    true, latencyMs, "连接成功");

        } catch (SQLException e) {
            long latencyMs = elapsedMillis(startNanos);
            return new ConnectionTestResult(
                    false, latencyMs, buildErrorMessage(e));
        }
    }

    private long elapsedMillis(long startNanos) {
        return TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNanos);
    }

    private String buildErrorMessage(SQLException e) {
        String rawMessage = e.getMessage();
        if (rawMessage == null || rawMessage.isBlank()) {
            return ERROR_PREFIX + "未知错误";
        }

        String singleLineMessage = rawMessage
                .replaceAll("\\s+", " ")
                .trim();

        int maxMessageLength = MAX_ERROR_LENGTH - ERROR_PREFIX.length();
        if (singleLineMessage.length() > maxMessageLength) {
            singleLineMessage = singleLineMessage.substring(0, maxMessageLength);
        }

        return ERROR_PREFIX + singleLineMessage;
    }
}
