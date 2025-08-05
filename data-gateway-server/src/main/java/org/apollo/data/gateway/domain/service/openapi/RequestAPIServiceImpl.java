package org.apollo.data.gateway.domain.service.openapi;

import cn.hutool.core.convert.Convert;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.apollo.data.gateway.application.service.openapi.RequestAPIService;
import org.apollo.data.gateway.domain.model.dto.openapi.OpenApiDataSignRequest;
import org.apollo.data.gateway.domain.repository.system.IpAccessRuleRepository;
import org.apollo.data.gateway.infrastructure.entity.system.IpAccessRule;
import org.apollo.data.gateway.infrastructure.framework.context.RequestDataParamHolder;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestDataParam;
import org.apollo.data.gateway.infrastructure.framework.handler.ApiDataHandler;
import org.apollo.data.gateway.infrastructure.framework.web.DefaultServerApiDataExchange;
import org.apollo.data.gateway.infrastructure.framework.web.ServerApiDataExchange;
import org.apollo.data.gateway.infrastructure.utils.IpCidrValidator;
import org.apollo.data.gateway.infrastructure.utils.ObjectUtils;
import org.phoenix.core.base.result.R;
import org.phoenix.core.json.JsonUtils;
import org.phoenix.core.support.ArgumentAssert;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.util.List;

/**
 * description: RequestAPI 服务实现类
 *
 * @author zhouxinlei
 * @since 2025-06-09 14:22:14
 */
@Service
public class RequestAPIServiceImpl implements RequestAPIService {

    @Autowired
    private ApiDataHandler apiDataHandler;
    @Autowired
    private IpAccessRuleRepository ipAccessRuleRepository;

    @Override
    public R transformRequest(String appId,
                              OpenApiDataSignRequest signRequest,
                              HttpServletRequest request,
                              HttpServletResponse response) {
        // 参数校验
        ArgumentAssert.notEmpty(appId, "应用ID不能为空");
        List<IpAccessRule> ipAccessRules = ipAccessRuleRepository.list(new LambdaQueryWrapper<IpAccessRule>()
                .eq(IpAccessRule::getAppId, appId)
                .eq(IpAccessRule::getStatus, Boolean.TRUE));
        IpCidrValidator.validateIpAccess(request, ipAccessRules);
        ArgumentAssert.notEmpty(signRequest.getCode(), "接口编码不能为空");
        ArgumentAssert.notEmpty(signRequest.getParam(), "请求数据不能为空");

        // 设置请求参数
        RequestDataParam requestDataParam = RequestDataParamHolder.get()
                .setTimestamp(signRequest.getTimestamp())
                .setNonce(signRequest.getNonce())
                .setSign(signRequest.getSign())
                .setAppId(appId)
                .setCode(signRequest.getCode())
                .setParam(signRequest.getParam());
        ServerApiDataExchange exchange = new DefaultServerApiDataExchange(requestDataParam, request, response);
        Object handleResult = apiDataHandler.handle(exchange);

        // 处理结果转换
        Object resultData = processResultData(handleResult);

        // 返回适当的结果
        return buildSuccessResponse(resultData);
    }


    private Object processResultData(Object handleResult) {
        if (handleResult == null) {
            return null;
        }
        // 处理列表结果
        if (handleResult instanceof List) {
            List<?> list = (List<?>) handleResult;
            return list.size() == 1 ? list.get(0) : list;
        }
        // 直接返回非列表结果
        return handleResult;
    }

    private R buildSuccessResponse(Object resultData) {
        if (resultData == null) {
            return R.success();
        }

        // 根据结果类型返回不同格式
        if (ObjectUtils.isPrimitiveWrapperOrString(resultData)) {
            return R.success(Convert.toStr(resultData));
        } else {
            return R.success(JsonUtils.getJson().toJson(resultData));
        }
    }

}
