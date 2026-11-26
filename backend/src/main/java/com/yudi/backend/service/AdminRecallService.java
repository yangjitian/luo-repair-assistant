package com.yudi.backend.service;

import com.yudi.backend.dto.AdminRecallSaveRequest;
import com.yudi.backend.vo.RecallProgramVO;

import java.util.List;

public interface AdminRecallService {

    List<RecallProgramVO> listRecalls(String brand, String faultComponent, Boolean enabled, String keyword);

    Long createRecall(AdminRecallSaveRequest request, Long operatorId);

    void updateRecall(Long id, AdminRecallSaveRequest request, Long operatorId);

    void toggleEnabled(Long id, boolean enabled, Long operatorId);

    void deleteRecall(Long id, Long operatorId);
}
