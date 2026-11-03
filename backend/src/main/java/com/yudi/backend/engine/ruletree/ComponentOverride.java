package com.yudi.backend.engine.ruletree;

import com.yudi.backend.enums.ComponentType;

import java.time.LocalDate;

/**
 * 档案部件覆盖意图不可变记录。
 */
public record ComponentOverride(
        ComponentType componentType,
        Integer warrantyMonths,
        LocalDate customExpiryDate
) {}
