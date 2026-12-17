package org.apollo.data.gateway.domain.service.system;

import jakarta.validation.Validation;
import java.util.Arrays;
import java.util.List;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.google.common.net.HttpHeaders;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apollo.data.gateway.domain.model.dto.system.SmsRecordDTO;
import org.apollo.data.gateway.domain.model.dto.system.TenantSmsConfigSaveDTO;
import org.apollo.data.gateway.domain.model.vo.system.SmsRecordVO;
import org.apollo.data.gateway.domain.repository.system.SmsRecordRepository;
import org.apollo.data.gateway.infrastructure.entity.system.SmsRecord;
import org.apollo.data.gateway.interfaces.controller.system.SmsRecordController;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.bind.annotation.RequestMapping;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * 管理端只读记录与业务编码契约。
 *
 * @author zhouxinlei
 * @since 2026-10-20
 */
class SmsManagementContractTest {

    @Test
    void recordControllerExposesReadOperationsOnly() {
        assertThat(SmsRecordController.class.getAnnotation(RequestMapping.class).value())
            .containsExactly("/admin/sms-record");
        assertThat(Arrays.stream(SmsRecordController.class.getDeclaredMethods()).map(java.lang.reflect.Method::getName))
            .containsExactlyInAnyOrder("smsRecordPage", "smsRecordList", "getSmsRecordById", "exportData");
    }

    @Test
    void mountRequiresExplicitTenantAndStatus() {
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var violations = factory.getValidator().validate(new TenantSmsConfigSaveDTO());
            assertThat(violations.stream().map(v -> v.getPropertyPath().toString())).contains("tenantId", "smsConfigId",
                    "isDefault", "status");
        }
    }

    @Test
    void businessEnumDoesNotContainProviderConfiguration() throws Exception {
        var type = org.apollo.gateway.common.enums.SmsTemplateEnum.class;
        assertThat(Arrays.stream(type.getDeclaredFields()).map(java.lang.reflect.Field::getName)).doesNotContain("id",
                "template");
        assertThat(Arrays.stream(type.getDeclaredMethods()).map(java.lang.reflect.Method::getName))
            .doesNotContain("getId", "getById", "getTemplate");
        assertThat(new ObjectMapper().writeValueAsString(type.getEnumConstants()[0])).isEqualTo("\"REGISTER\"");
    }

    @Test
    void exportsReadOnlyRecordsAndNeutralizesSpreadsheetFormulas() throws Exception {
        SmsRecordRepository repository = mock(SmsRecordRepository.class);
        SmsRecord record = new SmsRecord().setId(1L)
            .setTitle("=1+1")
            .setReceiver("13800000000")
            .setContext("a,\"b\"\nc")
            .setStatus(1);
        Page<SmsRecord> page = new Page<>(1, 500, 1);
        page.setRecords(List.of(record));
        when(repository.page(any(), any())).thenReturn(page);
        var response = new MockHttpServletResponse();

        new SmsRecordServiceImpl(repository).exportData(new SmsRecordDTO(), response);

        assertThat(response.getContentType()).startsWith("text/csv");
        assertThat(response.getHeader(HttpHeaders.CONTENT_DISPOSITION)).contains("sms-records.csv");
        assertThat(response.getContentAsString()).contains("'=1+1", "a,\"\"b\"\"\nc", "138****0000");
        assertThat(response.getContentAsString()).doesNotContain("13800000000");
    }

    /**
     * 管理端分页和详情均不得返回完整接收号码。
     */
    @Test
    void masksReceiverInPageAndDetail() {
        SmsRecordRepository repository = mock(SmsRecordRepository.class);
        Page<SmsRecord> page = new Page<>(1, 10, 1);
        page.setRecords(List.of(new SmsRecord().setId(1L).setReceiver("13800000000")));
        when(repository.page(any(), any())).thenReturn(page);
        when(repository.getById(1L)).thenReturn(new SmsRecord().setId(1L).setReceiver("13800000000"));
        SmsRecordServiceImpl service = new SmsRecordServiceImpl(repository);

        Page<SmsRecordVO> result = service.page(new Page<>(1, 10), new SmsRecordDTO());
        SmsRecordVO detail = service.getById(1L);

        assertThat(result.getRecords().getFirst().getReceiver()).isEqualTo("138****0000");
        assertThat(detail.getReceiver()).isEqualTo("138****0000");
    }

    /**
     * 导出过程中新增更大的记录 ID 不得挤动后续批次，导致旧记录重复或遗漏。
     */
    @Test
    void exportDoesNotRepeatRecordsWhenNewRowsArriveBetweenBatches() throws Exception {
        SmsRecordRepository repository = mock(SmsRecordRepository.class);
        List<SmsRecord> records = new java.util.ArrayList<>();
        for (long id = 501; id >= 1; id--) {
            records.add(new SmsRecord().setId(id).setTitle("record-" + id));
        }
        var calls = new java.util.concurrent.atomic.AtomicInteger();
        when(repository.page(any(), any())).thenAnswer(invocation -> {
            Page<SmsRecord> requested = invocation.getArgument(0);
            com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<SmsRecord> wrapper = invocation.getArgument(1);
            if (calls.incrementAndGet() == 2) {
                records.addFirst(new SmsRecord().setId(502L).setTitle("new-record"));
            }
            assertThat(requested.getSize()).isEqualTo(500);
            String sql = wrapper.getSqlSegment();
            Long cursor = sql.contains("id <")
                    ? ((Number) wrapper.getParamNameValuePairs().values().iterator().next()).longValue() : null;
            var eligible = records.stream().filter(record -> cursor == null || record.getId() < cursor).toList();
            requested.setTotal(eligible.size());
            requested.setRecords(eligible.stream()
                .skip((requested.getCurrent() - 1) * requested.getSize())
                .limit(requested.getSize())
                .toList());
            return requested;
        });
        var response = new MockHttpServletResponse();

        new SmsRecordServiceImpl(repository).exportData(new SmsRecordDTO(), response);

        List<String> exported = response.getContentAsString().lines().skip(1).toList();
        assertThat(exported).hasSize(501).doesNotHaveDuplicates();
        assertThat(exported.getLast()).startsWith("\"1\",\"record-1\"");
        assertThat(response.getContentAsString()).doesNotContain("new-record");
        assertThat(calls.get()).isEqualTo(2);
    }

}
