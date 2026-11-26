package com.yudi.backend.dto;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 验证 AssetCreateRequest 和 AssetUpdateRequest 的 DTO 参数校验：
 * 销售地区 (salesRegion)、凭证类型 (proofType)、来源类型 (sourceType) 必须有 @Pattern 枚举域校验，
 * 避免非法入参穿透到数据库引发 CHECK 约束异常。
 */
class AssetDtoValidationTest {

    private static Validator validator;

    @BeforeAll
    static void setUp() {
        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    @Test
    @DisplayName("AssetCreateRequest 必须拒绝非法的 salesRegion, proofType, sourceType")
    void assetCreateRequest_shouldRejectInvalidEnums() {
        AssetCreateRequest req = new AssetCreateRequest();
        req.setCategoryCode("PHONE");
        req.setBrandName("Apple");
        req.setSalesRegion("INVALID_REGION");
        req.setProofType("INVALID_PROOF");
        req.setSourceType("INVALID_SOURCE");

        Set<ConstraintViolation<AssetCreateRequest>> violations = validator.validate(req);
        assertFalse(violations.isEmpty(), "非法枚举值必须触发校验违规");

        boolean hasRegionError = violations.stream().anyMatch(v -> "salesRegion".equals(v.getPropertyPath().toString()));
        boolean hasProofError = violations.stream().anyMatch(v -> "proofType".equals(v.getPropertyPath().toString()));
        boolean hasSourceError = violations.stream().anyMatch(v -> "sourceType".equals(v.getPropertyPath().toString()));

        assertTrue(hasRegionError, "salesRegion 必须校验合法枚举域");
        assertTrue(hasProofError, "proofType 必须校验合法枚举域");
        assertTrue(hasSourceError, "sourceType 必须校验合法枚举域");
    }

    @Test
    @DisplayName("AssetUpdateRequest 必须拒绝非法的 salesRegion, proofType, sourceType")
    void assetUpdateRequest_shouldRejectInvalidEnums() {
        AssetUpdateRequest req = new AssetUpdateRequest();
        req.setCategoryCode("PHONE");
        req.setBrandName("Apple");
        req.setSalesRegion("INVALID_REGION");
        req.setProofType("INVALID_PROOF");
        req.setSourceType("INVALID_SOURCE");

        Set<ConstraintViolation<AssetUpdateRequest>> violations = validator.validate(req);
        assertFalse(violations.isEmpty(), "非法枚举值必须触发校验违规");

        boolean hasRegionError = violations.stream().anyMatch(v -> "salesRegion".equals(v.getPropertyPath().toString()));
        boolean hasProofError = violations.stream().anyMatch(v -> "proofType".equals(v.getPropertyPath().toString()));
        boolean hasSourceError = violations.stream().anyMatch(v -> "sourceType".equals(v.getPropertyPath().toString()));

        assertTrue(hasRegionError, "salesRegion 必须校验合法枚举域");
        assertTrue(hasProofError, "proofType 必须校验合法枚举域");
        assertTrue(hasSourceError, "sourceType 必须校验合法枚举域");
    }
}
