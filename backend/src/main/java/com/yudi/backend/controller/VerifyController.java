package com.yudi.backend.controller;

import com.yudi.backend.common.BaseResponse;
import com.yudi.backend.common.UserContext;
import com.yudi.backend.dto.VerifyEvaluateRequest;
import com.yudi.backend.dto.VerifyRecordQueryRequest;
import com.yudi.backend.service.VerifyService;
import com.yudi.backend.vo.ExclusionOptionVO;
import com.yudi.backend.vo.PageVO;
import com.yudi.backend.vo.VerifyRecordDetailVO;
import com.yudi.backend.vo.VerifyRecordVO;
import com.yudi.backend.vo.VerifyResultVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 消费者保修核验控制器。
 * 遵循阿里三层规范：只做取 userId、参数校验、调用 service、包装 BaseResponse，零判定业务逻辑。
 */
@Tag(name = "保修核验", description = "确定性六级保修核验、事实确认单题目、核验历史记录与详情")
@RestController
@RequestMapping("/api/v1/verify")
@RequiredArgsConstructor
public class VerifyController {

    private final VerifyService verifyService;

    @Operation(summary = "执行保修核验", description = "对指定档案与故障部件进行六级保修判定，写入核验记录（只增不改）")
    @PostMapping("/evaluate")
    public BaseResponse<VerifyResultVO> evaluate(@Valid @RequestBody VerifyEvaluateRequest request) {
        Long userId = UserContext.require().userId();
        return BaseResponse.success(verifyService.evaluate(request, userId));
    }

    @Operation(summary = "获取事实确认单题目", description = "根据档案与故障部件获取命中规则定义的免责排除条件列表，不修改任何数据")
    @GetMapping("/exclusions")
    public BaseResponse<List<ExclusionOptionVO>> listExclusions(
            @RequestParam("assetId") Long assetId,
            @RequestParam("faultComponent") String faultComponent) {
        Long userId = UserContext.require().userId();
        return BaseResponse.success(verifyService.listExclusions(assetId, faultComponent, userId));
    }

    @Operation(summary = "分页查询核验记录", description = "查询当前用户的保修核验轻量历史记录，支持按档案筛选")
    @GetMapping("/records")
    public BaseResponse<PageVO<VerifyRecordVO>> pageRecords(@Valid @ModelAttribute VerifyRecordQueryRequest request) {
        Long userId = UserContext.require().userId();
        return BaseResponse.success(verifyService.pageRecords(request, userId));
    }

    @Operation(summary = "查询核验记录详情", description = "查询单条保修核验的完整审计快照与证据包，他人记录返回 404")
    @GetMapping("/records/{id}")
    public BaseResponse<VerifyRecordDetailVO> getRecord(@PathVariable("id") Long id) {
        Long userId = UserContext.require().userId();
        return BaseResponse.success(verifyService.getRecord(id, userId));
    }
}
