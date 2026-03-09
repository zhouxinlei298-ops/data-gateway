package org.apollo.data.gateway.interfaces.controller.system;

import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.system.WorkspaceService;
import org.apollo.data.gateway.domain.model.vo.system.WorkspaceVO;
import org.phoenix.annotation.response.Response;
import org.phoenix.log.annotation.HttpRequestLog;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * description:  工作台管理
 *
 * @author zhouxinlei
 * @version 1.0
 * @since 2026-03-09 09:46:45
 */
@Slf4j
@Response
@RestController
@RequestMapping("/admin/workspace")
@Api(tags = {"工作台管理"})
@RequiredArgsConstructor
public class WorkspaceController {

    private final WorkspaceService workspaceService;

    @ApiOperation(value = "工作台统计查询", httpMethod = "GET", response = WorkspaceVO.class)
    @HttpRequestLog(value = "工作台统计查询")
    @GetMapping("/count")
    public WorkspaceVO getCount() {
        return workspaceService.getCount();
    }

}
