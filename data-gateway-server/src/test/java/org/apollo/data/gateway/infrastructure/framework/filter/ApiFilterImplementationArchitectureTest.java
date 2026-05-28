package org.apollo.data.gateway.infrastructure.framework.filter;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

class ApiFilterImplementationArchitectureTest {

    @Test
    void filterImplementationsDoNotCallReactorContextBlockingHelpersDirectly() throws IOException {
        Path filterDir = Path.of("src/main/java/org/apollo/data/gateway/infrastructure/framework/filter");

        try (Stream<Path> paths = Files.list(filterDir)) {
            List<Path> offenders = paths
                    .filter(path -> path.getFileName().toString().endsWith("ApiFilter.java")
                            || path.getFileName().toString().endsWith("Filter.java"))
                    .filter(path -> !path.getFileName().toString().equals("ApiFilter.java"))
                    .filter(this::containsDirectReactorContextBlockingHelperCall)
                    .toList();

            org.assertj.core.api.Assertions.assertThat(offenders)
                    .as("Filter implementations should use ApiFilterExecutionSupport instead of ReactorRequestContextHolder.fromCallable/fromRunnable")
                    .isEmpty();
        }
    }

    @Test
    void filterImplementationsDoNotUseParallelStream() throws IOException {
        Path filterDir = Path.of("src/main/java/org/apollo/data/gateway/infrastructure/framework/filter");

        try (Stream<Path> paths = Files.list(filterDir)) {
            List<Path> offenders = paths
                    .filter(path -> path.getFileName().toString().endsWith("ApiFilter.java")
                            || path.getFileName().toString().endsWith("Filter.java"))
                    .filter(path -> !path.getFileName().toString().equals("ApiFilter.java"))
                    .filter(this::containsParallelStream)
                    .toList();

            org.assertj.core.api.Assertions.assertThat(offenders)
                    .as("Filter implementations should keep work inside Reactor-managed execution boundaries instead of using parallelStream")
                    .isEmpty();
        }
    }

    @Test
    void apiFilterRuntimeDoesNotDependOnOrderMatching() throws IOException {
        Path filterDir = Path.of("src/main/java/org/apollo/data/gateway/infrastructure/framework/filter");
        Path sortedApiEnum = Path.of("src/main/java/org/apollo/data/gateway/infrastructure/framework/enums/SortedApiEnum.java");
        Path runtimeMessage = Path.of("src/main/java/org/apollo/data/gateway/infrastructure/framework/message/TaskRuntimeDataMessage.java");

        org.assertj.core.api.Assertions.assertThat(filterDir.resolve("RequestDataOrderMatchingApiFilter.java"))
                .as("订单匹配不再属于开放接口 ApiFilter 热点链路")
                .doesNotExist();
        org.assertj.core.api.Assertions.assertThat(Files.readString(sortedApiEnum))
                .doesNotContain("REQUEST_DATA_ORDER_MATCHING_FILTER");
        org.assertj.core.api.Assertions.assertThat(Files.readString(runtimeMessage))
                .doesNotContain("OrderData");
    }

    @Test
    void orderFeatureCodeHasBeenRemoved() {
        List<Path> removedOrderPaths = List.of(
                Path.of("src/main/java/org/apollo/data/gateway/interfaces/controller/order"),
                Path.of("src/main/java/org/apollo/data/gateway/application/service/order"),
                Path.of("src/main/java/org/apollo/data/gateway/domain/service/order"),
                Path.of("src/main/java/org/apollo/data/gateway/domain/repository/order"),
                Path.of("src/main/java/org/apollo/data/gateway/domain/model/dto/order"),
                Path.of("src/main/java/org/apollo/data/gateway/domain/model/vo/order"),
                Path.of("src/main/java/org/apollo/data/gateway/domain/convert/order"),
                Path.of("src/main/java/org/apollo/data/gateway/infrastructure/entity/order"),
                Path.of("src/main/java/org/apollo/data/gateway/infrastructure/repository/order"),
                Path.of("src/main/java/org/apollo/data/gateway/infrastructure/entity/mongo/OrderInstanceDocument.java"),
                Path.of("src/main/java/org/apollo/data/gateway/infrastructure/entity/mongo/OrderInstanceTaskDocument.java"),
                Path.of("src/main/java/org/apollo/data/gateway/infrastructure/entity/mongo/OrderInstanceTaskDataDocument.java"),
                Path.of("src/main/java/org/apollo/data/gateway/infrastructure/repository/mongo/OrderInstanceMongoRepository.java"),
                Path.of("src/main/java/org/apollo/data/gateway/infrastructure/repository/mongo/OrderInstanceTaskMongoRepository.java"),
                Path.of("src/main/java/org/apollo/data/gateway/infrastructure/repository/mongo/OrderInstanceTaskDataMongoRepository.java"),
                Path.of("src/main/java/org/apollo/data/gateway/infrastructure/mapper/OrderModelMatchMapper.java"),
                Path.of("src/main/java/org/apollo/data/gateway/infrastructure/mapper/OrderWorkflowMapper.java"),
                Path.of("src/main/java/org/apollo/data/gateway/infrastructure/mapper/OrderWorkflowTaskMapper.java"),
                Path.of("src/main/resources/mapper/OrderModelMatchMapper.xml"),
                Path.of("src/main/resources/mapper/OrderWorkflowMapper.xml"),
                Path.of("src/main/resources/mapper/OrderWorkflowTaskMapper.xml")
        );

        org.assertj.core.api.Assertions.assertThat(removedOrderPaths)
                .as("订单功能后续不再支持，应用层、领域层和 DB 访问代码都应移除")
                .noneMatch(Files::exists);
    }

    private boolean containsDirectReactorContextBlockingHelperCall(Path path) {
        try {
            String source = Files.readString(path);
            return source.contains("ReactorRequestContextHolder.fromCallable(")
                    || source.contains("ReactorRequestContextHolder.fromRunnable(");
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private boolean containsParallelStream(Path path) {
        try {
            return Files.readString(path).contains(".parallelStream()");
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
