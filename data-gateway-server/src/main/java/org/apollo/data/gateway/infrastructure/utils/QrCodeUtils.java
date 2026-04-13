package org.apollo.data.gateway.infrastructure.utils;

import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.extra.qrcode.QrCodeUtil;
import cn.hutool.extra.qrcode.QrConfig;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import com.github.sparkzxl.core.support.ArgumentException;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Base64;

/**
 * description:
 *
 * @author zhouxinlei
 * @since 2025-06-13 17:31:52
 */
public class QrCodeUtils {
    public static String generateQrCodeBase64(String content, int width, int height) {
        try {
            QrConfig config = new QrConfig(width, height);
            config.setErrorCorrection(ErrorCorrectionLevel.H);
            BufferedImage image = QrCodeUtil.generate(content, config);
            return convertBufferedImageToBase64(image);
        } catch (Exception e) {
            throw new ArgumentException("二维码生成失败,原因:%s", e.getMessage());
        }
    }

    public static String generateQrCodeBase64WithPrefix(String content, int width, int height) {
        return StrUtil.concat(true, "data:image/png;base64,", generateQrCodeBase64(content, width, height));
    }

    /**
     * 将BufferedImage转换成Base64
     *
     * @param image 图片信息
     * @return base64
     */
    private static String convertBufferedImageToBase64(BufferedImage image) throws IOException {
        ByteArrayOutputStream os = new ByteArrayOutputStream();
        ImageIO.write(image, "png", os);
        byte[] imageBytes = os.toByteArray();
        return Base64.getEncoder().encodeToString(imageBytes);
    }
}
