package com.yudi.backend.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * 验证核心业务实体的可空字段必须配置 updateStrategy = FieldStrategy.ALWAYS，
 * 否则 MyBatis-Plus 的 updateById 默认忽略 null，导致可空字段无法清空，
 * 甚至破坏诸如 ck_asset_component_warranty 等互斥 CHECK 约束。
 */
class EntityFieldUpdateStrategyTest {

    @Test
    @DisplayName("AssetComponent 的 warrantyMonths 与 customExpiryDate 互斥字段更新必须允许更新为 null")
    void assetComponent_warrantyFields_mustHaveAlwaysUpdateStrategy() throws NoSuchFieldException {
        Field wmField = AssetComponent.class.getDeclaredField("warrantyMonths");
        TableField wmAnnotation = wmField.getAnnotation(TableField.class);
        assertNotNull(wmAnnotation, "AssetComponent.warrantyMonths 缺失 @TableField 注解");
        assertEquals(FieldStrategy.ALWAYS, wmAnnotation.updateStrategy(),
                "AssetComponent.warrantyMonths 必须配置 updateStrategy = FieldStrategy.ALWAYS 以支持置空互斥");

        Field cedField = AssetComponent.class.getDeclaredField("customExpiryDate");
        TableField cedAnnotation = cedField.getAnnotation(TableField.class);
        assertNotNull(cedAnnotation, "AssetComponent.customExpiryDate 缺失 @TableField 注解");
        assertEquals(FieldStrategy.ALWAYS, cedAnnotation.updateStrategy(),
                "AssetComponent.customExpiryDate 必须配置 updateStrategy = FieldStrategy.ALWAYS 以支持置空互斥");
    }

    @Test
    @DisplayName("ConsumerAsset 的日期与详情可空字段必须允许更新为 null")
    void consumerAsset_nullableFields_mustHaveAlwaysUpdateStrategy() throws NoSuchFieldException {
        Field receiveDateField = ConsumerAsset.class.getDeclaredField("receiveDate");
        TableField receiveDateAnno = receiveDateField.getAnnotation(TableField.class);
        assertNotNull(receiveDateAnno, "ConsumerAsset.receiveDate 缺失 @TableField 注解");
        assertEquals(FieldStrategy.ALWAYS, receiveDateAnno.updateStrategy(),
                "ConsumerAsset.receiveDate 必须配置 updateStrategy = FieldStrategy.ALWAYS");

        Field invoiceDateField = ConsumerAsset.class.getDeclaredField("invoiceDate");
        TableField invoiceDateAnno = invoiceDateField.getAnnotation(TableField.class);
        assertNotNull(invoiceDateAnno, "ConsumerAsset.invoiceDate 缺失 @TableField 注解");
        assertEquals(FieldStrategy.ALWAYS, invoiceDateAnno.updateStrategy(),
                "ConsumerAsset.invoiceDate 必须配置 updateStrategy = FieldStrategy.ALWAYS");

        Field seriesNameField = ConsumerAsset.class.getDeclaredField("seriesName");
        TableField seriesNameAnno = seriesNameField.getAnnotation(TableField.class);
        assertNotNull(seriesNameAnno, "ConsumerAsset.seriesName 缺失 @TableField 注解");
        assertEquals(FieldStrategy.ALWAYS, seriesNameAnno.updateStrategy());

        Field modelExactField = ConsumerAsset.class.getDeclaredField("modelExact");
        TableField modelExactAnno = modelExactField.getAnnotation(TableField.class);
        assertNotNull(modelExactAnno, "ConsumerAsset.modelExact 缺失 @TableField 注解");
        assertEquals(FieldStrategy.ALWAYS, modelExactAnno.updateStrategy());

        Field serialNoMaskField = ConsumerAsset.class.getDeclaredField("serialNoMask");
        TableField serialNoMaskAnno = serialNoMaskField.getAnnotation(TableField.class);
        assertNotNull(serialNoMaskAnno, "ConsumerAsset.serialNoMask 缺失 @TableField 注解");
        assertEquals(FieldStrategy.ALWAYS, serialNoMaskAnno.updateStrategy());
    }

    @Test
    @DisplayName("WarrantyRule 的 effectiveEndDate 允许置空为长期有效")
    void warrantyRule_effectiveEndDate_mustHaveAlwaysUpdateStrategy() throws NoSuchFieldException {
        Field endField = WarrantyRule.class.getDeclaredField("effectiveEndDate");
        TableField endAnno = endField.getAnnotation(TableField.class);
        assertNotNull(endAnno, "WarrantyRule.effectiveEndDate 缺失 @TableField 注解");
        assertEquals(FieldStrategy.ALWAYS, endAnno.updateStrategy(),
                "WarrantyRule.effectiveEndDate 必须配置 updateStrategy = FieldStrategy.ALWAYS");
    }

    @Test
    @DisplayName("AssetExtendedWarranty 的单号与备注可空字段必须允许更新为 null")
    void assetExtendedWarranty_nullableFields_mustHaveAlwaysUpdateStrategy() throws NoSuchFieldException {
        Field policyNoField = AssetExtendedWarranty.class.getDeclaredField("policyNo");
        TableField policyNoAnno = policyNoField.getAnnotation(TableField.class);
        assertNotNull(policyNoAnno, "AssetExtendedWarranty.policyNo 缺失 @TableField 注解");
        assertEquals(FieldStrategy.ALWAYS, policyNoAnno.updateStrategy());
    }
}
