## 1
dbmind: 方便管理数据库、同时排查有问题的数据库
特点：可视化？ 使用Postman测试？


## 2 数据源配置表
[init.sql](sql/init.sql)
```
    id BIGINT PRIMARY KEY AUTO_INCREMENT,

    datasource_name VARCHAR(100) NOT NULL,
    db_type VARCHAR(30) NOT NULL,
    host VARCHAR(255) NOT NULL,
    port INT NOT NULL,
    database_name VARCHAR(100) NOT NULL,
    username VARCHAR(100) NOT NULL,
    
    -- 加密后的数据源密码
    password_cipher VARCHAR(512) NOT NULL,

    -- 当前使用情况
    test_status TINYINT NOT NULL DEFAULT 0,
    
    -- 最近测试时间
    last_test_time DATETIME NULL,
    
    -- 最近错误？
    last_error VARCHAR(500) NULL,

    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,

    UNIQUE KEY uk_datasource_name (datasource_name)
```

## 3 加密部分
[PasswordCryptoService.java](src/main/java/com/example/mini_db_mind/security/PasswordCryptoService.java)
* 普通用户密码可以只存哈希，因为登录时只要用哈希比较即可；但数据源密码必须能够还原，否则系统无法使用它连接目标数据库。
```
新增数据源
    
客户端提交明文密码
        ↓
PasswordCryptoService.encrypt()
        ↓
得到密文 v1:iv:ciphertext
        ↓
存入 datasource_config.password_cipher

使用数据源连接 MySQL

从数据库读取 password_cipher
        ↓
PasswordCryptoService.decrypt()
        ↓
得到明文密码
        ↓
JDBC 建立连接
```

[PasswordCryptoServiceTest.java](src/test/java/com/example/mini_db_mind/security/PasswordCryptoServiceTest.java)

5个测试验证了：
* 加密后能正确解密
* 同一明文两次加密结果不同
* 密文被篡改时解密失败
* 使用错误密钥时解密失败
* 密钥长度不正确时启动失败

模块功能总结：为数据源密码提供可逆、带完整性校验的加密存储能力，保证数据库中不保存明文密码，同时确保系统在使用数据源时能够安全还原密码。

## 4 数据库连接测试部分
[JdbcUrlBuilder.java](src/main/java/com/example/mini_db_mind/support/JdbcUrlBuilder.java)

[DatasourceConnectionTester.java](src/main/java/com/example/mini_db_mind/support/DatasourceConnectionTester.java)

support 包里的 DatasourceConnectionTester 会根据 dbmind.datasource_config 表中的一条记录，建立到该记录所描述的数据源的临时 JDBC 连接，以测试它能否连通

## 5 密码加密、连接测试、数据源 CRUD连接起来
* 数据源不存在返回404
* 数据源重名返回409
* 密码为空返回400

