package org.apollo.data.gateway.domain.repository.mapping;

import com.baomidou.mybatisplus.extension.service.IService;
import org.apollo.data.gateway.infrastructure.entity.mapping.SchemaRuleTemplate;

import java.util.List;
import java.util.Map;

/**
 * <p>
 * 结构规则模板 仓储类
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-12-30
 */
public interface SchemaRuleTemplateRepository extends IService<SchemaRuleTemplate> {

    /**
     * 按编码加行锁读取模板。
     *
     * @param templateCode 模板编码
     * @return 模板行，不存在时为 null
     */
    SchemaRuleTemplate lockByCode(String templateCode);

    /**
     * 统计跨租户引用该模板的资源与任务总数。
     *
     * @param id 模板主键
     * @return 引用总数
     */
    long countReferences(Long id);

    /**
     * @param id 模板主键
     * @return 引用该模板的资源清单
     */
    List<Map<String, Object>> listApiReferences(Long id);

    /**
     * @param id 模板主键
     * @return 引用该模板的任务清单
     */
    List<Map<String, Object>> listTaskReferences(Long id);

    /**
     * @param column     规则列名，仅限三个资源规则列
     * @param sourceId   源模板主键
     * @param targetId   目标模板主键
     * @param definition 目标模板定义
     * @return 受影响行数
     */
    int switchApiColumn(String column, Long sourceId, Long targetId, String definition);

    /**
     * @param sourceId   源模板主键
     * @param targetId   目标模板主键
     * @param definition 目标模板定义
     * @return 受影响行数
     */
    int switchTaskReferences(Long sourceId, Long targetId, String definition);

    /**
     * @return 每个模板的引用数量，键为 templateId 与 cnt
     */
    List<Map<String, Object>> listReferenceCounts();

    /**
     * @param tenantId 引用方租户
     * @param appId    目标应用
     * @return 启用的环境变量键
     */
    List<String> listEnabledVariableKeys(String tenantId, String appId);
}
