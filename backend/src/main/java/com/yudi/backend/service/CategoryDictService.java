package com.yudi.backend.service;

import com.yudi.backend.vo.CategoryVO;

import java.util.List;

/**
 * 消费者品类只读字典服务接口。
 */
public interface CategoryDictService {

    /**
     * 查询所有启用的品类字典项列表。
     *
     * @return 启用品类列表
     */
    List<CategoryVO> listEnabledCategories();
}
