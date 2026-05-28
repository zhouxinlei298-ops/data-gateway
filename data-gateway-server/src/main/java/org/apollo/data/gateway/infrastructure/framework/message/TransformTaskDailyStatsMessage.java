package org.apollo.data.gateway.infrastructure.framework.message;

import lombok.Data;
import lombok.experimental.Accessors;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTaskDailyStats;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Data
@Accessors(chain = true)
public class TransformTaskDailyStatsMessage {

    private List<TransformTaskDailyStats> statsList;

    private Map<String, Object> localContextMap = new HashMap<>();
}
