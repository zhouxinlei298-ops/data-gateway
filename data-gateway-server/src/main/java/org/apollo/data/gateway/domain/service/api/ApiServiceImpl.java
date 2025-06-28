package org.apollo.data.gateway.domain.service.api;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.api.ApiService;
import org.apollo.data.gateway.domain.convert.api.ApiConvert;
import org.apollo.data.gateway.domain.model.dto.api.ApiDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiSaveDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.api.ApiVO;
import org.apollo.data.gateway.domain.repository.api.ApiModelRepository;
import org.apollo.data.gateway.domain.repository.api.ApiRepository;
import org.apollo.data.gateway.domain.repository.application.ApplicationRepository;
import org.apollo.data.gateway.infrastructure.entity.api.Api;
import org.apollo.data.gateway.infrastructure.entity.application.Application;
import org.apollo.data.gateway.infrastructure.framework.enums.RpcTypeEnum;
import org.phoenix.core.support.ArgumentAssert;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import java.util.List;

/**
 * <p>
 * API接口定义 服务实现类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ApiServiceImpl implements ApiService {

    private final ApiRepository apiRepository;
    private final ApplicationRepository applicationRepository;
    private final ApiModelRepository apiModelRepository;

    /**
     * 分页条件查询
     *
     * @param apiDto: API接口定义DTO对象
     * @param page:   分页入参
     * @return Page<ApiVO>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public Page<ApiVO> page(Page<Api> page, ApiDTO apiDto) {
        queryPageCheck(apiDto);
        Api api = convertPageQueryApi(apiDto);
        QueryWrapper<Api> queryWrapper = new QueryWrapper<>(api);
        buildPageQueryWrapper(api, queryWrapper);
        Page<Api> apiPage = apiRepository.page(page, queryWrapper);
        return assignment(convertApiVoPage(apiPage));
    }

    /**
     * 分页条件检查
     *
     * @param apiDto: API接口定义DTO对象
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void queryPageCheck(ApiDTO apiDto) {

    }

    /**
     * 分页查询模型转换
     *
     * @param apiDto: API接口定义DTO对象
     * @return Api
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private Api convertPageQueryApi(ApiDTO apiDto) {
        return ApiConvert.INSTANCE.convertApi(apiDto);
    }

    /**
     * 构建分页查询条件
     *
     * @param api:          API接口定义
     * @param queryWrapper: 查询Wrapper
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void buildPageQueryWrapper(Api api, QueryWrapper<Api> queryWrapper) {

    }

    /**
     * 分页,增强返回参数追加
     *
     * @param apiVOPage: 分页显示VO
     * @return Page<Api>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private Page<ApiVO> assignment(Page<ApiVO> apiVOPage) {
        apiVOPage.getRecords().forEach(apiVO -> {
        });
        return apiVOPage;
    }

    /**
     * 分页显示模型转换
     *
     * @param page: 分页显示VO
     * @return Page<Api>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private Page<ApiVO> convertApiVoPage(Page<Api> page) {
        return ApiConvert.INSTANCE.convertApiVoPage(page);
    }

    /**
     * 集合条件查询
     *
     * @param apiDto: API接口定义DTO对象
     * @return List<ApiVO>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public List<ApiVO> list(ApiDTO apiDto) {
        queryListCheck(apiDto);
        Api api = convertApiListQuery(apiDto);
        QueryWrapper<Api> queryWrapper = new QueryWrapper<>(api);
        buildListQueryWrapper(api, queryWrapper);
        List<Api> apiList = apiRepository.list(queryWrapper);
        List<ApiVO> apiVoList = convertApiVoList(apiList);
        return assignment(apiVoList);
    }

    /**
     * 集合条件检查
     *
     * @param apiDto: API接口定义DTO对象
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void queryListCheck(ApiDTO apiDto) {

    }

    /**
     * 列表查询模型转换
     *
     * @param apiDto: API接口定义DTO对象
     * @return Page<Api>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private Api convertApiListQuery(ApiDTO apiDto) {
        return ApiConvert.INSTANCE.convertApi(apiDto);
    }

    /**
     * 构建列表查询条件
     *
     * @param api:          API接口定义
     * @param queryWrapper: 查询Wrapper
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void buildListQueryWrapper(Api api, QueryWrapper<Api> queryWrapper) {

    }

    /**
     * 列表显示模型转换
     *
     * @param apiList: API接口定义列表
     * @return List<ApiVO>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    public List<ApiVO> convertApiVoList(List<Api> apiList) {
        return ApiConvert.INSTANCE.convertApiVoList(apiList);
    }

    /**
     * 集合,增强返回参数追加
     *
     * @param apiVoList: API接口定义VO列表
     * @return List<Api>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private List<ApiVO> assignment(List<ApiVO> apiVoList) {
        apiVoList.forEach(apiVO -> {
        });
        return apiVoList;
    }

    /**
     * 单条条件查询
     *
     * @param id: id
     * @return ApiVO
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public ApiVO getById(Long id) {
        Api api = apiRepository.getById(id);
        ApiVO apiVo = convertApiVo(api);
        return assignment(apiVo);
    }

    /**
     * 详情显示模型转换
     *
     * @param api: API接口定义
     * @return ApiVO
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private ApiVO convertApiVo(Api api) {
        return ApiConvert.INSTANCE.convertApiVo(api);
    }

    /**
     * 单条，增强返回参数追加
     *
     * @param apiVO: API接口定义VO
     * @return Api
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private ApiVO assignment(ApiVO apiVO) {
        return apiVO;
    }

    /**
     * 新增API接口定义
     *
     * @param apiSaveDto API接口定义新增对象
     * @return boolean
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 36000, rollbackFor = Exception.class)
    public boolean save(ApiSaveDTO apiSaveDto) {
        saveCheck(apiSaveDto);
        Api api = convertApiSaveModel(apiSaveDto);
        return apiRepository.save(api);
    }

    /**
     * 保存检查
     *
     * @param apiSaveDto: API接口定义保存Dto
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void saveCheck(ApiSaveDTO apiSaveDto) {
        Application application = applicationRepository.getByAppId(apiSaveDto.getAppId());
        ArgumentAssert.notNull(application, "应用不存在");
        apiSaveDto.setAppType(application.getAppType());
        apiSaveDto.setAppName(application.getAppName());
        String rpcType = apiSaveDto.getRpcType();
        if (RpcTypeEnum.HTTP.getCode().equals(rpcType)) {
            ArgumentAssert.notEmpty(apiSaveDto.getRequestMethod(), "HTTP方法不能为空");
        }
        long count = apiRepository.count(new LambdaQueryWrapper<Api>().eq(Api::getAppId, apiSaveDto.getAppId())
                .eq(Api::getModelCode, apiSaveDto.getModelCode()));
        ArgumentAssert.isTrue(count == 0, "每个应用目前仅支持配置一个API模型接口");
    }

    /**
     * 新增模型转换
     *
     * @param apiSaveDto: API接口定义保存Dto
     * @return Api
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private Api convertApiSaveModel(ApiSaveDTO apiSaveDto) {
        return ApiConvert.INSTANCE.convertApi(apiSaveDto);
    }

    /**
     * 修改API接口定义
     *
     * @param apiUpdateDto API接口定义修改Dto
     * @return boolean
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 36000, rollbackFor = Exception.class)
    public boolean updateById(ApiUpdateDTO apiUpdateDto) {
        updateCheck(apiUpdateDto);
        Api api = convertUpdateApiModel(apiUpdateDto);
        LambdaUpdateWrapper<Api> lambdaUpdateWrapper = new LambdaUpdateWrapper<>();
        buildUpdateWrapper(api, lambdaUpdateWrapper);
        return apiRepository.update(api, lambdaUpdateWrapper);
    }

    /**
     * 更新检查
     *
     * @param apiUpdateDto: API接口定义更新对象
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void updateCheck(ApiUpdateDTO apiUpdateDto) {
        apiUpdateDto.setAppId(null);
        apiUpdateDto.setAppType(null);
        apiUpdateDto.setAppName(null);
        String rpcType = apiUpdateDto.getRpcType();
        if (RpcTypeEnum.HTTP.getCode().equals(rpcType)) {
            ArgumentAssert.notEmpty(apiUpdateDto.getRequestMethod(), "HTTP方法不能为空");
        }
        long count = apiRepository.count(new LambdaQueryWrapper<Api>()
                .ne(Api::getId, apiUpdateDto.getId())
                .eq(Api::getAppId, apiUpdateDto.getAppId())
                .eq(Api::getModelCode, apiUpdateDto.getModelCode()));
        ArgumentAssert.isTrue(count == 0, "每个应用目前仅支持配置一个API模型接口");
    }

    /**
     * 构建修改条件
     *
     * @param api:           API接口定义
     * @param updateWrapper: 更新Wrapper
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void buildUpdateWrapper(Api api, LambdaUpdateWrapper<Api> updateWrapper) {
        // 更新条件以及设值
        updateWrapper.eq(Api::getId, api.getId());
    }

    /**
     * 修改模型转换
     *
     * @param apiUpdateDto: API接口定义更新对象
     * @return Api
     * @author zhouxinlei
     * @since 2025-06-09
     */
    public Api convertUpdateApiModel(ApiUpdateDTO apiUpdateDto) {
        ArgumentAssert.notNull(apiUpdateDto.getId(), "id不能为空");
        return ApiConvert.INSTANCE.convertApi(apiUpdateDto);
    }

    /**
     * 删除
     *
     * @param id: id
     * @return boolean
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 36000, rollbackFor = Exception.class)
    public boolean deleteById(Long id) {
        return apiRepository.removeById(id);
    }

    /**
     * Excel导入
     *
     * @param multipartFile: 文件
     * @return Integer
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public Integer importExcel(MultipartFile multipartFile) {
        return 0;
    }

    /**
     * Excel导出
     *
     * @param apiDto   API接口定义导出DTO
     * @param response http response
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public void exportData(ApiDTO apiDto, HttpServletResponse response) {

    }
}

