package org.apollo.data.gateway.domain.model.dto.system;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.*;
import lombok.experimental.Accessors;
import org.apollo.gateway.common.enums.SmsTemplateEnum;

import javax.validation.constraints.NotEmpty;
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
@ApiModel(value = "SmsSendDTO", description = "短信发送对象")
public class SmsSendDTO implements Serializable {

    private static final long serialVersionUID = 8396592383069546699L;
    @ApiModelProperty(value = "请求id")
    private String requestId;

    @ApiModelProperty(value = "短信手机号码")
    private Set<String> phones;

    @ApiModelProperty(value = "短信模板参数数据")
    private TreeMap<String, Object> templateParams;

    @ApiModelProperty(value = "短信模板")
    @NotEmpty(message = "短信模板不能为空")
    private String smsTemplate;


}
