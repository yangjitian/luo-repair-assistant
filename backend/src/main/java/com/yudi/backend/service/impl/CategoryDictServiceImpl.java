package com.yudi.backend.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yudi.backend.entity.CategoryDict;
import com.yudi.backend.mapper.CategoryDictMapper;
import com.yudi.backend.service.CategoryDictService;
import com.yudi.backend.vo.CategoryVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 消费者品类只读字典服务实现。
 */
@Service
@RequiredArgsConstructor
public class CategoryDictServiceImpl implements CategoryDictService {

    private final CategoryDictMapper categoryDictMapper;

    @Override
    public List<CategoryVO> listEnabledCategories() {
        List<CategoryDict> list = categoryDictMapper.selectList(
                new LambdaQueryWrapper<CategoryDict>()
                        .eq(CategoryDict::getEnabled, true)
                        .orderByAsc(CategoryDict::getSortOrder)
                        .orderByAsc(CategoryDict::getCode)
        );
        if (list == null || list.isEmpty()) {
            return List.of();
        }
        return list.stream()
                .map(c -> new CategoryVO(c.getCode(), c.getName()))
                .toList();
    }
}
