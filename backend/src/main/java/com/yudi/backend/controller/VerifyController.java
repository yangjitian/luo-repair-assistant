package com.yudi.backend.controller;

import com.yudi.backend.common.BaseResponse;
import com.yudi.backend.common.UserContext;
import com.yudi.backend.dto.PrecheckRequest;
import com.yudi.backend.dto.RedlineCalculateRequest;
import com.yudi.backend.dto.RedlineCalculationQueryRequest;
import com.yudi.backend.dto.ResaleEstimateRequest;
import com.yudi.backend.dto.UserQuoteCreateRequest;
import com.yudi.backend.dto.UserQuoteQueryRequest;
import com.yudi.backend.dto.VerifyEvaluateRequest;
import com.yudi.backend.dto.VerifyRecordQueryRequest;
import com.yudi.backend.service.RedlineCalculationService;
import com.yudi.backend.service.UserQuoteService;
import com.yudi.backend.service.VerifyService;
import com.yudi.backend.vo.ExclusionOptionVO;
import com.yudi.backend.vo.PageVO;
import com.yudi.backend.vo.PrecheckVO;
import com.yudi.backend.vo.RedlineCalculationVO;
import com.yudi.backend.vo.ResaleAssessmentVO;
import com.yudi.backend.vo.UserQuoteVO;
import com.yudi.backend.vo.VerifyRecordDetailVO;
import com.yudi.backend.vo.VerifyRecordExportVO;
import com.yudi.backend.vo.VerifyRecordVO;
import com.yudi.backend.vo.VerifyResultVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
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
@Tag(name = "保修核验", description = "确定性六级保修核验、事实确认单题目、核验历史记录与详情、经济性红线计算与用户报价")
@RestController
@RequestMapping("/api/v1/verify")
@RequiredArgsConstructor
public class VerifyController {

    private final VerifyService verifyService;
    private final RedlineCalculationService redlineCalculationService;
    private final UserQuoteService userQuoteService;

    @Operation(summary = "实时机型残值预估", description = "选定机型与物损项后即时返回完好基线残值与物损折减后残值，只读不落库")
    @PostMapping("/resale/estimate")
    public BaseResponse<ResaleAssessmentVO> estimateResale(@RequestBody ResaleEstimateRequest request) {
        UserContext.require();
        return BaseResponse.success(verifyService.estimateResale(request));
    }

    @Operation(summary = "执行保修核验", description = "对指定档案与故障部件进行六级保修判定，写入核验记录（只增不改）")
    @PostMapping("/evaluate")
    public BaseResponse<VerifyResultVO> evaluate(@Valid @RequestBody VerifyEvaluateRequest request) {
        Long userId = UserContext.require().userId();
        return BaseResponse.success(verifyService.evaluate(request, userId));
    }

    @Operation(summary = "保修预检", description = "只读预检，按部件分别返回缺失清单，不判级、不写记录、不调用红线")
    @PostMapping("/precheck")
    public BaseResponse<PrecheckVO> precheck(@Valid @RequestBody PrecheckRequest request) {
        Long userId = UserContext.require().userId();
        return BaseResponse.success(verifyService.precheck(request, userId));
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

    @Operation(summary = "导出核验记录快照", description = "按白名单严格裁剪后的结构化数据，供打印友好页渲染，不提供文件下载、不生成分享链接")
    @GetMapping("/records/{id}/export")
    public BaseResponse<VerifyRecordExportVO> getRecordExport(@PathVariable("id") Long id) {
        Long userId = UserContext.require().userId();
        return BaseResponse.success(verifyService.getRecordExport(id, userId));
    }

    @Operation(summary = "删除核验记录", description = "删除当前用户的指定保修核验记录及其子项明细")
    @DeleteMapping("/records/{id}")
    public BaseResponse<Boolean> deleteRecord(@PathVariable("id") Long id) {
        Long userId = UserContext.require().userId();
        verifyService.deleteRecord(id, userId);
        return BaseResponse.success(true);
    }

    @Operation(summary = "计算经济性红线", description = "只计算维修换新经济性比值并写入 redline_calculation 只增表，不调用判级引擎、不新增核验记录")
    @PostMapping("/redline/calculate")
    public BaseResponse<RedlineCalculationVO> calculateRedline(@Valid @RequestBody RedlineCalculateRequest request) {
        Long userId = UserContext.require().userId();
        return BaseResponse.success(redlineCalculationService.calculate(request, userId));
    }

    @Operation(summary = "分页查询红线计算记录", description = "查询指定核验记录的历史红线计算列表")
    @GetMapping("/redline/calculations")
    public BaseResponse<PageVO<RedlineCalculationVO>> pageRedlineCalculations(@Valid @ModelAttribute RedlineCalculationQueryRequest request) {
        Long userId = UserContext.require().userId();
        return BaseResponse.success(redlineCalculationService.pageCalculations(request, userId));
    }

    @Operation(summary = "登记用户自填报价", description = "用户自填实际维修报价（只增），供与官方/价目库参考价并列展示，不进入判级")
    @PostMapping("/quotes")
    public BaseResponse<Long> createQuote(@Valid @RequestBody UserQuoteCreateRequest request) {
        Long userId = UserContext.require().userId();
        return BaseResponse.success(userQuoteService.createQuote(request, userId));
    }

    @Operation(summary = "分页查询用户报价列表", description = "查询指定核验记录登记的用户自填报价列表")
    @GetMapping("/quotes")
    public BaseResponse<PageVO<UserQuoteVO>> pageQuotes(@Valid @ModelAttribute UserQuoteQueryRequest request) {
        Long userId = UserContext.require().userId();
        return BaseResponse.success(userQuoteService.pageQuotes(request, userId));
    }
}
