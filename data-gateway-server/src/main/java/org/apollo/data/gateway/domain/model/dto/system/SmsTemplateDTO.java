package org.apollo.data.gateway.domain.model.dto.system;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.*;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.util.Set;
import java.util.TreeMap;

/**
 * <p>
 * 短信消息记录DTO对象
 * </p>
 *
 * @author sys_sms_record
 * @since 2023-11-30
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = false)
@ApiModel(value = "SmsTemplateDTO", description = "短信模版DTO对象")
public class SmsTemplateDTO implements Serializable {

    private static final long serialVersionUID = 8913748894699753962L;

    @ApiModelProperty(value = "短信手机号码")
    private Set<String> phones;

    @ApiModelProperty(value = "短信数据")
    private TreeMap<String,Object> templateParams;

    @ApiModelProperty(value = "短信类型")
    private String smsType;

    @ApiModelProperty(value = "短信模板")
    private String template;

    @ApiModelProperty(value = "短信描述")
    private String desc;


}
