package com.example.mini_db_mind.controller;
import java.util.HashMap;
import java.util.Map;
import javax.sql.DataSource;
import java.sql.Connection;


import com.example.mini_db_mind.common.Result;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HealthController {
    private final DataSource dataSource;

    public HealthController(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @GetMapping("/api/health")
    public Result<Map<String, Object>> health() {

        Map<String, Object> result = new HashMap<>();

        result.put("project", "Mini DBMind");
        result.put("status", "UP");
        result.put("message", "Application started successfully");

        return Result.success(result);
    }

    @GetMapping("api/db-health")
    public Result<Map<String,Object>>db_health() throws Exception{
        Map<String,Object> result = new HashMap<>();
        try(Connection connection = dataSource.getConnection()){
            result.put("database",connection.getCatalog());
            result.put("is connected",connection.isValid(2));
        }
        return Result.success(result);
    }
}
