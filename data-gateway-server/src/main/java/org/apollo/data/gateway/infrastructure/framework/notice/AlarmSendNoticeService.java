package org.apollo.data.gateway.infrastructure.framework.notice;

import org.apollo.data.gateway.infrastructure.entity.task.TransformTaskLog;

/**
 * description: 告警通知 服务类
 *
 * @author zhouxinlei
 * @since 2025-06-19 15:36:30
 */
public interface AlarmSendNoticeService {

    /**
     * 发送告警通知
     *
     * @param transformTaskLog 任务调用日志
     */
    void sendNotice(TransformTaskLog transformTaskLog);
}
