package com.yudi.backend.engine.ruletree;

import com.yudi.backend.enums.ComponentType;

/**
 * 规则快照中的部件月数定义。
 */
public record ComponentMonths(
        ComponentType componentType,
        Integer warrantyMonths
) {}
