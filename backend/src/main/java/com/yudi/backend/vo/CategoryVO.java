package com.yudi.backend.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 消费者品类字典项 VO。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CategoryVO {

    private String code;

    private String name;
}
