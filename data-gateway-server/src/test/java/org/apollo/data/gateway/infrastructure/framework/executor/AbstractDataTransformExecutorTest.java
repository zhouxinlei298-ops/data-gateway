package org.apollo.data.gateway.infrastructure.framework.executor;

import org.apollo.data.gateway.domain.repository.api.ApiRepository;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;
import org.apollo.data.gateway.infrastructure.framework.entity.ApplicationAPIData;
import org.apollo.data.gateway.infrastructure.framework.entity.TaskResponseData;
import org.apollo.data.gateway.infrastructure.framework.entity.TaskRpcInvocation;
import org.apollo.data.gateway.infrastructure.framework.enums.ApiRoleEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.DataTransformEnum;
import org.apollo.data.gateway.infrastructure.framework.web.DefaultServerApiDataExchange;
import org.apollo.data.gateway.infrastructure.framework.web.ServerApiDataExchange;
import org.apollo.gateway.common.entity.ApiData;
import org.apollo.gateway.common.entity.ResponseFieldData;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AbstractDataTransformExecutorTest {

    @Test
    void getOrLoadTargetApiDataReturnsTargetApi() {
        ApiRepository apiRepository = mock(ApiRepository.class);
        ApiData targetApiData = new ApiData().setAppId("target-app")
                .setModelCode("order")
                .setApiRole(ApiRoleEnum.TARGET.getCode());
        when(apiRepository.getApiDataByModelCode("target-app", "order")).thenReturn(targetApiData);
        TestDataTransformExecutor executor = new TestDataTransformExecutor(apiRepository);

        ApiData result = executor.getOrLoadTargetApiData(exchange(), "target-app", "order");

        assertThat(result).isSameAs(targetApiData);
    }

    @Test
    void getOrLoadTargetApiDataRejectsSourceApi() {
        ApiRepository apiRepository = mock(ApiRepository.class);
        when(apiRepository.getApiDataByModelCode("target-app", "order"))
                .thenReturn(new ApiData().setAppId("target-app")
                        .setModelCode("order")
                        .setApiRole(ApiRoleEnum.SOURCE.getCode()));
        TestDataTransformExecutor executor = new TestDataTransformExecutor(apiRepository);

        assertThatThrownBy(() -> executor.getOrLoadTargetApiData(exchange(), "target-app", "order"))
                .hasMessageContaining("目标API接口用途角色必须为TARGET");
    }

    private static ServerApiDataExchange exchange() {
        return new DefaultServerApiDataExchange(null, null, null);
    }

    private static class TestDataTransformExecutor extends AbstractDataTransformExecutor {

        private TestDataTransformExecutor(ApiRepository apiRepository) {
            this.apiRepository = apiRepository;
        }

        @Override
        public TaskRpcInvocation transformRequest(ServerApiDataExchange exchange,
                                                  ApplicationAPIData applicationApiData,
                                                  TransformTask transformTask) {
            return null;
        }

        @Override
        public Object transformResponse(ServerApiDataExchange exchange,
                                        TransformTask transformTask,
                                        TaskResponseData taskResponseData,
                                        List<ResponseFieldData> responseSchemaFields) {
            return null;
        }

        @Override
        public DataTransformEnum type() {
            return DataTransformEnum.PASS_THROUGH;
        }
    }
}
