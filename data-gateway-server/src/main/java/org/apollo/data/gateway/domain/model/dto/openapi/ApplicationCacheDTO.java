package org.apollo.data.gateway.domain.model.dto.openapi;

import io.swagger.v3.oas.annotations.media.Schema;



import lombok.*;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * <p>
 * 应用缓存DTO对象
 * </p>
 *
 * @author zhouxinlei
 * @since 2022-12-06
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = false)
@Schema(description = "应用缓存DTO对象")
public class ApplicationCacheDTO implements Serializable {

    private static final long serialVersionUID = 5155829581652675564L;
    @Schema(description = "key")
    private String key;

}
