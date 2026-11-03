package com.yudi.backend.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 管理员官方渠道保存（新建/编辑）请求体。
 */
@Data
public class AdminChannelSaveRequest {

    @NotBlank(message = "品牌名称不能为空")
    @Size(max = 64, message = "品牌名称最多 64 个字符")
    private String brandName;

    @NotBlank(message = "品类编码不能为空")
    @Size(max = 32, message = "品类编码最多 32 个字符")
    private String categoryCode;

    @Size(max = 32, message = "官方客服热线最多 32 个字符")
    private String officialHotline;

    @Size(max = 512, message = "保修查询入口链接最多 512 个字符")
    private String warrantyQueryUrl;

    @Size(max = 512, message = "服务网点入口链接最多 512 个字符")
    private String serviceMapUrl;

    @Size(max = 512, message = "在线报修入口链接最多 512 个字符")
    private String onlineRepairUrl;

    private String mailRepairGuide;

    @Size(max = 255, message = "备注最多 255 个字符")
    private String remark;

    @Valid
    private List<ChannelPriceSaveDTO> prices = new ArrayList<>();
}
