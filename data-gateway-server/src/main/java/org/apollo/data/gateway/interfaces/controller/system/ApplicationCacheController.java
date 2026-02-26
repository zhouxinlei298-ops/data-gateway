package org.apollo.data.gateway.interfaces.controller.system;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.system.ApplicationCacheService;
import org.apollo.data.gateway.domain.model.dto.openapi.ApplicationCacheDTO;
import org.apollo.data.gateway.domain.model.vo.system.CacheDataVO;
import org.apollo.data.gateway.domain.model.vo.system.CacheKeyVO;
import org.phoenix.annotation.response.Response;
import org.phoenix.core.entity.cache.CacheExpireKey;
import org.phoenix.log.annotation.HttpRequestLog;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import javax.validation.Valid;

/**
 * description: 缓存接口管理
 *
 * @author zhouxinlei
 * @since 2024-10-09 10:20:23
 */
@Slf4j
@Response
@RestController
@RequestMapping("/admin/application-cache")
@Valid
@Api(tags = {"缓存接口管理"})
public class ApplicationCacheController {

    @Resource
    private ApplicationCacheService applicationCacheService;

    @ApiOperation(value = "查询缓存key分页列表")
    @HttpRequestLog(value = "查询缓存key分页列表")
    @PostMapping("/page")
    public Page<CacheExpireKey> findKeyPage(@RequestParam(value = "current") Integer current,
                                            @RequestParam(value = "size") Integer size,
                                            @RequestBody ApplicationCacheDTO applicationCacheDto) {
        return applicationCacheService.findKeyPage(current, size, applicationCacheDto.getKey());
    }

    @ApiOperation(value = "删除缓存key")
    @HttpRequestLog(value = "删除缓存key")
    @DeleteMapping("/delKey")
    public boolean delKey(@RequestParam(value = "key") String key) {
        return applicationCacheService.delKey(key);
    }

    @ApiOperation(value = "删除所有缓存")
    @HttpRequestLog(value = "删除所有缓存")
    @DeleteMapping("/flushDb")
    public boolean flushDb() {
        return applicationCacheService.flushDb();
    }
}
