package org.apollo.data.gateway.domain.service.api;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apollo.data.gateway.application.service.api.ApiModelService;
import org.apollo.data.gateway.domain.convert.api.ApiModelConvert;
import org.apollo.data.gateway.domain.model.dto.api.ApiModelInfoDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiModelSaveDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiModelUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.api.ApiModelInfoVO;
import org.apollo.data.gateway.domain.repository.api.ApiModelRepository;
import org.apollo.data.gateway.infrastructure.entity.api.Api;
import org.apollo.data.gateway.infrastructure.entity.api.ApiModelInfo;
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
 * API模型 服务实现类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ApiModelServiceImpl implements ApiModelService {

    private final ApiModelRepository apiModelRepository;

    /**
     * 分页条件查询
     *
     * @param apiModelInfoDto: API模型DTO对象
     * @param page:            分页入参
     * @return Page<ApiModelVO>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public Page<ApiModelInfoVO> page(Page<ApiModelInfo> page, ApiModelInfoDTO apiModelInfoDto) {
        queryPageCheck(apiModelInfoDto);
        ApiModelInfo apiModelInfo = convertPageQueryApiModel(apiModelInfoDto);
        QueryWrapper<ApiModelInfo> queryWrapper = new QueryWrapper<>(apiModelInfo);
        queryWrapper.lambda().eq(StringUtils.isNotBlank(apiModelInfoDto.getCode()), ApiModelInfo::getCode, apiModelInfoDto.getCode());
        queryWrapper.lambda().eq(StringUtils.isNotBlank(apiModelInfoDto.getType()), ApiModelInfo::getType, apiModelInfoDto.getType());
        buildPageQueryWrapper(apiModelInfo, queryWrapper);
        Page<ApiModelInfo> apiModelPage = apiModelRepository.page(page, queryWrapper);
        return assignment(convertApiModelVoPage(apiModelPage));
    }

    /**
     * 分页条件检查
     *
     * @param apiModelInfoDto: API模型DTO对象
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void queryPageCheck(ApiModelInfoDTO apiModelInfoDto) {

    }

    /**
     * 分页查询模型转换
     *
     * @param apiModelInfoDto: API模型DTO对象
     * @return ApiModel
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private ApiModelInfo convertPageQueryApiModel(ApiModelInfoDTO apiModelInfoDto) {
        return ApiModelConvert.INSTANCE.convertApiModel(apiModelInfoDto);
    }

    /**
     * 构建分页查询条件
     *
     * @param apiModelInfo: API模型
     * @param queryWrapper: 查询Wrapper
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void buildPageQueryWrapper(ApiModelInfo apiModelInfo, QueryWrapper<ApiModelInfo> queryWrapper) {

    }

    /**
     * 分页,增强返回参数追加
     *
     * @param apiModelVOPage: 分页显示VO
     * @return Page<ApiModel>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private Page<ApiModelInfoVO> assignment(Page<ApiModelInfoVO> apiModelVOPage) {
        apiModelVOPage.getRecords().forEach(apiModelInfoVo -> {
        });
        return apiModelVOPage;
    }

    /**
     * 分页显示模型转换
     *
     * @param page: 分页显示VO
     * @return Page<ApiModel>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private Page<ApiModelInfoVO> convertApiModelVoPage(Page<ApiModelInfo> page) {
        return ApiModelConvert.INSTANCE.convertApiModelVoPage(page);
    }

    /**
     * 集合条件查询
     *
     * @param apiModelInfoDto: API模型DTO对象
     * @return List<ApiModelVO>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public List<ApiModelInfoVO> list(ApiModelInfoDTO apiModelInfoDto) {
        queryListCheck(apiModelInfoDto);
        ApiModelInfo apiModelInfo = convertApiModelListQuery(apiModelInfoDto);
        QueryWrapper<ApiModelInfo> queryWrapper = new QueryWrapper<>(apiModelInfo);
        buildListQueryWrapper(apiModelInfo, queryWrapper);
        List<ApiModelInfo> apiModelInfoList = apiModelRepository.list(queryWrapper);
        List<ApiModelInfoVO> apiModelInfoVoList = convertApiModelVoList(apiModelInfoList);
        return assignment(apiModelInfoVoList);
    }

    /**
     * 集合条件检查
     *
     * @param apiModelInfoDto: API模型DTO对象
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void queryListCheck(ApiModelInfoDTO apiModelInfoDto) {

    }

    /**
     * 列表查询模型转换
     *
     * @param apiModelInfoDto: API模型DTO对象
     * @return Page<ApiModel>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private ApiModelInfo convertApiModelListQuery(ApiModelInfoDTO apiModelInfoDto) {
        return ApiModelConvert.INSTANCE.convertApiModel(apiModelInfoDto);
    }

    /**
     * 构建列表查询条件
     *
     * @param apiModelInfo: API模型
     * @param queryWrapper: 查询Wrapper
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void buildListQueryWrapper(ApiModelInfo apiModelInfo, QueryWrapper<ApiModelInfo> queryWrapper) {

    }

    /**
     * 列表显示模型转换
     *
     * @param apiModelInfoList: API模型列表
     * @return List<ApiModelVO>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    public List<ApiModelInfoVO> convertApiModelVoList(List<ApiModelInfo> apiModelInfoList) {
        return ApiModelConvert.INSTANCE.convertApiModelVoList(apiModelInfoList);
    }

    /**
     * 集合,增强返回参数追加
     *
     * @param apiModelInfoVoList: API模型VO列表
     * @return List<ApiModel>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private List<ApiModelInfoVO> assignment(List<ApiModelInfoVO> apiModelInfoVoList) {
        apiModelInfoVoList.forEach(apiModelInfoVo -> {
        });
        return apiModelInfoVoList;
    }

    @Override
    public List<ApiModelInfoVO> apiModelFilterList(ApiModelInfoDTO apiModelInfoDto) {
        queryListCheck(apiModelInfoDto);
        ApiModelInfo apiModelInfo = convertApiModelListQuery(apiModelInfoDto);
        QueryWrapper<ApiModelInfo> queryWrapper = new QueryWrapper<>(apiModelInfo);
        buildListQueryWrapper(apiModelInfo, queryWrapper);
        queryWrapper.select("DISTINCT(code) as code ", "name", "status");
        List<ApiModelInfo> apiModelInfoList = apiModelRepository.list(queryWrapper);
        return convertApiModelVoList(apiModelInfoList);
    }

    /**
     * 单条条件查询
     *
     * @param id: id
     * @return ApiModelVO
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public ApiModelInfoVO getById(Long id) {
        ApiModelInfo apiModelInfo = apiModelRepository.getById(id);
        ApiModelInfoVO apiModelInfoVo = convertApiModelVo(apiModelInfo);
        return assignment(apiModelInfoVo);
    }

    /**
     * 详情显示模型转换
     *
     * @param apiModelInfo: API模型
     * @return ApiModelVO
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private ApiModelInfoVO convertApiModelVo(ApiModelInfo apiModelInfo) {
        return ApiModelConvert.INSTANCE.convertApiModelVo(apiModelInfo);
    }

    /**
     * 单条，增强返回参数追加
     *
     * @param apiModelInfoVo: API模型VO
     * @return ApiModel
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private ApiModelInfoVO assignment(ApiModelInfoVO apiModelInfoVo) {
        return apiModelInfoVo;
    }

    /**
     * 新增API模型
     *
     * @param apiModelSaveDto API模型新增对象
     * @return boolean
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 36000, rollbackFor = Exception.class)
    public boolean save(ApiModelSaveDTO apiModelSaveDto) {
        saveCheck(apiModelSaveDto);
        ApiModelInfo apiModelInfo = convertApiModelSaveModel(apiModelSaveDto);
        return apiModelRepository.save(apiModelInfo);
    }

    /**
     * 保存检查
     *
     * @param apiModelSaveDto: API模型保存Dto
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void saveCheck(ApiModelSaveDTO apiModelSaveDto) {
        long count = apiModelRepository.count(new LambdaQueryWrapper<ApiModelInfo>()
                .eq(ApiModelInfo::getType, apiModelSaveDto.getType())
                .eq(ApiModelInfo::getCode, apiModelSaveDto.getCode()));
        ArgumentAssert.isTrue(count == 0, "API模型编码重复");
    }

    /**
     * 新增模型转换
     *
     * @param apiModelSaveDto: API模型保存Dto
     * @return ApiModel
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private ApiModelInfo convertApiModelSaveModel(ApiModelSaveDTO apiModelSaveDto) {
        return ApiModelConvert.INSTANCE.convertApiModel(apiModelSaveDto);
    }

    /**
     * 修改API模型
     *
     * @param apiModelUpdateDto API模型修改Dto
     * @return boolean
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 36000, rollbackFor = Exception.class)
    public boolean updateById(ApiModelUpdateDTO apiModelUpdateDto) {
        updateCheck(apiModelUpdateDto);
        ApiModelInfo apiModelInfo = convertUpdateApiModelModel(apiModelUpdateDto);
        LambdaUpdateWrapper<ApiModelInfo> lambdaUpdateWrapper = new LambdaUpdateWrapper<>();
        buildUpdateWrapper(apiModelInfo, lambdaUpdateWrapper);
        return apiModelRepository.update(apiModelInfo, lambdaUpdateWrapper);
    }

    /**
     * 更新检查
     *
     * @param apiModelUpdateDto: API模型更新对象
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void updateCheck(ApiModelUpdateDTO apiModelUpdateDto) {
        long count = apiModelRepository.count(new LambdaQueryWrapper<ApiModelInfo>()
                .ne(ApiModelInfo::getId, apiModelUpdateDto.getId())
                .eq(ApiModelInfo::getType, apiModelUpdateDto.getType())
                .eq(ApiModelInfo::getCode, apiModelUpdateDto.getCode()));
        ArgumentAssert.isTrue(count == 0, "API模型编码重复");
    }

    /**
     * 构建修改条件
     *
     * @param apiModelInfo:  API模型
     * @param updateWrapper: 更新Wrapper
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void buildUpdateWrapper(ApiModelInfo apiModelInfo, LambdaUpdateWrapper<ApiModelInfo> updateWrapper) {
        // 更新条件以及设值
        updateWrapper.eq(ApiModelInfo::getId, apiModelInfo.getId());
    }

    /**
     * 修改模型转换
     *
     * @param apiModelUpdateDto: API模型更新对象
     * @return ApiModel
     * @author zhouxinlei
     * @since 2025-06-09
     */
    public ApiModelInfo convertUpdateApiModelModel(ApiModelUpdateDTO apiModelUpdateDto) {
        ArgumentAssert.notNull(apiModelUpdateDto.getId(), "id不能为空");
        return ApiModelConvert.INSTANCE.convertApiModel(apiModelUpdateDto);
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
        return apiModelRepository.removeById(id);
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
     * @param apiModelInfoDto API模型导出DTO
     * @param response        http response
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public void exportData(ApiModelInfoDTO apiModelInfoDto, HttpServletResponse response) {

    }
}

