package org.apollo.data.gateway.infrastructure.framework.web;

import cn.hutool.core.io.IoUtil;
import com.github.sparkzxl.core.json.JsonUtils;
import jakarta.servlet.ServletOutputStream;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.http.entity.ContentType;
import org.springframework.http.HttpHeaders;

import java.io.IOException;
import java.io.InputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

/**
 * JSON 配置导出响应写出工具：统一「附件响应头 + 流拷贝 + 资源关闭」固定组合。
 *
 * <p>文件名为「调用方前缀 + 当前时间戳 + .json」，前缀同时用于导出失败日志定位。
 * 写出失败仅记录日志，不向调用方抛出；流关闭异常保持向外传播的既有行为。</p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Slf4j
public final class JsonExportResponseWriter {

    private static final int BUFFER_SIZE = 1024;

    private JsonExportResponseWriter() {
    }

    /**
     * 将数据序列化为格式化 JSON 并以附件形式写入响应流。
     *
     * @param response       http response
     * @param filenamePrefix 导出文件名前缀（不含时间戳与扩展名）
     * @param data           待序列化数据
     */
    public static void writeJsonAttachment(HttpServletResponse response, String filenamePrefix, Object data) throws IOException {
        // sparkzxl 序列化对空集合返回 null，统一按空数组处理
        String json = ObjectUtils.defaultIfNull(JsonUtils.getJson().toJsonPretty(data), "[]");
        InputStream inputStream = IoUtil.toUtf8Stream(json);
        ServletOutputStream outputStream = null;
        try {
            // 清空response
            response.reset();
            response.setContentType(ContentType.APPLICATION_OCTET_STREAM.getMimeType());
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            String filename = filenamePrefix.concat(System.currentTimeMillis() + ".json");
            response.setHeader(HttpHeaders.CONTENT_DISPOSITION, "attachment;filename=" + URLEncoder.encode(filename, StandardCharsets.UTF_8));
            outputStream = response.getOutputStream();
            int length;
            byte[] buffer = new byte[BUFFER_SIZE];
            while ((length = inputStream.read(buffer)) != -1) {
                outputStream.write(buffer, 0, length);
            }
        } catch (IOException e) {
            log.error("导出JSON数据失败：filename={}, error={}", filenamePrefix, e.getMessage());
        } finally {
            if (Objects.nonNull(outputStream)) {
                outputStream.close();
            }
            if (Objects.nonNull(inputStream)) {
                inputStream.close();
            }
        }
    }
}
