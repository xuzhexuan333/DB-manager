package com.example.mini_db_mind.service;

import com.example.mini_db_mind.dto.DatasourceRequest;
import com.example.mini_db_mind.entity.DatasourceConfig;
import com.example.mini_db_mind.vo.ConnectionTestResult;
import com.example.mini_db_mind.vo.DatasourceVO;

import java.util.List;

public interface DataSourceService {
    List<DatasourceVO>getAll();

    // 通过id查找
    DatasourceVO getById(Long id);

    // 创建数据源
    DatasourceVO create(DatasourceRequest request);

    // 更新数据源
    DatasourceVO update(Long id, DatasourceRequest request);

    // 删除数据源
    void delete(Long id);

    // 测试数据库连接
    ConnectionTestResult testConnection(DatasourceRequest request);

    // 连接结果保存
    ConnectionTestResult testSaved(Long id);

}
