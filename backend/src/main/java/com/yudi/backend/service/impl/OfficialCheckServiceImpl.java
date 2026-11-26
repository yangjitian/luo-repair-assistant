package com.yudi.backend.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yudi.backend.common.ErrorCode;
import com.yudi.backend.config.AppLogicProperties;
import com.yudi.backend.dto.OfficialCheckCreateRequest;
import com.yudi.backend.dto.OfficialCheckQueryRequest;
import com.yudi.backend.engine.ruletree.OfficialBackfill;
import com.yudi.backend.entity.ConsumerAsset;
import com.yudi.backend.entity.OfficialCheckRecord;
import com.yudi.backend.enums.ComponentType;
import com.yudi.backend.enums.OfficialCheckResultStatus;
import com.yudi.backend.enums.OfficialCheckSource;
import com.yudi.backend.exception.BusinessException;
import com.yudi.backend.exception.ThrowUtils;
import com.yudi.backend.mapper.ConsumerAssetMapper;
import com.yudi.backend.mapper.OfficialCheckRecordMapper;
import com.yudi.backend.service.OfficialCheckService;
import com.yudi.backend.util.TimeUtils;
import com.yudi.backend.vo.OfficialCheckRecordVO;
import com.yudi.backend.vo.PageVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 官方核验回填服务实现（只增不改不删）。
 */
@Service
@RequiredArgsConstructor
public class OfficialCheckServiceImpl implements OfficialCheckService {

    private static final Set<String> ALLOWED_SOURCES = Set.of(
            OfficialCheckSource.OFFICIAL_QUERY_PAGE.name(),
            OfficialCheckSource.OFFICIAL_SERVICE_CALL.name(),
            OfficialCheckSource.RECEIPT.name()
    );

    private static final Set<String> ALLOWED_STATUSES = Set.of(
            OfficialCheckResultStatus.COVERED.name(),
            OfficialCheckResultStatus.EXPIRED.name(),
            OfficialCheckResultStatus.NOT_FOUND.name(),
            OfficialCheckResultStatus.OTHER.name()
    );

    private static final Set<String> ALLOWED_SCOPES = Set.of(
            "WHOLE", "MAINBOARD", "PANEL", "BATTERY", "ADAPTER", "CHARGING_CASE", "EARBUD_UNIT"
    );

    private final OfficialCheckRecordMapper recordMapper;
    private final ConsumerAssetMapper assetMapper;
    private final AppLogicProperties logicProperties;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(OfficialCheckCreateRequest req, Long userId) {
        ThrowUtils.throwIf(req == null, ErrorCode.PARAMETER_NULL, "请求参数不能为空");
        ThrowUtils.throwIf(userId == null, ErrorCode.NOT_LOGIN);

        // 1. 值域校验（DTO/Service 双重拦截在 DB 之前，防 ck_* 冒 500）
        String checkSource = req.getCheckSource() != null ? req.getCheckSource().trim() : "";
        if (!ALLOWED_SOURCES.contains(checkSource)) {
            throw new BusinessException(ErrorCode.PARAMETER_INVALID, "非法的核实来源: " + req.getCheckSource());
        }

        String resultStatus = req.getResultStatus() != null ? req.getResultStatus().trim() : "";
        if (!ALLOWED_STATUSES.contains(resultStatus)) {
            throw new BusinessException(ErrorCode.PARAMETER_INVALID, "非法的核实结果状态: " + req.getResultStatus());
        }

        String scopeComponent = req.getScopeComponent() != null ? req.getScopeComponent().trim() : "";
        if (!ALLOWED_SCOPES.contains(scopeComponent)) {
            throw new BusinessException(ErrorCode.PARAMETER_INVALID, "非法的核验范围（仅限 7 值枚举）: " + req.getScopeComponent());
        }

        LocalDate checkedOn = req.getCheckedOn();
        if (checkedOn == null) {
            throw new BusinessException(ErrorCode.PARAMETER_INVALID, "核对日期不能为空");
        }
        if (checkedOn.isAfter(TimeUtils.today())) {
            throw new BusinessException(ErrorCode.PARAMETER_INVALID, "核实日期不得晚于今天");
        }

        if (StrUtil.isNotBlank(req.getNote()) && req.getNote().length() > 200) {
            throw new BusinessException(ErrorCode.PARAMETER_INVALID, "备注说明最多200字");
        }

        // 2. 档案归属与状态校验
        ConsumerAsset asset = assetMapper.selectById(req.getAssetId());
        if (asset == null || (asset.getIsDeleted() != null && asset.getIsDeleted() == 1)) {
            throw new BusinessException(ErrorCode.ASSET_NOT_FOUND, "资产不存在");
        }
        if (!userId.equals(asset.getUserId())) {
            throw new BusinessException(ErrorCode.NO_PERMISSION, "无权操作该资产");
        }
        if ("SOLD".equalsIgnoreCase(asset.getServiceStatus()) || "SCRAPPED".equalsIgnoreCase(asset.getServiceStatus())) {
            throw new BusinessException(ErrorCode.ASSET_STATUS_INVALID, "已售出或已报废资产不可登记回填");
        }

        // 3. 构建关键字段快照（品牌、型号、品类、地区、各类日期、来源类型；不含序列号掩码与凭证号）
        Map<String, Object> basisSnapshot = buildBasisSnapshot(asset);

        // 4. 只增插入
        OfficialCheckRecord record = new OfficialCheckRecord();
        record.setAssetId(asset.getId());
        record.setUserId(userId);
        record.setCheckSource(checkSource);
        record.setResultStatus(resultStatus);
        record.setScopeComponent(scopeComponent);
        record.setOfficialExpiryDate(req.getOfficialExpiryDate());
        record.setCheckedOn(checkedOn);
        record.setNote(req.getNote());
        record.setBasisSnapshot(basisSnapshot);

        recordMapper.insert(record);
        return record.getId();
    }

    @Override
    public PageVO<OfficialCheckRecordVO> page(OfficialCheckQueryRequest req, Long userId) {
        ThrowUtils.throwIf(req == null, ErrorCode.PARAMETER_NULL);
        ThrowUtils.throwIf(userId == null, ErrorCode.NOT_LOGIN);

        // 档案归属校验
        ConsumerAsset asset = assetMapper.selectById(req.getAssetId());
        if (asset == null || (asset.getIsDeleted() != null && asset.getIsDeleted() == 1) || !userId.equals(asset.getUserId())) {
            throw new BusinessException(ErrorCode.ASSET_NOT_FOUND, "资产不存在");
        }

        long pageNum = req.getPageNum() != null && req.getPageNum() > 0 ? req.getPageNum() : 1L;
        long pageSize = req.getPageSize() != null && req.getPageSize() > 0 ? req.getPageSize() : 10L;

        LambdaQueryWrapper<OfficialCheckRecord> wrapper = new LambdaQueryWrapper<OfficialCheckRecord>()
                .eq(OfficialCheckRecord::getAssetId, req.getAssetId())
                .eq(OfficialCheckRecord::getUserId, userId);

        if (StrUtil.isNotBlank(req.getScopeComponent())) {
            wrapper.eq(OfficialCheckRecord::getScopeComponent, req.getScopeComponent().trim());
        }

        // 按 checked_on 倒序，同日按 id 倒序
        wrapper.orderByDesc(OfficialCheckRecord::getCheckedOn)
                .orderByDesc(OfficialCheckRecord::getId);

        Page<OfficialCheckRecord> page = new Page<>(pageNum, pageSize);
        Page<OfficialCheckRecord> pageResult = recordMapper.selectPage(page, wrapper);
        Page<OfficialCheckRecord> finalPage = pageResult != null ? pageResult : page;

        List<OfficialCheckRecordVO> vos = finalPage.getRecords().stream()
                .map(r -> toVO(r, asset, TimeUtils.today()))
                .toList();

        return new PageVO<>(vos, finalPage.getTotal(), finalPage.getCurrent(), finalPage.getSize());
    }

    @Override
    public OfficialCheckRecordVO getById(Long id, Long userId) {
        ThrowUtils.throwIf(id == null, ErrorCode.PARAMETER_NULL);
        ThrowUtils.throwIf(userId == null, ErrorCode.NOT_LOGIN);

        OfficialCheckRecord record = recordMapper.selectById(id);
        if (record == null || !userId.equals(record.getUserId())) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "回填记录不存在");
        }

        ConsumerAsset asset = assetMapper.selectById(record.getAssetId());
        return toVO(record, asset, TimeUtils.today());
    }

    @Override
    public OfficialBackfill findLatestBackfill(ConsumerAsset asset, ComponentType faultComponent, LocalDate reportDate) {
        if (asset == null || faultComponent == null) {
            return null;
        }

        String scope = faultComponent.name();
        if (!ALLOWED_SCOPES.contains(scope)) {
            // 字典外部件或不在 7 值枚举内：暂不支持回填
            return null;
        }

        LocalDate baseDate = reportDate != null ? reportDate : TimeUtils.today();

        // 仅查对应 asset_id 与 scope_component，按 checked_on 倒序、同日 id 倒序取最新一条
        List<OfficialCheckRecord> records = recordMapper.selectList(
                new LambdaQueryWrapper<OfficialCheckRecord>()
                        .eq(OfficialCheckRecord::getAssetId, asset.getId())
                        .eq(OfficialCheckRecord::getScopeComponent, scope)
                        .orderByDesc(OfficialCheckRecord::getCheckedOn)
                        .orderByDesc(OfficialCheckRecord::getId)
                        .last("LIMIT 1")
        );

        if (records == null || records.isEmpty()) {
            return null;
        }

        OfficialCheckRecord record = records.get(0);
        ValidityResult validity = evaluateValidity(record, asset, scope, baseDate);

        Boolean inWarranty = null;
        if (OfficialCheckResultStatus.COVERED.name().equalsIgnoreCase(record.getResultStatus())) {
            inWarranty = Boolean.TRUE;
        } else if (OfficialCheckResultStatus.EXPIRED.name().equalsIgnoreCase(record.getResultStatus())) {
            inWarranty = Boolean.FALSE;
        }

        return new OfficialBackfill(
                record.getId(),
                record.getCheckSource(),
                record.getResultStatus(),
                record.getOfficialExpiryDate(),
                inWarranty,
                record.getScopeComponent(),
                record.getCheckedOn(),
                validity.isValid(),
                validity.invalidReason()
        );
    }

    /**
     * 四项有效性判定（范围一致性、状态有效性、时效性、关键字段未漂移）。
     */
    private ValidityResult evaluateValidity(OfficialCheckRecord record, ConsumerAsset asset, String targetScope, LocalDate baseDate) {
        // 1. 范围一致性
        if (targetScope != null && !targetScope.equalsIgnoreCase(record.getScopeComponent())) {
            return new ValidityResult(false, "SCOPE_MISMATCH");
        }

        // 2. 状态非 OTHER
        if (OfficialCheckResultStatus.OTHER.name().equalsIgnoreCase(record.getResultStatus())) {
            return new ValidityResult(false, "RESULT_STATUS_OTHER");
        }

        // 3. 快照一致性检查
        if (asset != null && !isSnapshotMatching(record.getBasisSnapshot(), asset)) {
            return new ValidityResult(false, "BASIS_MISMATCH");
        }

        // 4. 时效性（backfillValidDays 默认 90 天）
        int validDays = (logicProperties != null && logicProperties.getBackfillValidDays() != null)
                ? logicProperties.getBackfillValidDays() : 90;

        if (record.getCheckedOn() == null) {
            return new ValidityResult(false, "EXPIRED");
        }
        long daysDiff = ChronoUnit.DAYS.between(record.getCheckedOn(), baseDate);
        if (daysDiff < 0 || daysDiff > validDays) {
            return new ValidityResult(false, "EXPIRED");
        }

        return new ValidityResult(true, null);
    }

    private boolean isSnapshotMatching(Map<String, Object> snapshot, ConsumerAsset asset) {
        if (snapshot == null || snapshot.isEmpty()) {
            return false;
        }
        if (!matchString(snapshot.get("brandName"), asset.getBrandName())) return false;
        if (!matchString(snapshot.get("modelExact"), asset.getModelExact())) return false;
        if (!matchString(snapshot.get("categoryCode"), asset.getCategoryCode())) return false;
        if (!matchString(snapshot.get("salesRegion"), asset.getSalesRegion())) return false;
        if (!matchString(snapshot.get("sourceType"), asset.getSourceType())) return false;
        if (!matchDate(snapshot.get("purchaseDate"), asset.getPurchaseDate())) return false;
        if (!matchDate(snapshot.get("receiveDate"), asset.getReceiveDate())) return false;
        if (!matchDate(snapshot.get("invoiceDate"), asset.getInvoiceDate())) return false;
        if (!matchDate(snapshot.get("activationDate"), asset.getActivationDate())) return false;
        return true;
    }

    private boolean matchString(Object val1, Object val2) {
        String s1 = val1 != null ? val1.toString().trim() : "";
        String s2 = val2 != null ? val2.toString().trim() : "";
        return s1.equalsIgnoreCase(s2);
    }

    private boolean matchDate(Object snapDate, LocalDate assetDate) {
        String s1 = snapDate != null ? snapDate.toString().trim() : "";
        String s2 = assetDate != null ? assetDate.toString().trim() : "";
        return s1.equals(s2);
    }

    private Map<String, Object> buildBasisSnapshot(ConsumerAsset asset) {
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("brandName", asset.getBrandName());
        snapshot.put("modelExact", asset.getModelExact());
        snapshot.put("categoryCode", asset.getCategoryCode());
        snapshot.put("salesRegion", asset.getSalesRegion());
        snapshot.put("purchaseDate", asset.getPurchaseDate() != null ? asset.getPurchaseDate().toString() : null);
        snapshot.put("receiveDate", asset.getReceiveDate() != null ? asset.getReceiveDate().toString() : null);
        snapshot.put("invoiceDate", asset.getInvoiceDate() != null ? asset.getInvoiceDate().toString() : null);
        snapshot.put("activationDate", asset.getActivationDate() != null ? asset.getActivationDate().toString() : null);
        snapshot.put("sourceType", asset.getSourceType());
        return snapshot;
    }

    private OfficialCheckRecordVO toVO(OfficialCheckRecord record, ConsumerAsset asset, LocalDate baseDate) {
        ValidityResult validity = evaluateValidity(record, asset, record.getScopeComponent(), baseDate);

        String sourceDesc = Arrays.stream(OfficialCheckSource.values())
                .filter(s -> s.name().equalsIgnoreCase(record.getCheckSource()))
                .map(OfficialCheckSource::getDescription)
                .findFirst()
                .orElse(record.getCheckSource());

        String statusDesc = Arrays.stream(OfficialCheckResultStatus.values())
                .filter(s -> s.name().equalsIgnoreCase(record.getResultStatus()))
                .map(OfficialCheckResultStatus::getDescription)
                .findFirst()
                .orElse(record.getResultStatus());

        return OfficialCheckRecordVO.builder()
                .id(record.getId())
                .assetId(record.getAssetId())
                .userId(record.getUserId())
                .checkSource(record.getCheckSource())
                .checkSourceDesc(sourceDesc)
                .resultStatus(record.getResultStatus())
                .resultStatusDesc(statusDesc)
                .scopeComponent(record.getScopeComponent())
                .officialExpiryDate(record.getOfficialExpiryDate())
                .checkedOn(record.getCheckedOn())
                .note(record.getNote())
                .basisSnapshot(record.getBasisSnapshot())
                .isValid(validity.isValid())
                .invalidReason(validity.invalidReason())
                .createdAt(record.getCreatedAt())
                .updatedAt(record.getUpdatedAt())
                .build();
    }

    private record ValidityResult(boolean isValid, String invalidReason) {
    }
}
