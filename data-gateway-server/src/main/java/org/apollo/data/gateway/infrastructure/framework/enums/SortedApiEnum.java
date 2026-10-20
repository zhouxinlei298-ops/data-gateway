package org.apollo.data.gateway.infrastructure.framework.enums;

import lombok.Getter;

/**
 * description: API过滤器排序枚举
 * <p>
 * 定义ApiFilter链路的执行顺序，数值越小越优先执行
 *
 * @author zhouxinlei
 * @since 2025-01-31
 */
@Getter
public enum SortedApiEnum {

    /**
     * IP访问校验过滤器（第1个执行）
     * 职责：校验客户端IP是否在允许的访问规则内
     */
    IP_ACCESS_VALIDATION_FILTER(Integer.MIN_VALUE, "IP访问校验过滤器"),

    /**
     * 请求应用过滤器（第2个执行）
     * 职责：获取并验证应用和API信息
     */
    REQUEST_APPLICATION_FILTER(Integer.MIN_VALUE + 1, "请求应用过滤器"),

    /**
     * 请求签名校验过滤器（第3个执行）
     * 职责：校验V3 Header签名、原始body摘要、时间窗口和nonce防重放
     */
    REQUEST_SIGNATURE_VERIFY_FILTER(Integer.MIN_VALUE + 2, "请求签名校验过滤器"),

    /**
     * 请求数据解密过滤器（第4个执行）
     * 职责：解密请求数据，不感知请求签名
     */
    REQUEST_DATA_DECRYPT_FILTER(Integer.MIN_VALUE + 3, "请求数据解密过滤器"),

    /**
     * 请求数据映射过滤器（第5个执行）
     * 职责：应用Schema验证和转换请求数据
     */
    REQUEST_DATA_SCHEMA_MAPPING_FILTER(Integer.MIN_VALUE + 4, "请求数据结构映射过滤器"),

    /**
     * 工作流触发解析过滤器（第6个执行）
     * 职责：匹配工作流触发规则、提取业务标识、执行短期幂等判断
     */
    WORKFLOW_TRIGGER_RESOLVE_FILTER(Integer.MIN_VALUE + 5, "工作流触发解析过滤器"),

    /**
     * 数据转换任务准备过滤器（第7个执行）
     * 职责：查询转换任务配置、执行请求转换、创建任务实例
     */
    TRANSFORM_TASK_INSTANCE_CREATE_FILTER(Integer.MIN_VALUE + 6, "数据转换任务准备过滤器"),

    /**
     * 数据转换任务实例RPC请求过滤器（第8个执行）
     * 职责：并行执行RPC请求
     */
    TRANSFORM_TASK_INSTANCE_RPC_FILTER(Integer.MIN_VALUE + 7, "数据转换任务实例RPC请求过滤器"),

    /**
     * 数据转换任务实例持久化过滤器（第9个执行）
     * 职责：持久化运行时数据（任务实例、日志）
     */
    TRANSFORM_TASK_INSTANCE_PERSIST_FILTER(Integer.MIN_VALUE + 8, "数据转换任务实例持久化过滤器"),

    /**
     * 数据转换任务实例RPC响应数据过滤器（第10个执行）
     * 职责：将处理后的RPC响应数据写入上下文
     */
    TRANSFORM_TASK_INSTANCE_RPC_RESPONSE_DATA_FILTER(Integer.MIN_VALUE + 9, "数据转换任务实例RPC响应数据过滤器"),

    /**
     * 数据转换任务实例RPC响应处理过滤器（最后执行）
     * 职责：处理API响应数据的转换、解密和加密逻辑
     */
    TRANSFORM_TASK_INSTANCE_RPC_RESPONSE_HANDLE_FILTER(Integer.MAX_VALUE, "数据转换任务实例RPC响应处理过滤器");

    private final int order;
    private final String description;

    SortedApiEnum(int order, String description) {
        this.order = order;
        this.description = description;
    }

}
