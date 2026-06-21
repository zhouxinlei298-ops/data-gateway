package org.apollo.data.gateway.infrastructure.framework.chain;

import lombok.Getter;
import org.apollo.data.gateway.infrastructure.framework.filter.ApiFilter;
import org.apollo.data.gateway.infrastructure.framework.web.ServerApiDataExchange;
import reactor.core.publisher.Mono;

import java.util.List;

/**
 * description: API过滤器链的默认实现
 * <p>
 * 基于索引递进的方式驱动过滤器链的执行。每次调用 {@link #filter} 时，
 * 取出当前位置的 {@link ApiFilter} 并传入一个 index+1 的新链实例，
 * 从而实现过滤器之间的链式调用。当索引越界时返回 {@link Mono#empty()}，
 * 表示链路执行完毕。
 *
 * @author zhouxinlei
 * @since 2025-06-09 14:05:49
 */
public class DefaultApiFilterChain implements ApiFilterChain {

    /**
     * 当前过滤器在列表中的执行位置索引
     */
    private final int index;

    /**
     * 过滤器列表（不可变，所有链实例共享同一份引用）
     */
    @Getter
    private final List<ApiFilter> filters;

    /**
     * 创建初始过滤器链（index=0）
     *
     * @param filters 按顺序排列的过滤器列表
     */
    public DefaultApiFilterChain(List<ApiFilter> filters) {
        this.filters = filters;
        this.index = 0;
    }

    /**
     * 创建指定索引位置的过滤器链（用于链式传递）
     *
     * @param parent 父链实例，共享过滤器列表
     * @param index  当前执行位置索引
     */
    private DefaultApiFilterChain(DefaultApiFilterChain parent, int index) {
        this.filters = parent.getFilters();
        this.index = index;
    }

    /**
     * 执行当前索引位置的过滤器，并自动传递到下一个链节点
     *
     * @param exchange 服务端API数据交换上下文
     * @return Mono<Object> 当前过滤器及其后续链路的处理结果
     */
    @Override
    public Mono<Object> filter(ServerApiDataExchange exchange) {
        return Mono.defer(() -> {
            if (this.index < filters.size()) {
                ApiFilter filter = filters.get(this.index);
                DefaultApiFilterChain chain = new DefaultApiFilterChain(this, this.index + 1);
                return filter.filter(exchange, chain);
            } else {
                return Mono.empty();
            }
        });
    }

}
