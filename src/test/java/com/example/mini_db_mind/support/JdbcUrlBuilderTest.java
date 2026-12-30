package com.example.mini_db_mind.support;

import com.example.mini_db_mind.exception.BusinessException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JdbcUrlBuilderTest {

    private final JdbcUrlBuilder jdbcUrlBuilder = new JdbcUrlBuilder();

    @Test
    void shouldBuildMysqlUrl() {
        String url = jdbcUrlBuilder.build(
                "MYSQL", "localhost", 3307, "dbmind");

        assertTrue(url.startsWith("jdbc:mysql://localhost:3307/dbmind?"));
        assertTrue(url.contains("useUnicode=true"));
        assertTrue(url.contains("characterEncoding=utf8"));
        assertTrue(url.contains("serverTimezone=Asia/Shanghai"));
        assertTrue(url.contains("connectTimeout=3000"));
        assertTrue(url.contains("socketTimeout=5000"));
    }

    @Test
    void shouldAcceptLowercaseMysqlType() {
        String url = jdbcUrlBuilder.build(
                "mysql", "127.0.0.1", 3306, "test_db");

        assertTrue(url.startsWith("jdbc:mysql://127.0.0.1:3306/test_db?"));
    }

    @Test
    void shouldRejectUnsupportedDatabaseType() {
        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> jdbcUrlBuilder.build(
                        "POSTGRESQL", "localhost", 5432, "test_db"));

        assertEquals(400, exception.getCode());
        assertTrue(exception.getMessage().contains("仅支持 MYSQL"));
    }

    @Test
    void shouldRejectInvalidHost() {
        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> jdbcUrlBuilder.build(
                        "MYSQL", "localhost?allowLoadLocalInfile=true", 3306, "dbmind"));

        assertEquals(400, exception.getCode());
    }

    @Test
    void shouldRejectInvalidDatabaseName() {
        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> jdbcUrlBuilder.build(
                        "MYSQL", "localhost", 3306, "dbmind?useSSL=false"));

        assertEquals(400, exception.getCode());
    }

    @Test
    void shouldRejectInvalidPort() {
        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> jdbcUrlBuilder.build(
                        "MYSQL", "localhost", 70000, "dbmind"));

        assertEquals(400, exception.getCode());
    }

    @Test
    void shouldWrapIpv6Host() {
        String url = jdbcUrlBuilder.build(
                "MYSQL", "::1", 3306, "dbmind");

        assertTrue(url.startsWith("jdbc:mysql://[::1]:3306/dbmind?"));
    }
}
