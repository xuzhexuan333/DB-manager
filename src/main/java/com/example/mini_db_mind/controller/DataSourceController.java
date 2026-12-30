package com.example.mini_db_mind.controller;

import com.example.mini_db_mind.common.Result;
import com.example.mini_db_mind.dto.DatasourceRequest;
import com.example.mini_db_mind.entity.DatasourceConfig;
import com.example.mini_db_mind.service.DataSourceService;
import com.example.mini_db_mind.vo.ConnectionTestResult;
import com.example.mini_db_mind.vo.DatasourceVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/datasources")
public class DataSourceController {
    private final DataSourceService dataSourceService;
    public DataSourceController(DataSourceService dataSourceService) {
        this.dataSourceService = dataSourceService;
    }

    @GetMapping
    public Result<List<DatasourceVO>>getAllResources(){
        List<DatasourceVO>datasourceConfigs = dataSourceService.getAll();
        return Result.success(datasourceConfigs);
    }

    @GetMapping("/{id}")
    public Result<DatasourceVO> getById(@PathVariable Long id){
        DatasourceVO datasourceVO = dataSourceService.getById(id);
        return Result.success("数据源查询成功",datasourceVO);
    }

    @PostMapping
    public Result<DatasourceVO> create(@Valid @RequestBody DatasourceRequest request) {
        DatasourceVO datasourceVO = dataSourceService.create(request);
        return Result.success("数据源添加成功", datasourceVO);
    }

    // 更新
    @PutMapping("/{id}")
    public Result<DatasourceVO> upDate(@PathVariable Long id,
                                        @Valid @RequestBody DatasourceRequest request){
        DatasourceVO datasourceVO = dataSourceService.update(id,request);
        return Result.success("数据源"+id+"更新成功",datasourceVO);
    }

    // 删除
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id){
        dataSourceService.delete(id);
        return Result.<Void>success("删除成功",null);
    }

    // 测试连接
    @PostMapping("/test")
    public Result<ConnectionTestResult> test(
            @Valid @RequestBody DatasourceRequest request) {
        return Result.success(dataSourceService.testConnection(request));
    }

    // 保存连接结果
    @PostMapping("/{id}/save")
    public Result<ConnectionTestResult> testSaved(@PathVariable Long id) {
        return Result.success(dataSourceService.testSaved(id));
    }

}
