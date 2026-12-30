package com.example.mini_db_mind.mapper;

import com.example.mini_db_mind.entity.DatasourceConfig;
import com.example.mini_db_mind.vo.DatasourceVO;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface DatasourceMapper {

    // 使用注解，后面可能会换成XML格式
    @Select("Select * from datasource_config order by id desc")
    List<DatasourceVO> findAll();

    @Select("Select * from datasource_config where id = #{id}")
    DatasourceConfig findConfigById(@Param("id") Long id);

    // 根据id 查找
    @Select("Select * from datasource_config where id = #{id}")
    DatasourceVO findById(@Param("id") Long id);


    @Insert(
            """
            INSERT INTO datasource_config (
                datasource_name,
                db_type,
                host,
                port,
                database_name,
                username,
                password_cipher,
                test_status
            ) VALUES (
                #{datasourceName},
                #{dbType},
                #{host},
                #{port},
                #{databaseName},
                #{username},
                #{passwordCipher},
                #{testStatus}
            )
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    // useGenerateKeys -> 让MySQL将自动生成的主键回填到对象
    int insert(DatasourceConfig datasourceConfig);
    // int 返回受影响的行数

    @Update(
            """
            UPDATE datasource_config SET
                datasource_name = #{datasourceName},
                db_type = #{dbType},
                host = #{host},
                port = #{port},
                database_name = #{databaseName},
                username = #{username},
                password_cipher = #{passwordCipher},
                test_status = #{testStatus},
                last_test_time = #{lastTestTime},
                last_error = #{lastError},
                updated_at = NOW()
            WHERE id = #{id}
            """)
    int update(DatasourceConfig config);

    // 删除
    @Delete("DELETE FROM datasource_config WHERE id = #{id}")
    int deleteById(@Param("id") Long id);

    @Select("SELECT COUNT(*) > 0 FROM datasource_config WHERE datasource_name = #{name}")
    boolean existsByName(@Param("name") String name);

    @Update("""
            UPDATE datasource_config
            SET test_status = #{testStatus},
                last_test_time = NOW(),
                last_error = #{lastError}
            WHERE id = #{id}
            """)
    int updateTestResult(
            @Param("id") Long id,
            @Param("testStatus") Integer testStatus,
            @Param("lastError") String lastError);

    // 不同但是重名的数据源
    @Select("""
            SELECT COUNT(*) > 0
                FROM datasource_config
                WHERE datasource_name = #{name}
                  AND id <> #{id}
    """)
    boolean existsByNameExcludingId(
            @Param("name") String name,
            @Param("id") Long id);

}
