package org.apollo.data.gateway.domain.service.task;

import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import com.github.sparkzxl.core.util.ArgumentAssert;
import lombok.RequiredArgsConstructor;
import org.apollo.data.gateway.domain.repository.application.ApplicationRepository;
import org.apollo.data.gateway.infrastructure.entity.api.Api;
import org.apollo.data.gateway.infrastructure.entity.api.Model;
import org.apollo.data.gateway.infrastructure.entity.application.Application;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;
import org.springframework.stereotype.Component;

import java.util.Objects;

/**
 * 转换任务的源/目标绑定解析组件（审计 R-02）：应用解析、API 绑定对解析与模型解析。
 *
 * <p>承载 {@link TransformTaskServiceImpl#save} 与 {@code #updateById} 逐字搬移的公共绑定段，
 * 不引入新的行为：应用必须存在且归属当前租户上下文，API 用途角色必须匹配（SOURCE/TARGET），
 * 模型必须存在；校验通过后把应用类型/名称、API ID 与模型编码/名称回填到任务实体。</p>
 *
 * @author zhouxinlei
 * @since 2026-12-19
 */
@Component
@RequiredArgsConstructor
public class TaskBindingResolver {

    private final ApplicationRepository applicationRepository;
    private final TransformTaskMutationSupport mutationSupport;

    /**
     * 解析任务的源/目标应用、API 与模型绑定，校验通过后回填实体绑定字段。
     *
     * @param transformTask   待回填的任务实体（save/update 共用）
     * @param sourceAppId     源应用ID
     * @param sourceModelCode 源模型编码
     * @param targetAppId     目标应用ID
     * @param targetModelCode 目标模型编码
     * @return 绑定上下文（源/目标 API 与模型，供映射构建使用）
     */
    public TaskBindingContext resolveAndApply(TransformTask transformTask,
                                              String sourceAppId,
                                              String sourceModelCode,
                                              String targetAppId,
                                              String targetModelCode) {
        Application sourceApplication = applicationRepository.getByAppId(sourceAppId);
        ArgumentAssert.notNull(sourceApplication, "源应用不存在");
        assertApplicationTenant(sourceApplication, "源应用");
        transformTask.setSourceAppType(sourceApplication.getAppType());
        transformTask.setSourceAppName(sourceApplication.getAppName());
        Application targetApplication = applicationRepository.getByAppId(targetAppId);
        ArgumentAssert.notNull(targetApplication, "目标应用不存在");
        assertApplicationTenant(targetApplication, "目标应用");
        transformTask.setTargetAppType(targetApplication.getAppType());
        transformTask.setTargetAppName(targetApplication.getAppName());
        ApiBindingPair apiBindingPair = mutationSupport.resolveTaskApis(
                sourceAppId,
                sourceModelCode,
                targetAppId,
                targetModelCode);
        transformTask.setSourceApiId(apiBindingPair.sourceApi().getId());
        transformTask.setTargetApiId(apiBindingPair.targetApi().getId());
        Model sourceModel = mutationSupport.resolveApiModel(sourceApplication.getAppType(), sourceModelCode, "源数据模型不存在");
        Model targetModel = mutationSupport.resolveApiModel(targetApplication.getAppType(), targetModelCode, "目标数据模型不存在");
        transformTask.setSourceModelCode(sourceModel.getCode());
        transformTask.setSourceModelName(sourceModel.getName());
        transformTask.setTargetModelCode(targetModel.getCode());
        transformTask.setTargetModelName(targetModel.getName());
        return new TaskBindingContext(apiBindingPair.sourceApi(), apiBindingPair.targetApi(), sourceModel, targetModel);
    }

    /**
     * 断言应用归属当前租户上下文，阻断跨租户引用通道。
     *
     * @param application 应用记录
     * @param label       错误提示中的应用角色描述
     */
    private void assertApplicationTenant(Application application, String label) {
        String currentTenantId = RequestLocalContextHolder.getTenantId();
        ArgumentAssert.notEmpty(currentTenantId, "租户上下文不能为空");
        ArgumentAssert.isTrue(Objects.equals(application.getTenantId(), currentTenantId),
                label + "【{}】不属于当前租户", application.getAppId());
    }

    /**
     * 绑定解析产物：源/目标 API 与源/目标模型，供映射构建组件使用。
     */
    record TaskBindingContext(Api sourceApi, Api targetApi, Model sourceModel, Model targetModel) {
    }
}