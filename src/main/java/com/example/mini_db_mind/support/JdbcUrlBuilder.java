package com.example.mini_db_mind.support;

import com.example.mini_db_mind.exception.BusinessException;
import org.springframework.stereotype.Component;

import java.util.regex.Pattern;

/**
 * 根据数据源配置生成 JDBC URL。
 */
@Component
public class JdbcUrlBuilder {

    private static final String MYSQL = "MYSQL";

    private static final String MYSQL_PARAMS =
            "?useUnicode=true"
                    + "&characterEncoding=utf8"
                    + "&serverTimezone=Asia/Shanghai"
                    + "&connectTimeout=3000"
                    + "&socketTimeout=5000"
                    + "&useSSL=false"
                    + "&allowPublicKeyRetrieval=true";

    private static final Pattern HOST_PATTERN =
            Pattern.compile("^[A-Za-z0-9._-]+$");

    private static final Pattern IPV6_PATTERN =
            Pattern.compile("^\\[[0-9a-fA-F:]+\\]$");

    private static final Pattern DATABASE_NAME_PATTERN =
            Pattern.compile("^[A-Za-z0-9_$-]+$");

    public String build(String dbType, String host, Integer port, String databaseName) {
        validateDbType(dbType);

        String normalizedHost = normalizeAndValidateHost(host);
        validatePort(port);
        String normalizedDatabaseName = normalizeAndValidateDatabaseName(databaseName);

        return "jdbc:mysql://"
                + normalizedHost
                + ":" + port
                + "/" + normalizedDatabaseName
                + MYSQL_PARAMS;
    }

    private void validateDbType(String dbType) {
        if (dbType == null || dbType.isBlank()) {
            throw new BusinessException(400, "数据库类型不能为空");
        }

        if (!MYSQL.equalsIgnoreCase(dbType.trim())) {
            throw new BusinessException(400, "目前仅支持 MYSQL 数据源");
        }
    }

    private String normalizeAndValidateHost(String host) {
        if (host == null || host.isBlank()) {
            throw new BusinessException(400, "主机地址不能为空");
        }

        String normalizedHost = host.trim();

        // 支持 IPv6 地址，例如 ::1 会转换为 [::1]。
        if (normalizedHost.contains(":") && !normalizedHost.startsWith("[")) {
            normalizedHost = "[" + normalizedHost + "]";
        }

        if (!HOST_PATTERN.matcher(normalizedHost).matches()
                && !IPV6_PATTERN.matcher(normalizedHost).matches()) {
            throw new BusinessException(400, "主机地址格式不正确");
        }

        return normalizedHost;
    }

    private void validatePort(Integer port) {
        if (port == null) {
            throw new BusinessException(400, "端口不能为空");
        }

        if (port < 1 || port > 65535) {
            throw new BusinessException(400, "端口必须在 1 到 65535 之间");
        }
    }

    private String normalizeAndValidateDatabaseName(String databaseName) {
        if (databaseName == null || databaseName.isBlank()) {
            throw new BusinessException(400, "数据库名称不能为空");
        }

        String normalizedDatabaseName = databaseName.trim();
        if (!DATABASE_NAME_PATTERN.matcher(normalizedDatabaseName).matches()) {
            throw new BusinessException(400, "数据库名称格式不正确");
        }

        return normalizedDatabaseName;
    }
}
