package com.yudi.backend.service;

import com.yudi.backend.dto.AdminModelImportRequest;
import com.yudi.backend.dto.AdminModelQueryRequest;
import com.yudi.backend.dto.AdminModelSaveRequest;
import com.yudi.backend.vo.AdminModelDetailVO;
import com.yudi.backend.vo.AdminModelImportResultVO;
import com.yudi.backend.vo.AdminModelVO;
import com.yudi.backend.vo.PageVO;

import java.util.List;

/**
 * 管理端机型与备件报价库服务接口。
 */
public interface AdminModelService {

    PageVO<AdminModelVO> pageModels(AdminModelQueryRequest request);

    AdminModelDetailVO getModelDetail(String modelId);

    String createModel(AdminModelSaveRequest request, Long operatorId);

    void updateModel(String modelId, AdminModelSaveRequest request, Long operatorId);

    void toggleStatus(String modelId, String status, Long operatorId);

    void softDeleteModel(String modelId, Long operatorId);

    AdminModelImportResultVO importModels(AdminModelImportRequest request, Long operatorId);

    List<AdminModelDetailVO> exportModels(AdminModelQueryRequest request);
}
