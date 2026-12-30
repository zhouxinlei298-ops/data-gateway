package org.apollo.data.gateway.infrastructure.framework.resolver.skeleton;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaRuleKindEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaRuleSkeletonTypeEnum;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * 用生产渲染器为迁移脚本导出内置定义。空字典编码表示新增能力或字典外的存量配置。
 *
 * @author zhouxinlei
 * @since 2026-12-30
 * @see SchemaRuleRenderer
 */
final class SchemaRuleBuiltinCatalog {

    private static final ObjectMapper JSON = new ObjectMapper();

    private SchemaRuleBuiltinCatalog() {
    }

    /**
     * 向标准输出写出供迁移脚本使用的 JSON 数组，保留参与摘要计算的定义原文。
     *
     * @param args 无需参数
     * @throws IOException 读取内置配置或序列化导出结果失败
     */
    public static void main(String[] args) throws IOException {
        System.out.println(JSON.writeValueAsString(render()));
    }

    static List<Entry> render() throws IOException {
        var registry = new SchemaRuleSkeletonPluginRegistry(List.of(
                new RequestDataSkeletonPlugin(), new ResponseResultSkeletonPlugin(),
                new ResponseDataSkeletonPlugin(), new TargetParamRuleSkeletonPlugin()));
        var renderer = new SchemaRuleRenderer(registry, new SchemaRuleValidator());
        var entries = new ArrayList<Entry>();
        JsonNode templates;
        try (var source = SchemaRuleBuiltinCatalog.class.getResourceAsStream("/schema-rule/builtins.json")) {
            templates = JSON.readTree(source);
        }
        for (JsonNode template : templates) {
            String code = template.required("code").asText();
            String[] parts = code.split("\\.", 3);
            String config = template.required("skeletonConfig").toString();
            var rule = renderer.render(SchemaRuleKindEnum.valueOf(parts[0]),
                    SchemaRuleSkeletonTypeEnum.valueOf(parts[1]), config);
            entries.add(new Entry(code, template.path("dictCode").asText(null), config,
                    rule.definition(), rule.definitionHash()));
        }
        return entries;
    }

    /** 迁移时按旧字典编码归类，按新模板编码写入。 */
    record Entry(String code, String dictCode, String skeletonConfig, String definition, String definitionHash) {
    }
}
