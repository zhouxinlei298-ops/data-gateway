package org.apollo.data.gateway.domain.service.api;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.api.ApiRequestSchemaService;
import org.apollo.data.gateway.domain.convert.api.ApiRequestSchemaConvert;
import org.apollo.data.gateway.domain.model.dto.api.ApiRequestSchemaDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiRequestSchemaSaveDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiRequestSchemaUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.api.ApiRequestSchemaVO;
import org.apollo.data.gateway.domain.repository.api.ApiRequestSchemaRepository;
import org.apollo.data.gateway.infrastructure.entity.api.ApiRequestSchema;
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
 * API请求体结构定义 服务实现类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ApiRequestSchemaServiceImpl implements ApiRequestSchemaService {

    private final ApiRequestSchemaRepository apiRequestSchemaRepository;

    /**
     * 分页条件查询
     *
     * @param apiRequestSchemaDto: API请求体结构定义DTO对象
     * @param page:                分页入参
     * @return Page<ApiRequestSchemaVO>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public Page<ApiRequestSchemaVO> page(Page<ApiRequestSchema> page, ApiRequestSchemaDTO apiRequestSchemaDto) {
        queryPageCheck(apiRequestSchemaDto);
        ApiRequestSchema apiRequestSchema = convertPageQueryApiRequestSchema(apiRequestSchemaDto);
        QueryWrapper<ApiRequestSchema> queryWrapper = new QueryWrapper<>(apiRequestSchema);
        buildPageQueryWrapper(apiRequestSchema, queryWrapper);
        Page<ApiRequestSchema> apiRequestSchemaPage = apiRequestSchemaRepository.page(page, queryWrapper);
        return assignment(convertApiRequestSchemaVoPage(apiRequestSchemaPage));
    }

    /**
     * 分页条件检查
     *
     * @param apiRequestSchemaDto: API请求体结构定义DTO对象
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void queryPageCheck(ApiRequestSchemaDTO apiRequestSchemaDto) {

    }

    /**
     * 分页查询模型转换
     *
     * @param apiRequestSchemaDto: API请求体结构定义DTO对象
     * @return ApiRequestSchema
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private ApiRequestSchema convertPageQueryApiRequestSchema(ApiRequestSchemaDTO apiRequestSchemaDto) {
        return ApiRequestSchemaConvert.INSTANCE.convertApiRequestSchema(apiRequestSchemaDto);
    }

    /**
     * 构建分页查询条件
     *
     * @param apiRequestSchema: API请求体结构定义
     * @param queryWrapper:     查询Wrapper
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void buildPageQueryWrapper(ApiRequestSchema apiRequestSchema, QueryWrapper<ApiRequestSchema> queryWrapper) {

    }

    /**
     * 分页,增强返回参数追加
     *
     * @param apiRequestSchemaVOPage: 分页显示VO
     * @return Page<ApiRequestSchema>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private Page<ApiRequestSchemaVO> assignment(Page<ApiRequestSchemaVO> apiRequestSchemaVOPage) {
        apiRequestSchemaVOPage.getRecords().forEach(apiRequestSchemaVO -> {
        });
        return apiRequestSchemaVOPage;
    }

    /**
     * 分页显示模型转换
     *
     * @param page: 分页显示VO
     * @return Page<ApiRequestSchema>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private Page<ApiRequestSchemaVO> convertApiRequestSchemaVoPage(Page<ApiRequestSchema> page) {
        return ApiRequestSchemaConvert.INSTANCE.convertApiRequestSchemaVoPage(page);
    }

    /**
     * 集合条件查询
     *
     * @param apiRequestSchemaDto: API请求体结构定义DTO对象
     * @return List<ApiRequestSchemaVO>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public List<ApiRequestSchemaVO> list(ApiRequestSchemaDTO apiRequestSchemaDto) {
        queryListCheck(apiRequestSchemaDto);
        ApiRequestSchema apiRequestSchema = convertApiRequestSchemaListQuery(apiRequestSchemaDto);
        QueryWrapper<ApiRequestSchema> queryWrapper = new QueryWrapper<>(apiRequestSchema);
        buildListQueryWrapper(apiRequestSchema, queryWrapper);
        List<ApiRequestSchema> apiRequestSchemaList = apiRequestSchemaRepository.list(queryWrapper);
        List<ApiRequestSchemaVO> apiRequestSchemaVoList = convertApiRequestSchemaVoList(apiRequestSchemaList);
        return assignment(apiRequestSchemaVoList);
    }

    /**
     * 集合条件检查
     *
     * @param apiRequestSchemaDto: API请求体结构定义DTO对象
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void queryListCheck(ApiRequestSchemaDTO apiRequestSchemaDto) {

    }

    /**
     * 列表查询模型转换
     *
     * @param apiRequestSchemaDto: API请求体结构定义DTO对象
     * @return Page<ApiRequestSchema>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private ApiRequestSchema convertApiRequestSchemaListQuery(ApiRequestSchemaDTO apiRequestSchemaDto) {
        return ApiRequestSchemaConvert.INSTANCE.convertApiRequestSchema(apiRequestSchemaDto);
    }

    /**
     * 构建列表查询条件
     *
     * @param apiRequestSchema: API请求体结构定义
     * @param queryWrapper:     查询Wrapper
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void buildListQueryWrapper(ApiRequestSchema apiRequestSchema, QueryWrapper<ApiRequestSchema> queryWrapper) {

    }

    /**
     * 列表显示模型转换
     *
     * @param apiRequestSchemaList: API请求体结构定义列表
     * @return List<ApiRequestSchemaVO>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    public List<ApiRequestSchemaVO> convertApiRequestSchemaVoList(List<ApiRequestSchema> apiRequestSchemaList) {
        return ApiRequestSchemaConvert.INSTANCE.convertApiRequestSchemaVoList(apiRequestSchemaList);
    }

    /**
     * 集合,增强返回参数追加
     *
     * @param apiRequestSchemaVoList: API请求体结构定义VO列表
     * @return List<ApiRequestSchema>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private List<ApiRequestSchemaVO> assignment(List<ApiRequestSchemaVO> apiRequestSchemaVoList) {
        apiRequestSchemaVoList.forEach(apiRequestSchemaVO -> {
        });
        return apiRequestSchemaVoList;
    }

    /**
     * 单条条件查询
     *
     * @param id: id
     * @return ApiRequestSchemaVO
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public ApiRequestSchemaVO getById(Long id) {
        ApiRequestSchema apiRequestSchema = apiRequestSchemaRepository.getById(id);
        ApiRequestSchemaVO apiRequestSchemaVo = convertApiRequestSchemaVo(apiRequestSchema);
        return assignment(apiRequestSchemaVo);
    }

    /**
     * 详情显示模型转换
     *
     * @param apiRequestSchema: API请求体结构定义
     * @return ApiRequestSchemaVO
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private ApiRequestSchemaVO convertApiRequestSchemaVo(ApiRequestSchema apiRequestSchema) {
        return ApiRequestSchemaConvert.INSTANCE.convertApiRequestSchemaVo(apiRequestSchema);
    }

    /**
     * 单条，增强返回参数追加
     *
     * @param apiRequestSchemaVO: API请求体结构定义VO
     * @return ApiRequestSchema
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private ApiRequestSchemaVO assignment(ApiRequestSchemaVO apiRequestSchemaVO) {
        return apiRequestSchemaVO;
    }

    /**
     * 新增API请求体结构定义
     *
     * @param apiRequestSchemaSaveDto API请求体结构定义新增对象
     * @return boolean
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 36000, rollbackFor = Exception.class)
    public boolean save(ApiRequestSchemaSaveDTO apiRequestSchemaSaveDto) {
        saveCheck(apiRequestSchemaSaveDto);
        ApiRequestSchema apiRequestSchema = convertApiRequestSchemaSaveModel(apiRequestSchemaSaveDto);
        return apiRequestSchemaRepository.save(apiRequestSchema);
    }

    /**
     * 保存检查
     *
     * @param apiRequestSchemaSaveDto: API请求体结构定义保存Dto
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void saveCheck(ApiRequestSchemaSaveDTO apiRequestSchemaSaveDto) {

    }

    /**
     * 新增模型转换
     *
     * @param apiRequestSchemaSaveDto: API请求体结构定义保存Dto
     * @return ApiRequestSchema
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private ApiRequestSchema convertApiRequestSchemaSaveModel(ApiRequestSchemaSaveDTO apiRequestSchemaSaveDto) {
        return ApiRequestSchemaConvert.INSTANCE.convertApiRequestSchema(apiRequestSchemaSaveDto);
    }

    /**
     * 修改API请求体结构定义
     *
     * @param apiRequestSchemaUpdateDto API请求体结构定义修改Dto
     * @return boolean
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 36000, rollbackFor = Exception.class)
    public boolean updateById(ApiRequestSchemaUpdateDTO apiRequestSchemaUpdateDto) {
        updateCheck(apiRequestSchemaUpdateDto);
        ApiRequestSchema apiRequestSchema = convertUpdateApiRequestSchemaModel(apiRequestSchemaUpdateDto);
        LambdaUpdateWrapper<ApiRequestSchema> lambdaUpdateWrapper = new LambdaUpdateWrapper<>();
        buildUpdateWrapper(apiRequestSchema, lambdaUpdateWrapper);
        return apiRequestSchemaRepository.update(apiRequestSchema, lambdaUpdateWrapper);
    }

    /**
     * 更新检查
     *
     * @param apiRequestSchemaUpdateDto: API请求体结构定义更新对象
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void updateCheck(ApiRequestSchemaUpdateDTO apiRequestSchemaUpdateDto) {

    }

    /**
     * 构建修改条件
     *
     * @param apiRequestSchema: API请求体结构定义
     * @param updateWrapper:    更新Wrapper
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void buildUpdateWrapper(ApiRequestSchema apiRequestSchema, LambdaUpdateWrapper<ApiRequestSchema> updateWrapper) {
        // 更新条件以及设值
        updateWrapper.eq(ApiRequestSchema::getId, apiRequestSchema.getId());
    }

    /**
     * 修改模型转换
     *
     * @param apiRequestSchemaUpdateDto: API请求体结构定义更新对象
     * @return ApiRequestSchema
     * @author zhouxinlei
     * @since 2025-06-09
     */
    public ApiRequestSchema convertUpdateApiRequestSchemaModel(ApiRequestSchemaUpdateDTO apiRequestSchemaUpdateDto) {
        ArgumentAssert.notNull(apiRequestSchemaUpdateDto.getId(), "id不能为空");
        return ApiRequestSchemaConvert.INSTANCE.convertApiRequestSchema(apiRequestSchemaUpdateDto);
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
        return apiRequestSchemaRepository.removeById(id);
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
     * @param apiRequestSchemaDto API请求体结构定义导出DTO
     * @param response            http response
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public void exportData(ApiRequestSchemaDTO apiRequestSchemaDto, HttpServletResponse response) {

    }
}

