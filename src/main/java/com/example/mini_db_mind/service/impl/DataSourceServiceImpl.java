package com.example.mini_db_mind.service.impl;

import com.example.mini_db_mind.dto.DatasourceRequest;
import com.example.mini_db_mind.entity.DatasourceConfig;
import com.example.mini_db_mind.exception.BusinessException;
import com.example.mini_db_mind.mapper.DatasourceMapper;
import com.example.mini_db_mind.security.PasswordCryptoService;
import com.example.mini_db_mind.service.DataSourceService;
import com.example.mini_db_mind.support.DatasourceConnectionTester;
import com.example.mini_db_mind.support.JdbcUrlBuilder;
import com.example.mini_db_mind.vo.ConnectionTestResult;
import com.example.mini_db_mind.vo.DatasourceVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class DataSourceServiceImpl implements DataSourceService {

    private static final int TEST_STATUS_UNKNOWN = 0;
    private static final int TEST_STATUS_SUCCESS = 1;
    private static final int TEST_STATUS_FAILED = 2;

    private final DatasourceMapper datasourceMapper;
    private final PasswordCryptoService passwordCryptoService;
    private final DatasourceConnectionTester datasourceConnectionTester;
    private final JdbcUrlBuilder jdbcUrlBuilder;

    public DataSourceServiceImpl(DatasourceMapper datasourceMapper,
                                 PasswordCryptoService passwordCryptoService,
                                 DatasourceConnectionTester datasourceConnectionTester,
                                 JdbcUrlBuilder jdbcUrlBuilder) {
        this.datasourceMapper = datasourceMapper;
        this.passwordCryptoService = passwordCryptoService;
        this.datasourceConnectionTester = datasourceConnectionTester;
        this.jdbcUrlBuilder = jdbcUrlBuilder;
    }

    @Override
    public List<DatasourceVO>getAll(){
        return datasourceMapper.findAll().stream().toList();
    }

    private DatasourceVO findExisting(Long id){
        DatasourceVO datasourceVO = datasourceMapper.findById(id);
        if(datasourceVO==null){
            throw new BusinessException(404,"数据源不存在");
        }
        return datasourceVO;
    }

    @Override
    public DatasourceVO getById(Long id) {
        return findExisting(id);
    }

    // 为什么要返回DatasourceVO？
    // 因为前端需要显示数据源的详细信息，包括测试连接状态等，而DatasourceVO是一个视图对象，包含了这些信息。
    // Transactional 一次成功or 失败！
    @Override
    @Transactional
    public DatasourceVO create(DatasourceRequest request) {
        if(request.getPassword()==null || request.getPassword().isEmpty()){
            throw new BusinessException(400,"密码不能为空");
        }
        String dataSourceName = request.getDatasourceName().trim();
        if(datasourceMapper.existsByName(dataSourceName)) {
            throw new BusinessException(409, "数据源名称已存在");
        }
        DatasourceConfig config= new DatasourceConfig();
        requestToConfig(request, config);
        config.setDatasourceName(dataSourceName);
        String encryptedPassword = passwordCryptoService.encrypt(request.getPassword());
        config.setPasswordCipher(encryptedPassword);
        // 设置测试连接为未知连接
        config.setTestStatus(TEST_STATUS_UNKNOWN);

        int affectRows = datasourceMapper.insert(config);
        System.out.println("添加: "+ affectRows);
        System.out.println("添加的id: "+ config.getId());
        return datasourceMapper.findById(config.getId());
    }


    // 先删除、再插入新的
    @Override
    @Transactional
    public DatasourceVO update(Long id, DatasourceRequest request) {
        DatasourceConfig existingDS = datasourceMapper.findConfigById(id);

        if (existingDS == null) {
            throw new BusinessException(404, "数据源不存在");
        }

        String datasourceName = request.getDatasourceName().trim();
        // 是否存在重名的数据源(不同id相同名称)
        if(datasourceMapper.existsByNameExcludingId(datasourceName,id)){
            throw new BusinessException(409,"数据源名称已存在");
        }
        requestToConfig(request,existingDS);
        existingDS.setDatasourceName(datasourceName);


        if (request.getPassword() != null && !request.getPassword().isEmpty()) {
            existingDS.setPasswordCipher(passwordCryptoService.encrypt(request.getPassword()));
        }
        datasourceMapper.update(existingDS);
        return datasourceMapper.findById(id);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        DatasourceVO datasourceVO = datasourceMapper.findById(id);
        if(datasourceVO==null) {
            throw new BusinessException(404, "数据源不存在");
        }
        int affectRows = datasourceMapper.deleteById(id);
        System.out.println("删除: "+ affectRows);
    }

    @Override
    public ConnectionTestResult testConnection(DatasourceRequest request) {
        if (request.getPassword() == null || request.getPassword().isEmpty()) {
            throw new BusinessException(400, "密码不能为空");
        }
        return datasourceConnectionTester.test(
                request.getDbType(),
                request.getHost(),
                request.getPort(),
                request.getDatabaseName(),
                request.getUsername(),
                request.getPassword()
        );
    }

    @Override
    public ConnectionTestResult testSaved(Long id) {
        DatasourceConfig config = datasourceMapper.findConfigById(id);

        if (config == null) {
            throw new BusinessException(404, "数据源不存在");
        }

        String password;
        try {
            password = passwordCryptoService.decrypt(config.getPasswordCipher());
        } catch (RuntimeException e) {
            String message = "密码解密失败，请重新编辑数据源密码";
            datasourceMapper.updateTestResult(
                    id, TEST_STATUS_FAILED, message);
            return new ConnectionTestResult(false, 0, message);
        }

        ConnectionTestResult result = datasourceConnectionTester.test(
                config.getDbType(),
                config.getHost(),
                config.getPort(),
                config.getDatabaseName(),
                config.getUsername(),
                password);

        datasourceMapper.updateTestResult(
                id,
                result.isSuccess() ? TEST_STATUS_SUCCESS : TEST_STATUS_FAILED,
                result.isSuccess() ? null : result.getMessage());

        return result;
    }
    private void requestToConfig(DatasourceRequest request, DatasourceConfig config){
        String dbType = request.getDbType().trim().toUpperCase();
        String host = request.getHost().trim();
        String databaseName = request.getDatabaseName().trim();

        // 复用 JdbcUrlBuilder 的校验逻辑，避免保存非法配置
        jdbcUrlBuilder.build(dbType, host, request.getPort(), databaseName);
        config.setDbType(dbType);
        config.setHost(host);
        config.setPort(request.getPort());
        config.setDatabaseName(databaseName);
        config.setUsername(request.getUsername().trim());
    }
}
