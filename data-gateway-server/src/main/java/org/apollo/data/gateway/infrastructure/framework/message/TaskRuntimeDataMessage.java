package org.apollo.data.gateway.infrastructure.framework.message;

import lombok.Data;
import lombok.experimental.Accessors;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskLogDocument;
import org.apollo.data.gateway.infrastructure.entity.order.OrderData;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Data
@Accessors(chain = true)
public class TaskRuntimeDataMessage {

    private OrderData orderData;

    private List<TransformTaskInstanceDocument> taskInstances;

    private List<TransformTaskLogDocument> taskLogs;

    private Map<String, Object> localContextMap = new HashMap<>();
}
