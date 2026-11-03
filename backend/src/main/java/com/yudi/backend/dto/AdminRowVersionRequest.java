package com.yudi.backend.dto;

import lombok.Data;

/**
 * 乐观锁版本号通用请求体。
 */
@Data
public class AdminRowVersionRequest {

    private Integer rowVersion;
}
