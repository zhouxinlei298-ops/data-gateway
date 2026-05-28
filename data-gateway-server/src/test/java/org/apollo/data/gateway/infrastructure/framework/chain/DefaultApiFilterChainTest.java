package org.apollo.data.gateway.infrastructure.framework.chain;

import org.apollo.data.gateway.infrastructure.framework.filter.ApiFilter;
import org.apollo.data.gateway.infrastructure.framework.filter.ApiFilterExecutionSupport;
import org.apollo.data.gateway.infrastructure.framework.web.DefaultServerApiDataExchange;
import org.apollo.data.gateway.infrastructure.framework.web.ServerApiDataExchange;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

class DefaultApiFilterChainTest {

    @Test
    void filterComposesFiltersAsMonoPipeline() {
        List<String> events = new ArrayList<>();
        ServerApiDataExchange exchange = new DefaultServerApiDataExchange(null, null, null);

        ApiFilter first = (currentExchange, chain) -> Mono.defer(() -> {
            events.add("first-before");
            return chain.filter(currentExchange)
                    .doOnNext(result -> events.add("first-after"));
        });
        ApiFilter second = (currentExchange, chain) -> Mono.defer(() -> {
            events.add("second");
            return Mono.just("done");
        });

        Mono<Object> result = new DefaultApiFilterChain(Arrays.asList(first, second)).filter(exchange);

        StepVerifier.create(result)
                .expectNext("done")
                .verifyComplete();

        org.assertj.core.api.Assertions.assertThat(events)
                .containsExactly("first-before", "second", "first-after");
    }

    @Test
    void filterAttributesAreVisibleToNextFilterAcrossBlockingBoundary() {
        ServerApiDataExchange exchange = new DefaultServerApiDataExchange(null, null, null);

        ApiFilter producer = (currentExchange, chain) -> ApiFilterExecutionSupport.runBlocking(() ->
                        currentExchange.getAttributes().put("required_attribute", "created-by-producer"))
                .then(Mono.defer(() -> chain.filter(currentExchange)));
        ApiFilter consumer = (currentExchange, chain) -> Mono.defer(() -> {
            Object value = currentExchange.getAttribute("required_attribute");
            org.assertj.core.api.Assertions.assertThat(value).isEqualTo("created-by-producer");
            currentExchange.getAttributes().put("consumer_seen_attribute", true);
            return Mono.just("done");
        });

        Mono<Object> result = new DefaultApiFilterChain(Arrays.asList(producer, consumer)).filter(exchange);

        StepVerifier.create(result)
                .expectNext("done")
                .verifyComplete();

        Boolean consumerSeenAttribute = exchange.getAttribute("consumer_seen_attribute");
        org.assertj.core.api.Assertions.assertThat(consumerSeenAttribute).isTrue();
    }

    @Test
    void apiFilterOrdersPlaceAttributeConsumersAfterProducers() {
        org.assertj.core.api.Assertions.assertThat(
                        org.apollo.data.gateway.infrastructure.framework.enums.SortedApiEnum.REQUEST_APPLICATION_FILTER.getOrder())
                .isLessThan(org.apollo.data.gateway.infrastructure.framework.enums.SortedApiEnum.REQUEST_DATA_DECRYPT_FILTER.getOrder())
                .isLessThan(org.apollo.data.gateway.infrastructure.framework.enums.SortedApiEnum.REQUEST_DATA_MAPPING_FILTER.getOrder())
                .isLessThan(org.apollo.data.gateway.infrastructure.framework.enums.SortedApiEnum.REQUEST_DATA_ORDER_MATCHING_FILTER.getOrder())
                .isLessThan(org.apollo.data.gateway.infrastructure.framework.enums.SortedApiEnum.TRANSFORM_TASK_INSTANCE_CREATE_FILTER.getOrder())
                .isLessThan(org.apollo.data.gateway.infrastructure.framework.enums.SortedApiEnum.TRANSFORM_TASK_INSTANCE_RPC_FILTER.getOrder())
                .isLessThan(org.apollo.data.gateway.infrastructure.framework.enums.SortedApiEnum.TRANSFORM_TASK_INSTANCE_PERSIST_FILTER.getOrder())
                .isLessThan(org.apollo.data.gateway.infrastructure.framework.enums.SortedApiEnum.TRANSFORM_TASK_INSTANCE_RPC_RESPONSE_DATA_FILTER.getOrder())
                .isLessThan(org.apollo.data.gateway.infrastructure.framework.enums.SortedApiEnum.TRANSFORM_TASK_INSTANCE_RPC_RESPONSE_HANDLE_FILTER.getOrder());
    }
}
