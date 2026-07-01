package org.apollo.data.gateway.interfaces.controller.system;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.sparkzxl.core.entity.cache.CacheExpireKey;
import com.github.sparkzxl.log.annotation.HttpRequestLog;
import com.github.sparkzxl.web.annotation.ResponseResult;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.system.ApplicationCacheService;
import org.apollo.data.gateway.domain.model.dto.openapi.ApplicationCacheDTO;
import org.springframework.web.bind.annotation.*;

/**
 * description: 缓存接口管理
 *
 * @author zhouxinlei
 * @since 2024-10-09 10:20:23
 */
@Slf4j
@ResponseResult
@RestController
@RequestMapping("/admin/application-cache")
@Valid
@Tag(name = "缓存接口管理")
public class ApplicationCacheController {

    @Resource
    private ApplicationCacheService applicationCacheService;

    @Operation(summary = "查询缓存key分页列表")
    @HttpRequestLog(value = "查询缓存key分页列表")
    @PostMapping("/page")
    public Page<CacheExpireKey> findKeyPage(@RequestParam(value = "current") Integer current,
                                            @RequestParam(value = "size") Integer size,
                                            @RequestBody ApplicationCacheDTO applicationCacheDto) {
        return applicationCacheService.findKeyPage(current, size, applicationCacheDto.getKey());
    }

    @Operation(summary = "删除缓存key")
    @HttpRequestLog(value = "删除缓存key")
    @DeleteMapping("/delKey")
    public boolean delKey(@RequestParam(value = "key") String key) {
        return applicationCacheService.delKey(key);
    }

    @Operation(summary = "按缓存key模糊清理缓存")
    @HttpRequestLog(value = "按缓存key模糊清理缓存")
    @DeleteMapping("/clearByKey")
    public boolean clearByKey(@RequestParam(value = "key") String key) {
        return applicationCacheService.clearByKey(key);
    }
}
