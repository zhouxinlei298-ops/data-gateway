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
    void signatureVerificationIsIndependentAndOrderedBeforeDecryption() throws IOException {
        Path signatureFilter = Path.of("src/main/java/org/apollo/data/gateway/infrastructure/framework/filter/RequestSignatureVerifyApiFilter.java");
        Path decryptFilter = Path.of("src/main/java/org/apollo/data/gateway/infrastructure/framework/filter/RequestDataDecryptApiFilter.java");

        org.assertj.core.api.Assertions.assertThat(
                        org.apollo.data.gateway.infrastructure.framework.enums.SortedApiEnum.REQUEST_SIGNATURE_VERIFY_FILTER.getOrder())
                .isGreaterThan(org.apollo.data.gateway.infrastructure.framework.enums.SortedApiEnum.REQUEST_APPLICATION_FILTER.getOrder())
                .isLessThan(org.apollo.data.gateway.infrastructure.framework.enums.SortedApiEnum.REQUEST_DATA_DECRYPT_FILTER.getOrder());
        org.assertj.core.api.Assertions.assertThat(Files.readString(signatureFilter))
                .contains("RequestSignatureVerifyExecutor")
                .contains("REQUEST_SIGNATURE_VERIFY_FILTER")
                .doesNotContain("ApiDataDecryptExecutor");
        org.assertj.core.api.Assertions.assertThat(Files.readString(decryptFilter))
                .doesNotContain("GatewaySignatureConstant")
                .doesNotContain("RequestSignatureVerify")
                .doesNotContain("nonceStore")
                .contains("REQUEST_DATA_DECRYPT_FILTER");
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
    void filterImplementationsDoNotBlockReactivePipelineDirectly() throws IOException {
        Path filterDir = Path.of("src/main/java/org/apollo/data/gateway/infrastructure/framework/filter");

        try (Stream<Path> paths = Files.list(filterDir)) {
            List<Path> offenders = paths
                    .filter(path -> path.getFileName().toString().endsWith("ApiFilter.java")
                            || path.getFileName().toString().endsWith("Filter.java"))
                    .filter(path -> !path.getFileName().toString().equals("ApiFilter.java"))
                    .filter(this::containsDirectBlockCall)
                    .toList();

            org.assertj.core.api.Assertions.assertThat(offenders)
                    .as("Filter implementations should compose Mono chains and move blocking work through ApiFilterExecutionSupport instead of calling block()")
                    .isEmpty();
        }
    }

    @Test
    void taskRpcResponseParsingMovesOffWebClientEventLoop() throws IOException {
        Path taskRpcExecutionService = Path.of("src/main/java/org/apollo/data/gateway/infrastructure/framework/service/TaskRpcExecutionService.java");
        Path rpcExecutor = Path.of("src/main/java/org/apollo/data/gateway/infrastructure/framework/datasource/RpcExecutor.java");
        String source = Files.readString(taskRpcExecutionService);

        org.assertj.core.api.Assertions.assertThat(source)
                .as("WebClient response JSON parsing/schema resolving should run behind an explicit Reactor scheduling boundary")
                .contains(".publishOn(Schedulers.parallel())");
        org.assertj.core.api.Assertions.assertThat(source)
                .as("Task RPC should consume parsed RPC response data instead of reparsing raw response JSON")
                .contains("executor.execForResponse")
                .contains("rpcResponse.bodyMap()")
                .doesNotContain("JsonUtils.getJson().toMap(responseBody");
        org.assertj.core.api.Assertions.assertThat(Files.readString(rpcExecutor))
                .contains("Mono<RpcResponse> execForResponse")
                .contains("RpcResponse::fromRawBody");
    }

    @Test
    void ipAccessRulesUseRepositoryCacheOnOpenApiPath() throws IOException {
        Path ipAccessRuleRepository = Path.of("src/main/java/org/apollo/data/gateway/infrastructure/repository/system/IpAccessRuleRepositoryImpl.java");
        String source = Files.readString(ipAccessRuleRepository);

        org.assertj.core.api.Assertions.assertThat(source)
                .contains("CacheService")
                .contains("CacheKeyDefinition.IP_ACCESS_RULE")
                // 性能优化 T4：读取经 HotspotCacheTtl 兜底组件（仍走 CacheService，回填追加 7d±2h TTL）
                .contains("hotspotCacheTtl.get(cacheService");
    }

    @Test
    void environmentVariablesUseCachedListByAppIdForSchemaResolving() throws IOException {
        Path environmentVariableRepository = Path.of("src/main/java/org/apollo/data/gateway/infrastructure/repository/application/EnvironmentVariableRepositoryImpl.java");
        Path schemaResolver = Path.of("src/main/java/org/apollo/data/gateway/infrastructure/framework/resolver/GeneralDataSchemaDefinitionResolver.java");

        org.assertj.core.api.Assertions.assertThat(Files.readString(environmentVariableRepository))
                .contains("CacheService")
                .contains("CacheKeyDefinition.ENVIRONMENT_VARIABLE")
                // 性能优化 T4：读取经 HotspotCacheTtl 兜底组件（仍走 CacheService，回填追加 7d±2h TTL）
                .contains("hotspotCacheTtl.get(cacheService");
        org.assertj.core.api.Assertions.assertThat(Files.readString(schemaResolver))
                .as("Schema resolver should use the cached repository method instead of constructing an uncached query")
                .contains("environmentVariableRepository.listByAppId(targetAppId)")
                .doesNotContain("environmentVariableRepository.list(new LambdaQueryWrapper<EnvironmentVariable>()");
    }

    @Test
    void transformTaskCreationUsesRequestScopedConfigurationCaches() throws IOException {
        Path gatewayConstant = Path.of("src/main/java/org/apollo/data/gateway/infrastructure/framework/constant/GatewayConstant.java");
        Path abstractExecutor = Path.of("src/main/java/org/apollo/data/gateway/infrastructure/framework/executor/AbstractDataTransformExecutor.java");
        Path fieldMappingExecutor = Path.of("src/main/java/org/apollo/data/gateway/infrastructure/framework/executor/DataTransformFieldMappingExecutor.java");

        org.assertj.core.api.Assertions.assertThat(Files.readString(gatewayConstant))
                .contains("GATEWAY_TARGET_APPLICATION_DATA_CACHE")
                .contains("GATEWAY_TARGET_API_DATA_CACHE")
                .contains("GATEWAY_FIELD_MAPPING_CACHE");
        org.assertj.core.api.Assertions.assertThat(Files.readString(abstractExecutor))
                .contains("getOrLoadTargetApplicationData")
                .contains("getOrLoadTargetApiData");
        org.assertj.core.api.Assertions.assertThat(Files.readString(fieldMappingExecutor))
                .contains("getOrLoadFieldMappingList");
    }

    @Test
    void runtimePersistenceDoesNotWaitForRabbitMqSendOnMainApiFilterChain() throws IOException {
        Path persistFilter = Path.of("src/main/java/org/apollo/data/gateway/infrastructure/framework/filter/TransformTaskInstancePersistFilter.java");
        String source = Files.readString(persistFilter);

        org.assertj.core.api.Assertions.assertThat(source)
                .as("Runtime persistence should be a best-effort side effect and should not wait for RabbitMQ send before continuing the response chain")
                .contains("taskRuntimeDataProducer.sendAsync")
                .contains(".subscribe(")
                .doesNotContain("ApiFilterExecutionSupport.runBlocking");
    }

    @Test
    void dailyStatsAsyncExecutorDoesNotRunDatabaseWritesOnCallerThreadWhenSaturated() throws IOException {
        Path statsService = Path.of("src/main/java/org/apollo/data/gateway/infrastructure/framework/service/TransformTaskDailyStatsAsyncService.java");
        String source = Files.readString(statsService);

        org.assertj.core.api.Assertions.assertThat(source)
                .as("Stats writes should be published to RabbitMQ instead of using a local executor that can affect the ApiFilter/RPC caller thread")
                .doesNotContain("CallerRunsPolicy")
                .doesNotContain("CompletableFuture")
                .doesNotContain("ExecutorService")
                .contains("TransformTaskDailyStatsProducer")
                .contains("dailyStatsProducer.sendAsync");
    }

    @Test
    void rabbitMqIntegrationUsesSpringCloudStreamAbstractions() throws IOException {
        Path messagePackage = Path.of("src/main/java/org/apollo/data/gateway/infrastructure/framework/message");
        String messageSources = Files.walk(messagePackage)
                .filter(path -> path.toString().endsWith(".java"))
                .map(path -> {
                    try {
                        return Files.readString(path);
                    } catch (IOException e) {
                        throw new IllegalStateException(e);
                    }
                })
                .reduce("", String::concat);
        String serverPom = Files.readString(Path.of("pom.xml"));
        String applicationYaml = Files.readString(Path.of("src/main/resources/application.yaml"));
        String streamYaml = Files.readString(Path.of("src/main/resources/config/application-stream.yaml"));

        org.assertj.core.api.Assertions.assertThat(messageSources)
                .contains("StreamBridge")
                .contains("Consumer<")
                .doesNotContain("RabbitTemplate")
                .doesNotContain("@RabbitListener")
                .doesNotContain("@EnableRabbit");
        org.assertj.core.api.Assertions.assertThat(serverPom)
                .contains("spring-cloud-starter-stream-rabbit")
                .doesNotContain("spring-boot-starter-amqp");
        org.assertj.core.api.Assertions.assertThat(applicationYaml)
                .contains("rabbitmq-data-gateway.yaml");
        org.assertj.core.api.Assertions.assertThat(streamYaml)
                .contains("function:")
                .contains("definition: taskRuntimeDataConsumer;transformTaskDailyStatsConsumer")
                .contains("rabbit:")
                .contains("taskRuntimeDataConsumer-in-0")
                .contains("transformTaskDailyStatsConsumer-in-0")
                .contains("taskRuntimeData-out-0")
                .contains("transformTaskDailyStats-out-0")
                .doesNotContain("binders:")
                .doesNotContain("${rabbitmq.virtual-host:/apollo-dev}");
    }

    @Test
    void httpRpcUsesStableResourceKeysInsteadOfFullDynamicUri() throws IOException {
        Path httpRpcExecutor = Path.of("src/main/java/org/apollo/data/gateway/infrastructure/framework/datasource/HttpRpcExecutor.java");
        String source = Files.readString(httpRpcExecutor);

        org.assertj.core.api.Assertions.assertThat(source)
                .contains("resolveWebClientName")
                .contains("resolveCircuitBreakerName")
                .contains("webClientNamedContextFactory.getWebClient(webClientName)")
                .contains("reactiveCircuitBreakerFactory.create(circuitBreakerName)")
                .doesNotContain("webClientNamedContextFactory.getWebClient(baseUri)")
                .doesNotContain("reactiveCircuitBreakerFactory.create(uri)");
    }

    @Test
    void taskRpcRequestPreparationRunsBehindExplicitSchedulerBoundary() throws IOException {
        Path taskRpcExecutionService = Path.of("src/main/java/org/apollo/data/gateway/infrastructure/framework/service/TaskRpcExecutionService.java");
        String source = Files.readString(taskRpcExecutionService);

        org.assertj.core.api.Assertions.assertThat(source)
                .as("Request header/body JSON parsing can be CPU heavy and should not run inline on the caller thread")
                .contains("prepareRpcRequest")
                .contains("Mono.fromCallable")
                .contains("subscribeOn(Schedulers.parallel())")
                .contains(".flatMap(preparedRequest -> executor.exec");
    }

    @Test
    void transformMappingAvoidsJsonStringRoundTripWhenDataIsAlreadyStructured() throws IOException {
        Path fieldMappingExecutor = Path.of("src/main/java/org/apollo/data/gateway/infrastructure/framework/executor/DataTransformFieldMappingExecutor.java");
        Path schemaResolver = Path.of("src/main/java/org/apollo/data/gateway/infrastructure/framework/resolver/GeneralDataSchemaDefinitionResolver.java");

        org.assertj.core.api.Assertions.assertThat(Files.readString(fieldMappingExecutor))
                .contains("mappingPlanExecutor.execute(requestSchemaBody, schemaBodyType, mappingPlan)")
                .contains("mappingPlanExecutor.execute(data, resolveResponseBodyType(data), mappingPlan)")
                .doesNotContain("JsonUtils.getJson().toJson(data)");
        org.assertj.core.api.Assertions.assertThat(Files.readString(schemaResolver))
                .contains("DataMappingRequestResolver.OBJECT_MAPPER.convertValue")
                .doesNotContain("JsonUtils.getJson().toMap(requestDataParam)");
    }

    @Test
    void dataTransformExecutorsAreNamedByTransformTypeEnum() throws IOException {
        Path executorInterface = Path.of("src/main/java/org/apollo/data/gateway/infrastructure/framework/executor/DataTransformExecutor.java");
        Path executorFactory = Path.of("src/main/java/org/apollo/data/gateway/infrastructure/framework/executor/DataTransformExecutorFactory.java");
        Path transformEnum = Path.of("src/main/java/org/apollo/data/gateway/infrastructure/framework/enums/DataTransformEnum.java");
        Path executorDir = Path.of("src/main/java/org/apollo/data/gateway/infrastructure/framework/executor");

        org.assertj.core.api.Assertions.assertThat(Files.readString(executorInterface))
                .contains("DataTransformEnum type()")
                .doesNotContain("String named()");
        org.assertj.core.api.Assertions.assertThat(Files.readString(executorFactory))
                .contains("Map<DataTransformEnum, DataTransformExecutor>")
                .contains("getExecutor(DataTransformEnum type)")
                .doesNotContain("getExecutor(String type)");
        org.assertj.core.api.Assertions.assertThat(Files.readString(transformEnum))
                .contains("PASS_THROUGH")
                .contains("FIELD_MAPPING")
                .doesNotContain("DEFAULT_NO_TRANSFORM")
                .doesNotContain("REQUEST_TRANSFORM");
        org.assertj.core.api.Assertions.assertThat(executorDir.resolve("DataTransformPassThroughExecutor.java"))
                .exists();
        org.assertj.core.api.Assertions.assertThat(executorDir.resolve("DataTransformFieldMappingExecutor.java"))
                .exists();
        org.assertj.core.api.Assertions.assertThat(executorDir.resolve("DataTransformDefaultExecutor.java"))
                .doesNotExist();
        org.assertj.core.api.Assertions.assertThat(executorDir.resolve("DataTransformRequestExecutor.java"))
                .doesNotExist();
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
        List<Path> removedOrderCodePaths = List.of(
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

        org.assertj.core.api.Assertions.assertThat(removedOrderCodePaths)
                .as("订单功能后续不再支持，应用层、领域层和 DB 访问代码都应移除")
                .noneMatch(this::hasOrderCode);
    }

    @Test
    void alarmNotificationServiceDoesNotDependOnServletRequest() throws IOException {
        List<Path> servicePaths = List.of(
                Path.of("src/main/java/org/apollo/data/gateway/application/service/openapi/AlarmNotificationService.java"),
                Path.of("src/main/java/org/apollo/data/gateway/domain/service/openapi/AlarmNotificationServiceImpl.java")
        );

        for (Path servicePath : servicePaths) {
            org.assertj.core.api.Assertions.assertThat(Files.readString(servicePath))
                    .as("Alarm notification service layer should accept transport-neutral request data for future WebFlux/Netty migration")
                    .doesNotContain("HttpServletRequest")
                    .doesNotContain("jakarta.servlet");
        }
    }

    @Test
    void alarmNotificationFlowUsesReactiveHttpClientInsteadOfBlockingWrapper() throws IOException {
        Path controller = Path.of("src/main/java/org/apollo/data/gateway/interfaces/controller/openapi/AlarmController.java");
        Path service = Path.of("src/main/java/org/apollo/data/gateway/application/service/openapi/AlarmNotificationService.java");
        Path serviceImpl = Path.of("src/main/java/org/apollo/data/gateway/domain/service/openapi/AlarmNotificationServiceImpl.java");

        org.assertj.core.api.Assertions.assertThat(Files.readString(controller))
                .as("AlarmController should compose the reactive service Mono directly")
                .contains("Mono.defer")
                .doesNotContain("ApiFilterExecutionSupport.callBlocking");
        org.assertj.core.api.Assertions.assertThat(Files.readString(service))
                .as("Alarm notification business contract should be reactive")
                .contains("Mono<AlarmPushResultVO> sendDingTalk")
                .contains("Mono<AlarmPushResultVO> sendWechat");
        org.assertj.core.api.Assertions.assertThat(Files.readString(serviceImpl))
                .as("Alarm notification external HTTP call should use WebClient instead of Hutool's blocking HttpRequest")
                .contains("WebClient")
                .contains("bodyToMono(String.class)")
                .doesNotContain("cn.hutool.http.HttpRequest")
                .doesNotContain("cn.hutool.http.HttpResponse")
                .doesNotContain(".execute()");
    }

    @Test
    void alarmNotificationServiceDoesNotPersistPushLogsOnWebhookPath() throws IOException {
        Path notificationService = Path.of("src/main/java/org/apollo/data/gateway/domain/service/openapi/AlarmNotificationServiceImpl.java");

        org.assertj.core.api.Assertions.assertThat(Files.readString(notificationService))
                .as("Alarm webhook forwarding should not persist push logs on the request path")
                .doesNotContain("AlarmPushLogService")
                .doesNotContain("AlarmContentExtractor")
                .doesNotContain("AlarmPushLogEntity")
                .doesNotContain("asyncSave")
                .doesNotContain("repository.save")
                .doesNotContain("channel.getType(), requestUrl")
                .contains("AlarmChannel.DINGTALK.getRobotUrl()")
                .contains("AlarmChannel.WETALK.getRobotUrl()");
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

    private boolean containsDirectBlockCall(Path path) {
        try {
            return Files.readString(path).contains(".block(");
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private boolean hasOrderCode(Path path) {
        if (!Files.exists(path)) {
            return false;
        }
        if (Files.isRegularFile(path)) {
            return true;
        }
        try (Stream<Path> paths = Files.walk(path)) {
            return paths.anyMatch(Files::isRegularFile);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
