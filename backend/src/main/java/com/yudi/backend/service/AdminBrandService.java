package com.yudi.backend.service;

import com.yudi.backend.dto.AdminBrandSaveRequest;
import com.yudi.backend.vo.BrandPolicyVO;
import com.yudi.backend.vo.OfficialServiceLinksVO;

import java.util.List;

/**
 * 品牌政策与官方服务通道管理及查询服务。
 */
public interface AdminBrandService {

    List<BrandPolicyVO> listAllBrands(String keyword, String status);

    BrandPolicyVO getBrandDetail(Long id);

    Long createBrand(AdminBrandSaveRequest request, Long operatorId);

    void updateBrand(Long id, AdminBrandSaveRequest request, Long operatorId);

    void toggleStatus(Long id, String status, Long operatorId);

    /**
     * 对外/用户端只读查询启用中的品牌及官方通道列表。
     */
    List<BrandPolicyVO> listActivePublicBrands();

    /**
     * 根据品牌标识解析官方服务通道外链，供用户端核验报告透出「官方服务直达」卡片。
     */
    OfficialServiceLinksVO resolveOfficialLinks(String brand, String serviceBrand);

    /**
     * 解析指定品牌的当前有效政策（含基础质保天数、无票规则、默认人工费等）。
     */
    BrandPolicyVO resolvePolicyByBrand(String brand);

    /**
     * 校验品牌是否存在（用于机型导入/创建前置检查）。
     */
    boolean existsBrand(String brand);
}
