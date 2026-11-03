package com.yudi.backend.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户表实体，与 {@code backend/sql/init.sql} 的 sys_user 一一对应。
 *
 * <p>{@code role} / {@code status} 用 String 而非 Java 枚举承载：列是 VARCHAR + CHECK，
 * 用 String 可以避免 MyBatis-Plus 枚举 TypeHandler 的取值映射差异，转换统一放在
 * {@link com.yudi.backend.enums.UserRole} / {@link com.yudi.backend.enums.UserStatus} 里做。
 */
@Data
@TableName("sys_user")
public class SysUser {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 登录账号，仅邮箱，入库前统一转小写（DB 侧 ck_sys_user_account_lower 兜底） */
    private String userAccount;

    /** BCrypt 哈希，禁止存明文 */
    private String passwordHash;

    /** CONSUMER / ADMIN */
    private String role;

    /** 昵称/显示名，可空、非唯一 */
    private String displayName;

    /** 手机号明文，可空；出参必须脱敏 */
    private String phone;

    /** ACTIVE / DISABLED */
    private String status;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
