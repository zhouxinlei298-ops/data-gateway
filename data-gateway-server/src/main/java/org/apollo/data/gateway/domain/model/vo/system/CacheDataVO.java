package org.apollo.data.gateway.domain.model.vo.system;

import com.github.sparkzxl.core.entity.cache.CacheExpireKey;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * <p>
 * 数据词典VO对象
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
@Schema(description = "缓存数据VO对象")
public class CacheDataVO extends CacheExpireKey implements Serializable {

    private static final long serialVersionUID = 4207700127553011L;
    @Schema(description = "缓存值")
    private String data;

}
