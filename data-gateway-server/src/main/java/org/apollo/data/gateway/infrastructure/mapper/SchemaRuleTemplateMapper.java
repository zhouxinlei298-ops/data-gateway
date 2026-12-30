package org.apollo.data.gateway.infrastructure.mapper;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import org.apollo.data.gateway.infrastructure.entity.mapping.SchemaRuleTemplate;

import java.util.List;
import java.util.Map;

/**
 * <p>
 * 结构规则模板 Mapper 接口。模板表为全局表；引用查询与切换引用需要跨租户读取资源与任务。
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-12-30
 */
@Mapper
public interface SchemaRuleTemplateMapper extends BaseMapper<SchemaRuleTemplate> {

    /**
     * 按编码加行锁读取模板，用于写路径串行化。
     *
     * @param templateCode 模板编码
     * @return 模板行，不存在时为 null
     */
    @Select("SELECT * FROM sys_schema_rule_template WHERE template_code = #{templateCode} FOR UPDATE")
    SchemaRuleTemplate lockByCode(@Param("templateCode") String templateCode);

    @InterceptorIgnore(tenantLine = "true")
    @Select("SELECT COUNT(*) FROM sys_api WHERE request_data_schema_template_id = #{id}")
    long countRequestDataReferences(@Param("id") Long id);

    @InterceptorIgnore(tenantLine = "true")
    @Select("SELECT COUNT(*) FROM sys_api WHERE response_result_schema_template_id = #{id}")
    long countResponseResultReferences(@Param("id") Long id);

    @InterceptorIgnore(tenantLine = "true")
    @Select("SELECT COUNT(*) FROM sys_api WHERE response_data_schema_template_id = #{id}")
    long countResponseDataReferences(@Param("id") Long id);

    @InterceptorIgnore(tenantLine = "true")
    @Select("SELECT COUNT(*) FROM sys_transform_task WHERE target_param_rule_template_id = #{id}")
    long countTargetParamRuleReferences(@Param("id") Long id);

    /**
     * 跨租户读取引用模板的资源清单。
     *
     * @param id 模板主键
     * @return 资源引用，键为 id、name、code、tenantId、group
     */
    @InterceptorIgnore(tenantLine = "true")
    @Select("SELECT CAST(id AS CHAR) AS id, api_name AS name, model_code AS code, tenant_id AS tenantId,"
            + " api_role AS `group`, rpc_type AS rpcType, app_name AS appName, status AS status FROM sys_api"
            + " WHERE request_data_schema_template_id = #{id} OR response_result_schema_template_id = #{id}"
            + " OR response_data_schema_template_id = #{id} ORDER BY id")
    List<Map<String, Object>> selectApiReferences(@Param("id") Long id);

    /**
     * 跨租户读取引用模板的任务清单。
     *
     * @param id 模板主键
     * @return 任务引用，键为 id、name、code、tenantId、group
     */
    @InterceptorIgnore(tenantLine = "true")
    @Select("SELECT CAST(id AS CHAR) AS id, task_name AS name, task_id AS code, tenant_id AS tenantId,"
            + " 'TASK' AS `group`, target_app_id AS targetAppId, target_app_name AS appName, status AS status FROM sys_transform_task"
            + " WHERE target_param_rule_template_id = #{id} ORDER BY id")
    List<Map<String, Object>> selectTaskReferences(@Param("id") Long id);

    /**
     * 切换引用时按列批量重物化资源。列名由服务层限定为三个规则列之一。
     *
     * @param column     规则列名
     * @param sourceId   源模板主键
     * @param targetId   目标模板主键
     * @param definition 目标模板定义
     * @return 受影响行数
     */
    @InterceptorIgnore(tenantLine = "true")
    @Update("UPDATE sys_api SET ${column} = #{definition}, ${column}_template_id = #{targetId}, updated_at = NOW()"
            + " WHERE ${column}_template_id = #{sourceId}")
    int switchApiColumn(@Param("column") String column, @Param("sourceId") Long sourceId,
            @Param("targetId") Long targetId, @Param("definition") String definition);

    /**
     * 切换引用时批量重物化任务。
     *
     * @param sourceId   源模板主键
     * @param targetId   目标模板主键
     * @param definition 目标模板定义
     * @return 受影响行数
     */
    @InterceptorIgnore(tenantLine = "true")
    @Update("UPDATE sys_transform_task SET target_param_rule_schema = #{definition},"
            + " target_param_rule_template_id = #{targetId}, updated_at = NOW()"
            + " WHERE target_param_rule_template_id = #{sourceId}")
    int switchTaskReferences(@Param("sourceId") Long sourceId, @Param("targetId") Long targetId,
            @Param("definition") String definition);

    /**
     * 跨租户统计每个模板的引用数量。
     *
     * @return 键为 templateId 与 cnt
     */
    @InterceptorIgnore(tenantLine = "true")
    @Select("SELECT template_id AS templateId, COUNT(*) AS cnt FROM ("
            + " SELECT request_data_schema_template_id AS template_id FROM sys_api WHERE request_data_schema_template_id IS NOT NULL"
            + " UNION ALL SELECT response_result_schema_template_id FROM sys_api WHERE response_result_schema_template_id IS NOT NULL"
            + " UNION ALL SELECT response_data_schema_template_id FROM sys_api WHERE response_data_schema_template_id IS NOT NULL"
            + " UNION ALL SELECT target_param_rule_template_id FROM sys_transform_task WHERE target_param_rule_template_id IS NOT NULL"
            + ") t GROUP BY template_id")
    List<Map<String, Object>> selectReferenceCounts();

    /**
     * 跨租户读取应用启用的环境变量键，用于切换引用时按引用方租户校验。
     *
     * @param tenantId 引用方租户
     * @param appId    目标应用
     * @return 启用的环境变量键
     */
    @InterceptorIgnore(tenantLine = "true")
    @Select("SELECT variable_key FROM sys_environment_variable WHERE tenant_id = #{tenantId}"
            + " AND app_id = #{appId} AND status = 1")
    List<String> selectEnabledVariableKeys(@Param("tenantId") String tenantId, @Param("appId") String appId);
}
