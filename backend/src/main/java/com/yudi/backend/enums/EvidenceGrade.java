package com.yudi.backend.enums;

import lombok.Getter;

/**
 * 资产核验依据可信度/证据等级枚举。
 * 顺序：SELF_REPORTED < PROOF_DECLARED < OFFICIAL_BACKFILLED
 */
@Getter
public enum EvidenceGrade {

    SELF_REPORTED("用户自填信息", 1),
    PROOF_DECLARED("已声明购机凭证", 2),
    OFFICIAL_BACKFILLED("官方数据回填", 3);

    private final String description;
    private final int rank;

    EvidenceGrade(String description, int rank) {
        this.description = description;
        this.rank = rank;
    }
}
