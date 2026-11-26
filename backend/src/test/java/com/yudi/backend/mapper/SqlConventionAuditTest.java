package com.yudi.backend.mapper;

import com.baomidou.mybatisplus.annotation.TableField;
import com.yudi.backend.entity.ConsumerAsset;
import org.apache.ibatis.annotations.Select;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 校验 SQL 规范：
 * 禁止在 SQL 中使用 SELECT *，所有手写 SQL 与 XML 必须显式声明列名。
 */
class SqlConventionAuditTest {

    @Test
    @DisplayName("所有 Mapper 接口的 @Select 注解不得包含 SELECT *")
    void audit_noSelectStarInAnnotations() {
        Method[] methods = ConsumerAssetMapper.class.getDeclaredMethods();
        List<String> violations = new ArrayList<>();
        for (Method m : methods) {
            Select selectAnno = m.getAnnotation(Select.class);
            if (selectAnno != null) {
                for (String sql : selectAnno.value()) {
                    if (sql.toUpperCase().contains("SELECT *")) {
                        violations.add(ConsumerAssetMapper.class.getSimpleName() + "." + m.getName() + ": " + sql);
                    }
                }
            }
        }
        assertTrue(violations.isEmpty(),
                "RULES.md §3.3 禁止在 SQL 中使用 SELECT *，发现违规 SQL：\n" + String.join("\n", violations));
    }

    @Test
    @DisplayName("手写 SQL 的列清单必须与实体的持久化字段完全一致，防止后续新增列遗漏")
    void audit_handwrittenSqlColumnsMatchEntityFields() throws NoSuchMethodException {
        Method method = ConsumerAssetMapper.class.getDeclaredMethod("selectByIdWithDeleted", Long.class);
        Select selectAnno = method.getAnnotation(Select.class);
        assertNotNull(selectAnno, "selectByIdWithDeleted 必须有 @Select 注解");

        String fullSql = String.join(" ", selectAnno.value());
        String upperSql = fullSql.toUpperCase();
        int selectIdx = upperSql.indexOf("SELECT ");
        int fromIdx = upperSql.indexOf(" FROM ");
        assertTrue(selectIdx >= 0 && fromIdx > selectIdx, "SQL 必须包含 SELECT ... FROM 结构");

        String columnClause = fullSql.substring(selectIdx + 7, fromIdx).trim();
        Set<String> sqlColumns = Arrays.stream(columnClause.split(","))
                .map(String::trim)
                .map(String::toLowerCase)
                .collect(Collectors.toSet());

        // 获取 ConsumerAsset 的所有持久化字段（排除 static 与 exist=false 的字段）
        Set<String> entityColumns = Arrays.stream(ConsumerAsset.class.getDeclaredFields())
                .filter(f -> !Modifier.isStatic(f.getModifiers()))
                .filter(f -> {
                    TableField tf = f.getAnnotation(TableField.class);
                    return tf == null || tf.exist();
                })
                .map(f -> f.getName().replaceAll("([a-z])([A-Z]+)", "$1_$2").toLowerCase())
                .collect(Collectors.toSet());

        // 断言手写 SQL 包含了实体中定义的所有持久化列
        Set<String> missingInSql = new HashSet<>(entityColumns);
        missingInSql.removeAll(sqlColumns);
        assertTrue(missingInSql.isEmpty(),
                "ConsumerAssetMapper.selectByIdWithDeleted 漏查了实体的持久化列：" + missingInSql);

        // 断言手写 SQL 中没有多余的不存在列
        Set<String> extraInSql = new HashSet<>(sqlColumns);
        extraInSql.removeAll(entityColumns);
        assertTrue(extraInSql.isEmpty(),
                "ConsumerAssetMapper.selectByIdWithDeleted 包含了实体中不存在的列：" + extraInSql);

        assertEquals(entityColumns, sqlColumns, "手写 SQL 列清单必须与实体持久化字段集合严格一致");
    }
}
