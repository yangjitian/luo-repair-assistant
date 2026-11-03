package com.yudi.backend.controller.admin;

import com.yudi.backend.common.BaseResponse;
import com.yudi.backend.common.UserContext;
import com.yudi.backend.dto.AdminChannelQueryRequest;
import com.yudi.backend.dto.AdminChannelSaveRequest;
import com.yudi.backend.service.AdminOfficialChannelService;
import com.yudi.backend.vo.AdminChannelDetailVO;
import com.yudi.backend.vo.AdminChannelVO;
import com.yudi.backend.vo.PageVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理员官方渠道与价目控制器。
 *
 * <p>路径以 {@code AGENTS.md} §6 的接口草案为唯一口径。曾短暂存在过
 * {@code /api/v1/admin/channels} 的别名，那是前端路径写错时的临时妥协，
 * 已随前端改正一并移除：两套路径会让 Swagger 出现重复端点，
 * 也让后来者无法判断哪个是契约。
 */
@RestController
@RequestMapping("/api/v1/admin/official-channels")
@RequiredArgsConstructor
public class AdminOfficialChannelController {

    private final AdminOfficialChannelService channelService;

    @GetMapping
    public BaseResponse<PageVO<AdminChannelVO>> pageChannels(@ModelAttribute AdminChannelQueryRequest req) {
        return BaseResponse.success(channelService.pageChannels(req));
    }

    @GetMapping("/{id}")
    public BaseResponse<AdminChannelDetailVO> getChannelDetail(@PathVariable Long id) {
        return BaseResponse.success(channelService.getChannelDetail(id));
    }

    @PostMapping
    public BaseResponse<Long> createChannel(@Valid @RequestBody AdminChannelSaveRequest req) {
        Long userId = UserContext.require().userId();
        Long channelId = channelService.createChannel(req, userId);
        return BaseResponse.success(channelId);
    }

    @PutMapping("/{id}")
    public BaseResponse<Void> updateChannel(@PathVariable Long id, @Valid @RequestBody AdminChannelSaveRequest req) {
        Long userId = UserContext.require().userId();
        channelService.updateChannel(id, req, userId);
        return BaseResponse.success(null);
    }

    @DeleteMapping("/{id}")
    public BaseResponse<Void> deleteChannel(@PathVariable Long id) {
        Long userId = UserContext.require().userId();
        channelService.deleteChannel(id, userId);
        return BaseResponse.success(null);
    }
}
