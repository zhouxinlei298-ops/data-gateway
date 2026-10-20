package org.apollo.open.docking.entity;

import java.io.Serializable;

import lombok.*;
import lombok.experimental.Accessors;

/**
 * @author leo
 * @version v1.0.0
 * @Description : 对外统一签名接口请求对象
 * @Create on : 2024/7/26 14:13
 * @since 2026-10-20
 * @see OpenApiBasicRequest
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = false)
@Deprecated
public class OpenApiSignRequest extends OpenApiBasicRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    private String timestamp;

    private String nonce;

    private String sign;

    private Boolean verifySign = true;

    private Boolean addSign = false;

}
