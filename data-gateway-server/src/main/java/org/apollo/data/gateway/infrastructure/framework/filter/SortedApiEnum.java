package org.apollo.data.gateway.infrastructure.framework.filter;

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
     * 请求应用过滤器（第1个执行）
     * 职责：获取并验证应用和API信息
     */
    REQUEST_APPLICATION_FILTER(Integer.MIN_VALUE, "请求应用过滤器"),

    /**
     * 请求数据解密过滤器（第2个执行）
     * 职责：解密请求数据
     */
    REQUEST_DATA_DECRYPT_FILTER(Integer.MIN_VALUE + 1, "请求数据解密过滤器"),

    /**
     * 请求数据映射过滤器（第3个执行）
     * 职责：应用Schema验证和转换请求数据
     */
    REQUEST_DATA_MAPPING_FILTER(Integer.MIN_VALUE + 2, "请求数据映射过滤器"),

    /**
     * 请求订单匹配过滤器（第4个执行）
     * 职责：请求匹配订单并处理订单实例
     */
    REQUEST_DATA_ORDER_MATCHING_FILTER(Integer.MIN_VALUE + 3, "请求订单匹配过滤器"),

    /**
     * 数据转换任务数据解析过滤器（第5个执行）
     * 职责：解析数据转换任务配置
     */
    TRANSFORM_TASK_DATA_RESOLVER_FILTER(Integer.MIN_VALUE + 4, "数据转换任务数据解析过滤器"),

    /**
     * 数据转换任务实例创建过滤器（第6个执行）
     * 职责：创建数据转换任务实例
     */
    TRANSFORM_TASK_INSTANCE_CREATE_FILTER(Integer.MIN_VALUE + 5, "数据转换任务实例创建过滤器"),

    /**
     * 数据转换任务实例RPC请求过滤器（第7个执行）
     * 职责：并行执行RPC请求
     */
    TRANSFORM_TASK_INSTANCE_RPC_FILTER(Integer.MIN_VALUE + 6, "数据转换任务实例RPC请求过滤器"),

    /**
     * 数据转换任务实例持久化过滤器（第8个执行）
     * 职责：持久化运行时数据（任务实例、日志、订单状态更新）
     */
    TRANSFORM_TASK_INSTANCE_PERSIST_FILTER(Integer.MIN_VALUE + 7, "数据转换任务实例持久化过滤器"),

    /**
     * 数据转换任务实例RPC响应数据过滤器（第9个执行）
     * 职责：将处理后的RPC响应数据写入上下文
     */
    TRANSFORM_TASK_INSTANCE_RPC_RESPONSE_DATA_FILTER(Integer.MIN_VALUE + 8, "数据转换任务实例RPC响应数据过滤器"),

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
