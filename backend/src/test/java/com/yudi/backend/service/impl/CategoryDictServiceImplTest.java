package com.yudi.backend.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yudi.backend.entity.CategoryDict;
import com.yudi.backend.mapper.CategoryDictMapper;
import com.yudi.backend.vo.CategoryVO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * 消费者品类只读字典服务单测（纯 Mockito，不连库）。
 */
@ExtendWith(MockitoExtension.class)
class CategoryDictServiceImplTest {

    @Mock
    private CategoryDictMapper categoryDictMapper;

    @InjectMocks
    private CategoryDictServiceImpl categoryDictService;

    @Test
    @DisplayName("查询启用品类字典成功")
    void testListEnabledCategoriesSuccess() {
        CategoryDict c1 = new CategoryDict();
        c1.setCode("PHONE");
        c1.setName("智能手机");
        c1.setEnabled(true);
        c1.setSortOrder(1);

        CategoryDict c2 = new CategoryDict();
        c2.setCode("TABLET");
        c2.setName("平板电脑");
        c2.setEnabled(true);
        c2.setSortOrder(2);

        when(categoryDictMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(c1, c2));

        List<CategoryVO> result = categoryDictService.listEnabledCategories();

        assertNotNull(result);
        assertEquals(2, result.size());
        assertEquals("PHONE", result.get(0).getCode());
        assertEquals("智能手机", result.get(0).getName());
        assertEquals("TABLET", result.get(1).getCode());
        assertEquals("平板电脑", result.get(1).getName());
    }

    @Test
    @DisplayName("字典为空时返回空列表")
    void testListEnabledCategoriesEmpty() {
        when(categoryDictMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(Collections.emptyList());

        List<CategoryVO> result = categoryDictService.listEnabledCategories();

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }
}
