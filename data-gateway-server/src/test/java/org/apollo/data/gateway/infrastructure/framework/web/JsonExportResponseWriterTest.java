package org.apollo.data.gateway.infrastructure.framework.web;

import jakarta.servlet.ServletOutputStream;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpHeaders;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link JsonExportResponseWriter} 行为守护：附件响应头、流内容与失败吞并。
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class JsonExportResponseWriterTest {

    @Mock
    private HttpServletResponse response;
    @Mock
    private ServletOutputStream servletOutputStream;

    private final ByteArrayOutputStream captured = new ByteArrayOutputStream();

    @BeforeEach
    void setUp() throws IOException {
        doAnswer(invocation -> {
            byte[] buffer = invocation.getArgument(0);
            int offset = invocation.getArgument(1);
            int length = invocation.getArgument(2);
            captured.write(buffer, offset, length);
            return null;
        }).when(servletOutputStream).write(any(byte[].class), anyInt(), anyInt());
        when(response.getOutputStream()).thenReturn(servletOutputStream);
    }

    @Test
    void writesPrettyJsonAttachmentWithTimestampedFilename() throws IOException {
        JsonExportResponseWriter.writeJsonAttachment(response, "demo_export_config", Map.of("k", "v"));

        verify(response).reset();
        verify(response).setHeader(org.mockito.ArgumentMatchers.eq(HttpHeaders.CONTENT_DISPOSITION),
                org.mockito.ArgumentMatchers.contains("demo_export_config"));
        String json = captured.toString(StandardCharsets.UTF_8);
        assertThat(json).contains("\"k\"").contains("v");
    }

    @Test
    void writeFailureIsSwallowedWithoutRethrow() throws IOException {
        when(response.getOutputStream()).thenThrow(new IOException("stream broken"));

        assertThatCode(() -> JsonExportResponseWriter.writeJsonAttachment(
                response, "demo_export_config", Map.of("k", "v"))).doesNotThrowAnyException();
    }

    @Test
    void servletOutputFailureIsSwallowed() throws IOException {
        doAnswer(invocation -> {
            throw new IOException("write broken");
        }).when(servletOutputStream).write(any(byte[].class), anyInt(), anyInt());

        assertThatCode(() -> JsonExportResponseWriter.writeJsonAttachment(
                response, "demo_export_config", Map.of("k", "v"))).doesNotThrowAnyException();
        // finally 仍会关闭输出流
        verify(servletOutputStream).close();
    }

    @Test
    void filenameIsUrlEncoded() throws IOException {
        // 文件名含非 ASCII 字符时经 URLEncoder 编码，响应头不出现原始中文
        JsonExportResponseWriter.writeJsonAttachment(response, "导出配置", Map.of("k", "v"));

        org.mockito.ArgumentCaptor<String> headerCaptor = org.mockito.ArgumentCaptor.forClass(String.class);
        verify(response).setHeader(org.mockito.ArgumentMatchers.eq(HttpHeaders.CONTENT_DISPOSITION), headerCaptor.capture());
        assertThat(headerCaptor.getValue()).doesNotContain("导出配置").contains("attachment;filename=");
    }
}
