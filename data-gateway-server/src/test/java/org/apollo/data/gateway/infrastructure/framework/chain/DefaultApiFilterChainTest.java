package org.apollo.data.gateway.infrastructure.framework.chain;

import org.apollo.data.gateway.infrastructure.framework.filter.ApiFilter;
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
}
