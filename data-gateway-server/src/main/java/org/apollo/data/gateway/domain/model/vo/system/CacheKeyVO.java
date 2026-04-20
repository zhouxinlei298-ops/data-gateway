package org.apollo.data.gateway.domain.model.vo.system;

import io.swagger.v3.oas.annotations.media.Schema;



import lombok.*;
import lombok.experimental.Accessors;
import com.github.sparkzxl.core.entity.cache.CacheExpireKey;

import java.io.Serializable;

/**
 * <p>
 * 缓存VO对象
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = false)
@Schema(description = "缓存VO对象")
public class CacheKeyVO extends CacheExpireKey implements Serializable {

    private static final long serialVersionUID = -752468227160464060L;
    @Schema(description = "缓存id")
    private String id;

}
