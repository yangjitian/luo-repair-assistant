package com.yudi.backend.controller;

import com.yudi.backend.common.BaseResponse;
import com.yudi.backend.common.UserContext;
import com.yudi.backend.dto.OfficialCheckCreateRequest;
import com.yudi.backend.dto.OfficialCheckQueryRequest;
import com.yudi.backend.service.OfficialCheckService;
import com.yudi.backend.vo.OfficialCheckRecordVO;
import com.yudi.backend.vo.PageVO;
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
import org.springframework.web.bind.annotation.RestController;

/**
 * 官方核实回填控制器。
 * 登记官方售后核验结果与回填记录，记录只增不改不删。
 */
@Tag(name = "官方核实回填", description = "用户登记官方售后核验结果与回填记录，用于核验比对与留痕")
@RestController
@RequestMapping("/api/v1/official-checks")
@RequiredArgsConstructor
public class OfficialCheckController {

    private final OfficialCheckService officialCheckService;

    @Operation(summary = "登记官方核实回填（只增）", description = "登记一次官方查询或客服核验结果，附带关键字段快照")
    @PostMapping
    public BaseResponse<Long> createOfficialCheck(@Valid @RequestBody OfficialCheckCreateRequest req) {
        Long userId = UserContext.require().userId();
        Long recordId = officialCheckService.create(req, userId);
        return BaseResponse.success(recordId);
    }

    @Operation(summary = "分页查询回填记录", description = "查询指定资产的历史官方核实回填列表（按日期倒序）")
    @GetMapping
    public BaseResponse<PageVO<OfficialCheckRecordVO>> pageOfficialChecks(@Valid @ModelAttribute OfficialCheckQueryRequest req) {
        Long userId = UserContext.require().userId();
        PageVO<OfficialCheckRecordVO> page = officialCheckService.page(req, userId);
        return BaseResponse.success(page);
    }

    @Operation(summary = "查询单条回填详情", description = "查询指定回填记录的快照与有效性信息（他人记录返回 404）")
    @GetMapping("/{id}")
    public BaseResponse<OfficialCheckRecordVO> getOfficialCheck(@PathVariable Long id) {
        Long userId = UserContext.require().userId();
        OfficialCheckRecordVO vo = officialCheckService.getById(id, userId);
        return BaseResponse.success(vo);
    }
}
