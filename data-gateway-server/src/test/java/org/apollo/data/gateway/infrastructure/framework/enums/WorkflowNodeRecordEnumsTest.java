package org.apollo.data.gateway.infrastructure.framework.enums;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class WorkflowNodeRecordEnumsTest {

    @Test
    void triggerModeEnumDefinesSupportedCodesAndDefault() {
        assertThat(WorkflowNodeTriggerModeEnum.defaultMode().getCode()).isEqualTo("ONCE");
        assertThat(WorkflowNodeTriggerModeEnum.contains("ONCE")).isTrue();
        assertThat(WorkflowNodeTriggerModeEnum.contains("REPEATABLE")).isTrue();
        assertThat(WorkflowNodeTriggerModeEnum.contains("UNKNOWN")).isFalse();
    }

    @Test
    void repeatPolicyEnumDefinesSupportedCodesAndDefault() {
        assertThat(WorkflowNodeRepeatPolicyEnum.defaultPolicy().getCode()).isEqualTo("UPSERT");
        assertThat(WorkflowNodeRepeatPolicyEnum.contains("UPSERT")).isTrue();
        assertThat(WorkflowNodeRepeatPolicyEnum.contains("REJECT_DUPLICATE")).isTrue();
        assertThat(WorkflowNodeRepeatPolicyEnum.contains("APPEND_VERSION")).isTrue();
        assertThat(WorkflowNodeRepeatPolicyEnum.contains("UNKNOWN")).isFalse();
    }

    @Test
    void completionPolicyEnumDefinesSupportedCodesAndDefault() {
        assertThat(WorkflowNodeCompletionPolicyEnum.defaultPolicy().getCode()).isEqualTo("FIRST_SUCCESS");
        assertThat(WorkflowNodeCompletionPolicyEnum.contains("FIRST_SUCCESS")).isTrue();
        assertThat(WorkflowNodeCompletionPolicyEnum.contains("ALL_SUCCESS")).isTrue();
        assertThat(WorkflowNodeCompletionPolicyEnum.contains("COUNT_REACHED")).isTrue();
        assertThat(WorkflowNodeCompletionPolicyEnum.contains("MANUAL")).isTrue();
        assertThat(WorkflowNodeCompletionPolicyEnum.contains("UNKNOWN")).isFalse();
    }
}
