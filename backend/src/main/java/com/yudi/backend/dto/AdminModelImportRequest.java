package com.yudi.backend.dto;

import lombok.Data;

import java.util.List;

@Data
public class AdminModelImportRequest {

    /** UPSERT（覆盖更新并新增） / INSERT_ONLY（仅新增跳过已存在） */
    private String mode = "UPSERT";

    /** true=仅预校验返回摘要；false=校验通过后提交入库 */
    private boolean dryRun = false;

    private List<AdminModelSaveRequest> items;
}
