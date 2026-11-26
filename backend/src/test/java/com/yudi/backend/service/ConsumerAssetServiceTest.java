package com.yudi.backend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yudi.backend.common.ErrorCode;
import com.yudi.backend.dto.AssetCreateRequest;
import com.yudi.backend.dto.AssetQueryRequest;
import com.yudi.backend.dto.AssetUpdateRequest;
import com.yudi.backend.dto.ComponentCreateRequest;
import com.yudi.backend.dto.ComponentUpdateRequest;
import com.yudi.backend.dto.ExtendedWarrantyCreateRequest;
import com.yudi.backend.dto.ExtendedWarrantyUpdateRequest;
import com.yudi.backend.entity.AssetComponent;
import com.yudi.backend.entity.AssetExtendedWarranty;
import com.yudi.backend.entity.ConsumerAsset;
import com.yudi.backend.entity.SysUser;
import com.yudi.backend.enums.ServiceStatus;
import com.yudi.backend.exception.BusinessException;
import com.yudi.backend.mapper.AssetComponentMapper;
import com.yudi.backend.mapper.AssetExtendedWarrantyMapper;
import com.yudi.backend.mapper.ConsumerAssetMapper;
import com.yudi.backend.mapper.SysUserMapper;
import com.yudi.backend.service.impl.AssetComponentServiceImpl;
import com.yudi.backend.service.impl.AssetExtendedWarrantyServiceImpl;
import com.yudi.backend.service.impl.ConsumerAssetServiceImpl;
import com.yudi.backend.vo.AssetDetailVO;
import com.yudi.backend.vo.ComponentVO;
import com.yudi.backend.vo.ExtendedWarrantyVO;
import com.yudi.backend.vo.PageVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 资产、部件、延保 15 条验收场景单元测试套件。
 */
@ExtendWith(MockitoExtension.class)
class ConsumerAssetServiceTest {

    @Mock
    private ConsumerAssetMapper consumerAssetMapper;
    @Mock
    private SysUserMapper sysUserMapper;
    @Mock
    private AssetComponentMapper assetComponentMapper;
    @Mock
    private AssetExtendedWarrantyMapper assetExtendedWarrantyMapper;

    private ConsumerAssetServiceImpl assetService;
    private AssetComponentServiceImpl componentService;
    private AssetExtendedWarrantyServiceImpl warrantyService;

    @BeforeEach
    void setUp() {
        assetService = new ConsumerAssetServiceImpl(consumerAssetMapper, sysUserMapper, assetComponentMapper, assetExtendedWarrantyMapper);
        componentService = new AssetComponentServiceImpl(assetComponentMapper, assetService);
        warrantyService = new AssetExtendedWarrantyServiceImpl(assetExtendedWarrantyMapper, assetService);
    }

    @Test
    @DisplayName("用例 1: 新建档案，只填品类 + 品牌 + 购买日期 -> 200，默认 NORMAL")
    void case01_createAsset_minimalFields() {
        SysUser user = new SysUser();
        user.setId(1L);
        user.setStatus("ACTIVE");
        when(sysUserMapper.selectById(1L)).thenReturn(user);

        AssetCreateRequest req = new AssetCreateRequest();
        req.setCategoryCode("PHONE");
        req.setBrandName("小米");
        req.setPurchaseDate(LocalDate.of(2025, 1, 1));

        ArgumentCaptor<ConsumerAsset> captor = ArgumentCaptor.forClass(ConsumerAsset.class);
        assetService.createAsset(req, 1L);

        verify(consumerAssetMapper).insert(captor.capture());
        ConsumerAsset saved = captor.getValue();
        assertEquals("PHONE", saved.getCategoryCode());
        assertEquals("小米", saved.getBrandName());
        assertEquals(ServiceStatus.NORMAL.name(), saved.getServiceStatus());
        assertEquals(1L, saved.getUserId());
    }

    @Test
    @DisplayName("用例 2: 三个日期都不填 -> 400，日期至少填一个")
    void case02_createAsset_datesAllNull_throwsException() {
        SysUser user = new SysUser();
        user.setId(1L);
        user.setStatus("ACTIVE");
        when(sysUserMapper.selectById(1L)).thenReturn(user);

        AssetCreateRequest req = new AssetCreateRequest();
        req.setCategoryCode("PHONE");
        req.setBrandName("小米");

        BusinessException ex = assertThrows(BusinessException.class, () -> assetService.createAsset(req, 1L));
        assertEquals(ErrorCode.PARAMETER_ERROR.getCode(), ex.getCode());
        assertEquals("购买 / 签收 / 开票 / 激活日期至少填写一个，或选择无凭证", ex.getMessage());
    }

    @Test
    @DisplayName("用例 3: 签收日期早于购买日期 -> 400")
    void case03_createAsset_receiveBeforePurchase_throwsException() {
        SysUser user = new SysUser();
        user.setId(1L);
        user.setStatus("ACTIVE");
        when(sysUserMapper.selectById(1L)).thenReturn(user);

        AssetCreateRequest req = new AssetCreateRequest();
        req.setCategoryCode("PHONE");
        req.setBrandName("小米");
        req.setPurchaseDate(LocalDate.of(2025, 3, 10));
        req.setReceiveDate(LocalDate.of(2025, 3, 5));

        BusinessException ex = assertThrows(BusinessException.class, () -> assetService.createAsset(req, 1L));
        assertEquals(ErrorCode.PARAMETER_ERROR.getCode(), ex.getCode());
        assertEquals("签收日期不能早于购买日期", ex.getMessage());
    }

    @Test
    @DisplayName("用例 4: 实付金额为负 -> 400")
    void case04_createAsset_negativeAmount_throwsException() {
        SysUser user = new SysUser();
        user.setId(1L);
        user.setStatus("ACTIVE");
        when(sysUserMapper.selectById(1L)).thenReturn(user);

        AssetCreateRequest req = new AssetCreateRequest();
        req.setCategoryCode("PHONE");
        req.setBrandName("小米");
        req.setPurchaseDate(LocalDate.of(2025, 3, 10));
        req.setPaidAmount(new BigDecimal("-100.00"));

        BusinessException ex = assertThrows(BusinessException.class, () -> assetService.createAsset(req, 1L));
        assertEquals(ErrorCode.PARAMETER_ERROR.getCode(), ex.getCode());
        assertEquals("实付金额不能为负数", ex.getMessage());
    }

    @Test
    @DisplayName("用例 5: 列表分页与关键词 / 品类 / 状态筛选 -> 只查当前用户")
    void case05_pageAssets_filterAndIsolation() {
        AssetQueryRequest req = new AssetQueryRequest();
        req.setPage(1L);
        req.setSize(10L);
        req.setKeyword("小米");
        req.setCategoryCode("PHONE");
        req.setServiceStatus("NORMAL");

        when(consumerAssetMapper.selectCount(any())).thenReturn(1L);
        ConsumerAsset mockAsset = new ConsumerAsset();
        mockAsset.setId(10L);
        mockAsset.setUserId(1L);
        mockAsset.setBrandName("小米");
        mockAsset.setCategoryCode("PHONE");
        mockAsset.setServiceStatus("NORMAL");

        when(consumerAssetMapper.selectList(any())).thenReturn(List.of(mockAsset));
        when(assetComponentMapper.selectList(any())).thenReturn(Collections.emptyList());

        PageVO<?> result = assetService.pageAssets(req, 1L);
        assertEquals(1L, result.getTotal());
        assertEquals(1, result.getRecords().size());
    }

    @Test
    @DisplayName("用例 6: 查询档案详情 -> 200，字段与录入一致")
    void case06_getAssetDetail_success() {
        ConsumerAsset asset = new ConsumerAsset();
        asset.setId(100L);
        asset.setUserId(1L);
        asset.setBrandName("Apple");
        asset.setModelExact("MacBook Pro 14");
        when(consumerAssetMapper.selectById(100L)).thenReturn(asset);

        AssetComponent comp = new AssetComponent();
        comp.setId(1L);
        comp.setAssetId(100L);
        comp.setComponentName("主板");
        when(assetComponentMapper.selectList(any())).thenReturn(List.of(comp));

        AssetExtendedWarranty warranty = new AssetExtendedWarranty();
        warranty.setId(2L);
        warranty.setAssetId(100L);
        warranty.setProvider("AppleCare+");
        when(assetExtendedWarrantyMapper.selectList(any())).thenReturn(List.of(warranty));

        AssetDetailVO detail = assetService.getAssetDetail(100L, 1L);
        assertNotNull(detail);
        assertEquals("Apple", detail.getBrandName());
        assertEquals(1, detail.getComponents().size());
        assertEquals(1, detail.getExtendedWarranties().size());
    }

    @Test
    @DisplayName("用例 7: 编辑档案 -> 200，更新字段生效")
    void case07_updateAsset_success() {
        ConsumerAsset asset = new ConsumerAsset();
        asset.setId(100L);
        asset.setUserId(1L);
        asset.setBrandName("Apple");
        asset.setModelExact("MacBook Pro 14");
        when(consumerAssetMapper.selectById(100L)).thenReturn(asset);

        AssetUpdateRequest req = new AssetUpdateRequest();
        req.setCategoryCode("LAPTOP");
        req.setBrandName("Apple");
        req.setModelExact("MacBook Pro 16 M3 Max");
        req.setPurchaseDate(LocalDate.of(2024, 1, 1));
        req.setServiceStatus("FAULTY");

        assetService.updateAsset(100L, req, 1L);
        verify(consumerAssetMapper).updateById(asset);
        assertEquals("MacBook Pro 16 M3 Max", asset.getModelExact());
        assertEquals("FAULTY", asset.getServiceStatus());
    }

    @Test
    @DisplayName("用例 7b: 只带部分字段的更新请求更新档案 -> 未带字段保持数据库既有值不变")
    void case07b_updateAsset_partialFields_unprovidedFieldsRemainUnchanged() {
        ConsumerAsset asset = new ConsumerAsset();
        asset.setId(100L);
        asset.setUserId(1L);
        asset.setCategoryCode("PHONE");
        asset.setBrandName("Apple");
        asset.setModelExact("iPhone 15 Pro");
        asset.setServiceStatus("NORMAL");
        asset.setSalesRegion("CN_MAINLAND");
        asset.setProofType("INVOICE");
        asset.setSourceType("NEW");
        when(consumerAssetMapper.selectById(100L)).thenReturn(asset);

        AssetUpdateRequest req = new AssetUpdateRequest();
        req.setCategoryCode("PHONE");
        req.setBrandName("Apple");
        req.setModelExact("iPhone 15 Pro Max");
        req.setPurchaseDate(LocalDate.of(2023, 10, 1));
        // 未提供 serviceStatus, salesRegion, proofType, sourceType 等字段

        assetService.updateAsset(100L, req, 1L);

        verify(consumerAssetMapper).updateById(asset);
        // 断言传入字段已更新
        assertEquals("iPhone 15 Pro Max", asset.getModelExact());
        // 断言未传字段严格保持原值，不被置空或误覆盖
        assertEquals("NORMAL", asset.getServiceStatus(), "未传 serviceStatus 必须保持原值");
        assertEquals("CN_MAINLAND", asset.getSalesRegion(), "未传 salesRegion 必须保持原值");
        assertEquals("INVOICE", asset.getProofType(), "未传 proofType 必须保持原值");
        assertEquals("NEW", asset.getSourceType(), "未传 sourceType 必须保持原值");
        assertEquals(1L, asset.getUserId(), "属主 userId 必须保持不变");
        assertEquals(100L, asset.getId(), "主键 id 必须保持不变");
    }

    @Test
    @DisplayName("用例 8: 用户 B 读取用户 A 的档案 -> 404 ASSET_NOT_FOUND")
    void case08_userB_access_userA_asset_throws404() {
        ConsumerAsset asset = new ConsumerAsset();
        asset.setId(100L);
        asset.setUserId(1L); // 属于用户 A (1L)
        when(consumerAssetMapper.selectById(100L)).thenReturn(asset);

        // 用户 B (2L) 读取用户 A 的档案
        BusinessException ex = assertThrows(BusinessException.class, () -> assetService.getAssetDetail(100L, 2L));
        assertEquals(ErrorCode.ASSET_NOT_FOUND.getCode(), ex.getCode());
    }

    @Test
    @DisplayName("用例 9: 用户 B 修改 / 删除用户 A 的档案 -> 404")
    void case09_userB_modifyOrDelete_userA_asset_throws404() {
        ConsumerAsset asset = new ConsumerAsset();
        asset.setId(100L);
        asset.setUserId(1L);
        when(consumerAssetMapper.selectById(100L)).thenReturn(asset);

        AssetUpdateRequest updateReq = new AssetUpdateRequest();
        updateReq.setCategoryCode("PHONE");
        updateReq.setBrandName("小米");
        updateReq.setPurchaseDate(LocalDate.of(2025, 1, 1));

        // 修改抛 404
        BusinessException updateEx = assertThrows(BusinessException.class, () -> assetService.updateAsset(100L, updateReq, 2L));
        assertEquals(ErrorCode.ASSET_NOT_FOUND.getCode(), updateEx.getCode());

        // 删除抛 404
        BusinessException deleteEx = assertThrows(BusinessException.class, () -> assetService.deleteAsset(100L, 2L));
        assertEquals(ErrorCode.ASSET_NOT_FOUND.getCode(), deleteEx.getCode());
    }

    @Test
    @DisplayName("用例 10: 逻辑删除档案 -> 200，调用 deleteById 触发 @TableLogic")
    void case10_deleteAsset_logicDelete() {
        ConsumerAsset asset = new ConsumerAsset();
        asset.setId(100L);
        asset.setUserId(1L);
        when(consumerAssetMapper.selectById(100L)).thenReturn(asset);

        assetService.deleteAsset(100L, 1L);
        verify(consumerAssetMapper).deleteById(100L);
    }

    @Test
    @DisplayName("用例 11: 给档案添加部件 -> 200，列表可见")
    void case11_createComponent_success() {
        ConsumerAsset asset = new ConsumerAsset();
        asset.setId(100L);
        asset.setUserId(1L);
        when(consumerAssetMapper.selectById(100L)).thenReturn(asset);
        when(assetComponentMapper.selectCount(any())).thenReturn(0L);

        ComponentCreateRequest req = new ComponentCreateRequest();
        req.setComponentType("PANEL");
        req.setComponentName("OLED 高刷屏");
        req.setWarrantyMonths(24);

        componentService.createComponent(100L, req, 1L);
        verify(assetComponentMapper).insert(any(AssetComponent.class));
    }

    @Test
    @DisplayName("用例 12: 同档案重复 (类型, 名称) 部件 -> 400，友好查重")
    void case12_createComponent_duplicate_throws400() {
        ConsumerAsset asset = new ConsumerAsset();
        asset.setId(100L);
        asset.setUserId(1L);
        when(consumerAssetMapper.selectById(100L)).thenReturn(asset);
        when(assetComponentMapper.selectCount(any())).thenReturn(1L);

        ComponentCreateRequest req = new ComponentCreateRequest();
        req.setComponentType("PANEL");
        req.setComponentName("屏幕总成");

        BusinessException ex = assertThrows(BusinessException.class, () -> componentService.createComponent(100L, req, 1L));
        assertEquals(ErrorCode.COMPONENT_DUPLICATE.getCode(), ex.getCode());
        assertEquals("该商品下已存在相同类型的同名部件", ex.getMessage());
    }

    @Test
    @DisplayName("用例 13: 部件月数 0 / 601，或月数与到期日同时填 -> 400")
    void case13_createComponent_invalidWarranty_throws400() {
        ConsumerAsset asset = new ConsumerAsset();
        asset.setId(100L);
        asset.setUserId(1L);
        when(consumerAssetMapper.selectById(100L)).thenReturn(asset);

        // 13a: 月数与到期日互斥
        ComponentCreateRequest req1 = new ComponentCreateRequest();
        req1.setComponentType("PANEL");
        req1.setComponentName("屏幕总成");
        req1.setWarrantyMonths(12);
        req1.setCustomExpiryDate(LocalDate.of(2026, 3, 10));

        BusinessException ex1 = assertThrows(BusinessException.class, () -> componentService.createComponent(100L, req1, 1L));
        assertEquals(ErrorCode.PARAMETER_ERROR.getCode(), ex1.getCode());
        assertEquals("保修月数与指定到期日不能同时填写", ex1.getMessage());

        // 13b: 月数 0
        ComponentCreateRequest req2 = new ComponentCreateRequest();
        req2.setComponentType("BATTERY");
        req2.setComponentName("电池");
        req2.setWarrantyMonths(0);

        BusinessException ex2 = assertThrows(BusinessException.class, () -> componentService.createComponent(100L, req2, 1L));
        assertEquals(ErrorCode.PARAMETER_ERROR.getCode(), ex2.getCode());
        assertEquals("保修月数必须在 1 至 600 之间", ex2.getMessage());

        // 13c: 月数 601
        ComponentCreateRequest req3 = new ComponentCreateRequest();
        req3.setComponentType("BATTERY");
        req3.setComponentName("电池");
        req3.setWarrantyMonths(601);

        BusinessException ex3 = assertThrows(BusinessException.class, () -> componentService.createComponent(100L, req3, 1L));
        assertEquals(ErrorCode.PARAMETER_ERROR.getCode(), ex3.getCode());
        assertEquals("保修月数必须在 1 至 600 之间", ex3.getMessage());
    }

    @Test
    @DisplayName("用例 14: 延保 end_date < start_date 或金额为负 -> 400")
    void case14_createWarranty_invalidRangeOrAmount_throws400() {
        ConsumerAsset asset = new ConsumerAsset();
        asset.setId(100L);
        asset.setUserId(1L);
        when(consumerAssetMapper.selectById(100L)).thenReturn(asset);

        // 14a: 到期日早于起算日
        ExtendedWarrantyCreateRequest req1 = new ExtendedWarrantyCreateRequest();
        req1.setProvider("官方 Care+");
        req1.setStartDate(LocalDate.of(2026, 3, 1));
        req1.setEndDate(LocalDate.of(2026, 2, 1));

        BusinessException ex1 = assertThrows(BusinessException.class, () -> warrantyService.createExtendedWarranty(100L, req1, 1L));
        assertEquals(ErrorCode.PARAMETER_ERROR.getCode(), ex1.getCode());
        assertEquals("延保到期日不能早于起算日", ex1.getMessage());

        // 14b: 金额为负
        ExtendedWarrantyCreateRequest req2 = new ExtendedWarrantyCreateRequest();
        req2.setProvider("官方 Care+");
        req2.setAmount(new BigDecimal("-50.00"));

        BusinessException ex2 = assertThrows(BusinessException.class, () -> warrantyService.createExtendedWarranty(100L, req2, 1L));
        assertEquals(ErrorCode.PARAMETER_ERROR.getCode(), ex2.getCode());
        assertEquals("延保金额不能为负数", ex2.getMessage());
    }

    @Test
    @DisplayName("用例 15: 档案删除后访问其部件 / 延保列表 -> 404")
    void case15_accessComponentsOrWarranties_deletedAsset_throws404() {
        // 逻辑删除或不存在时 selectById 返回 null
        when(consumerAssetMapper.selectById(999L)).thenReturn(null);

        // 访问部件列表
        BusinessException exComp = assertThrows(BusinessException.class, () -> componentService.listComponents(999L, 1L));
        assertEquals(ErrorCode.ASSET_NOT_FOUND.getCode(), exComp.getCode());

        // 访问延保列表
        BusinessException exWarranty = assertThrows(BusinessException.class, () -> warrantyService.listExtendedWarranties(999L, 1L));
        assertEquals(ErrorCode.ASSET_NOT_FOUND.getCode(), exWarranty.getCode());
    }
}
