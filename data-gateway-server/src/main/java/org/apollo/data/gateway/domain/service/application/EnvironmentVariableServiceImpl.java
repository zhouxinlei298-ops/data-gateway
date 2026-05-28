package org.apollo.data.gateway.domain.service.application;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.application.EnvironmentVariableService;
import org.apollo.data.gateway.domain.convert.application.EnvironmentVariableConvert;
import org.apollo.data.gateway.domain.model.dto.application.EnvironmentVariableDTO;
import org.apollo.data.gateway.domain.model.dto.application.EnvironmentVariableSaveDTO;
import org.apollo.data.gateway.domain.model.dto.application.EnvironmentVariableUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.application.EnvironmentVariableVO;
import org.apollo.data.gateway.domain.repository.application.ApplicationRepository;
import org.apollo.data.gateway.domain.repository.application.EnvironmentVariableRepository;
import org.apollo.data.gateway.infrastructure.entity.application.Application;
import org.apollo.data.gateway.infrastructure.entity.application.EnvironmentVariable;
import com.github.sparkzxl.core.util.ArgumentAssert;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import jakarta.servlet.http.HttpServletResponse;
import java.util.List;

/**
 * <p>
 * 应用环境变量 服务实现类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-07-02
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EnvironmentVariableServiceImpl implements EnvironmentVariableService {

    private final EnvironmentVariableRepository environmentVariableRepository;
    private final ApplicationRepository applicationRepository;

    /**
     * 分页条件查询
     *
     * @param environmentVariableDto: 应用环境变量DTO对象
     * @param page:                   分页入参
     * @return Page<EnvironmentVariableVO>
     * @author zhouxinlei
     * @since 2025-07-02
     */
    @Override
    public Page<EnvironmentVariableVO> page(Page<EnvironmentVariable> page, EnvironmentVariableDTO environmentVariableDto) {
        queryPageCheck(environmentVariableDto);
        EnvironmentVariable environmentVariable = convertPageQueryEnvironmentVariable(environmentVariableDto);
        QueryWrapper<EnvironmentVariable> queryWrapper = new QueryWrapper<>(environmentVariable);
        buildPageQueryWrapper(environmentVariable, queryWrapper);
        Page<EnvironmentVariable> environmentVariablePage = environmentVariableRepository.page(page, queryWrapper);
        return assignment(convertEnvironmentVariableVoPage(environmentVariablePage));
    }

    /**
     * 分页条件检查
     *
     * @param environmentVariableDto: 应用环境变量DTO对象
     * @author zhouxinlei
     * @since 2025-07-02
     */
    private void queryPageCheck(EnvironmentVariableDTO environmentVariableDto) {

    }

    /**
     * 分页查询模型转换
     *
     * @param environmentVariableDto: 应用环境变量DTO对象
     * @return EnvironmentVariable
     * @author zhouxinlei
     * @since 2025-07-02
     */
    private EnvironmentVariable convertPageQueryEnvironmentVariable(EnvironmentVariableDTO environmentVariableDto) {
        return EnvironmentVariableConvert.INSTANCE.convertEnvironmentVariable(environmentVariableDto);
    }

    /**
     * 构建分页查询条件
     *
     * @param environmentVariable: 应用环境变量
     * @param queryWrapper:        查询Wrapper
     * @author zhouxinlei
     * @since 2025-07-02
     */
    private void buildPageQueryWrapper(EnvironmentVariable environmentVariable, QueryWrapper<EnvironmentVariable> queryWrapper) {

    }

    /**
     * 分页,增强返回参数追加
     *
     * @param environmentVariableVOPage: 分页显示VO
     * @return Page<EnvironmentVariable>
     * @author zhouxinlei
     * @since 2025-07-02
     */
    private Page<EnvironmentVariableVO> assignment(Page<EnvironmentVariableVO> environmentVariableVOPage) {
        environmentVariableVOPage.getRecords().forEach(environmentVariableVO -> {
        });
        return environmentVariableVOPage;
    }

    /**
     * 分页显示模型转换
     *
     * @param page: 分页显示VO
     * @return Page<EnvironmentVariable>
     * @author zhouxinlei
     * @since 2025-07-02
     */
    private Page<EnvironmentVariableVO> convertEnvironmentVariableVoPage(Page<EnvironmentVariable> page) {
        return EnvironmentVariableConvert.INSTANCE.convertEnvironmentVariableVoPage(page);
    }

    /**
     * 集合条件查询
     *
     * @param environmentVariableDto: 应用环境变量DTO对象
     * @return List<EnvironmentVariableVO>
     * @author zhouxinlei
     * @since 2025-07-02
     */
    @Override
    public List<EnvironmentVariableVO> list(EnvironmentVariableDTO environmentVariableDto) {
        queryListCheck(environmentVariableDto);
        EnvironmentVariable environmentVariable = convertEnvironmentVariableListQuery(environmentVariableDto);
        QueryWrapper<EnvironmentVariable> queryWrapper = new QueryWrapper<>(environmentVariable);
        buildListQueryWrapper(environmentVariable, queryWrapper);
        List<EnvironmentVariable> environmentVariableList = environmentVariableRepository.list(queryWrapper);
        List<EnvironmentVariableVO> environmentVariableVoList = convertEnvironmentVariableVoList(environmentVariableList);
        return assignment(environmentVariableVoList);
    }

    /**
     * 集合条件检查
     *
     * @param environmentVariableDto: 应用环境变量DTO对象
     * @author zhouxinlei
     * @since 2025-07-02
     */
    private void queryListCheck(EnvironmentVariableDTO environmentVariableDto) {

    }

    /**
     * 列表查询模型转换
     *
     * @param environmentVariableDto: 应用环境变量DTO对象
     * @return Page<EnvironmentVariable>
     * @author zhouxinlei
     * @since 2025-07-02
     */
    private EnvironmentVariable convertEnvironmentVariableListQuery(EnvironmentVariableDTO environmentVariableDto) {
        return EnvironmentVariableConvert.INSTANCE.convertEnvironmentVariable(environmentVariableDto);
    }

    /**
     * 构建列表查询条件
     *
     * @param environmentVariable: 应用环境变量
     * @param queryWrapper:        查询Wrapper
     * @author zhouxinlei
     * @since 2025-07-02
     */
    private void buildListQueryWrapper(EnvironmentVariable environmentVariable, QueryWrapper<EnvironmentVariable> queryWrapper) {

    }

    /**
     * 列表显示模型转换
     *
     * @param environmentVariableList: 应用环境变量列表
     * @return List<EnvironmentVariableVO>
     * @author zhouxinlei
     * @since 2025-07-02
     */
    public List<EnvironmentVariableVO> convertEnvironmentVariableVoList(List<EnvironmentVariable> environmentVariableList) {
        return EnvironmentVariableConvert.INSTANCE.convertEnvironmentVariableVoList(environmentVariableList);
    }

    /**
     * 集合,增强返回参数追加
     *
     * @param environmentVariableVoList: 应用环境变量VO列表
     * @return List<EnvironmentVariable>
     * @author zhouxinlei
     * @since 2025-07-02
     */
    private List<EnvironmentVariableVO> assignment(List<EnvironmentVariableVO> environmentVariableVoList) {
        environmentVariableVoList.forEach(environmentVariableVO -> {
        });
        return environmentVariableVoList;
    }

    /**
     * 单条条件查询
     *
     * @param id: id
     * @return EnvironmentVariableVO
     * @author zhouxinlei
     * @since 2025-07-02
     */
    @Override
    public EnvironmentVariableVO getById(Long id) {
        EnvironmentVariable environmentVariable = environmentVariableRepository.getById(id);
        EnvironmentVariableVO environmentVariableVo = convertEnvironmentVariableVo(environmentVariable);
        return assignment(environmentVariableVo);
    }

    /**
     * 详情显示模型转换
     *
     * @param environmentVariable: 应用环境变量
     * @return EnvironmentVariableVO
     * @author zhouxinlei
     * @since 2025-07-02
     */
    private EnvironmentVariableVO convertEnvironmentVariableVo(EnvironmentVariable environmentVariable) {
        return EnvironmentVariableConvert.INSTANCE.convertEnvironmentVariableVo(environmentVariable);
    }

    /**
     * 单条，增强返回参数追加
     *
     * @param environmentVariableVO: 应用环境变量VO
     * @return EnvironmentVariable
     * @author zhouxinlei
     * @since 2025-07-02
     */
    private EnvironmentVariableVO assignment(EnvironmentVariableVO environmentVariableVO) {
        return environmentVariableVO;
    }

    /**
     * 新增应用环境变量
     *
     * @param environmentVariableSaveDto 应用环境变量新增对象
     * @return boolean
     * @author zhouxinlei
     * @since 2025-07-02
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean save(EnvironmentVariableSaveDTO environmentVariableSaveDto) {
        saveCheck(environmentVariableSaveDto);
        EnvironmentVariable environmentVariable = convertEnvironmentVariableSaveModel(environmentVariableSaveDto);
        boolean saved = environmentVariableRepository.save(environmentVariable);
        if (saved) {
            environmentVariableRepository.clearEnvironmentVariableCache(environmentVariableSaveDto.getAppId());
        }
        return saved;
    }

    /**
     * 保存检查
     *
     * @param environmentVariableSaveDto: 应用环境变量保存Dto
     * @author zhouxinlei
     * @since 2025-07-02
     */
    private void saveCheck(EnvironmentVariableSaveDTO environmentVariableSaveDto) {
        long count = environmentVariableRepository.count(new LambdaQueryWrapper<EnvironmentVariable>()
                .eq(EnvironmentVariable::getAppId, environmentVariableSaveDto.getAppId())
                .eq(EnvironmentVariable::getVariableKey, environmentVariableSaveDto.getVariableKey()));
        ArgumentAssert.isTrue(count == 0, "环境变量字段【{}】重复", environmentVariableSaveDto.getVariableKey());
        Application application = applicationRepository.getByAppId(environmentVariableSaveDto.getAppId());
        ArgumentAssert.notNull(application, "应用不存在");
        environmentVariableSaveDto.setAppType(application.getAppType());
        environmentVariableSaveDto.setAppName(application.getAppName());
    }

    /**
     * 新增模型转换
     *
     * @param environmentVariableSaveDto: 应用环境变量保存Dto
     * @return EnvironmentVariable
     * @author zhouxinlei
     * @since 2025-07-02
     */
    private EnvironmentVariable convertEnvironmentVariableSaveModel(EnvironmentVariableSaveDTO environmentVariableSaveDto) {
        return EnvironmentVariableConvert.INSTANCE.convertEnvironmentVariable(environmentVariableSaveDto);
    }

    /**
     * 修改应用环境变量
     *
     * @param environmentVariableUpdateDto 应用环境变量修改Dto
     * @return boolean
     * @author zhouxinlei
     * @since 2025-07-02
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean updateById(EnvironmentVariableUpdateDTO environmentVariableUpdateDto) {
        EnvironmentVariable oldEnvironmentVariable = environmentVariableRepository.getById(environmentVariableUpdateDto.getId());
        updateCheck(environmentVariableUpdateDto);
        EnvironmentVariable environmentVariable = convertUpdateEnvironmentVariableModel(environmentVariableUpdateDto);
        LambdaUpdateWrapper<EnvironmentVariable> lambdaUpdateWrapper = new LambdaUpdateWrapper<>();
        buildUpdateWrapper(environmentVariable, lambdaUpdateWrapper);
        boolean updated = environmentVariableRepository.update(environmentVariable, lambdaUpdateWrapper);
        if (updated && oldEnvironmentVariable != null) {
            environmentVariableRepository.clearEnvironmentVariableCache(oldEnvironmentVariable.getAppId());
        }
        return updated;
    }

    /**
     * 更新检查
     *
     * @param environmentVariableUpdateDto: 应用环境变量更新对象
     * @author zhouxinlei
     * @since 2025-07-02
     */
    private void updateCheck(EnvironmentVariableUpdateDTO environmentVariableUpdateDto) {
        long count = environmentVariableRepository.count(new LambdaQueryWrapper<EnvironmentVariable>()
                .ne(EnvironmentVariable::getId, environmentVariableUpdateDto.getId())
                .eq(EnvironmentVariable::getAppId, environmentVariableUpdateDto.getAppId())
                .eq(EnvironmentVariable::getVariableKey, environmentVariableUpdateDto.getVariableKey()));
        ArgumentAssert.isTrue(count == 0, "环境变量字段【{}】重复", environmentVariableUpdateDto.getVariableKey());
        environmentVariableUpdateDto.setAppId(null);
        environmentVariableUpdateDto.setAppType(null);
        environmentVariableUpdateDto.setAppName(null);
    }

    /**
     * 构建修改条件
     *
     * @param environmentVariable: 应用环境变量
     * @param updateWrapper:       更新Wrapper
     * @author zhouxinlei
     * @since 2025-07-02
     */
    private void buildUpdateWrapper(EnvironmentVariable environmentVariable, LambdaUpdateWrapper<EnvironmentVariable> updateWrapper) {
        // 更新条件以及设值
        updateWrapper.eq(EnvironmentVariable::getId, environmentVariable.getId());
    }

    /**
     * 修改模型转换
     *
     * @param environmentVariableUpdateDto: 应用环境变量更新对象
     * @return EnvironmentVariable
     * @author zhouxinlei
     * @since 2025-07-02
     */
    public EnvironmentVariable convertUpdateEnvironmentVariableModel(EnvironmentVariableUpdateDTO environmentVariableUpdateDto) {
        ArgumentAssert.notNull(environmentVariableUpdateDto.getId(), "id不能为空");
        return EnvironmentVariableConvert.INSTANCE.convertEnvironmentVariable(environmentVariableUpdateDto);
    }

    /**
     * 删除
     *
     * @param id: id
     * @return boolean
     * @author zhouxinlei
     * @since 2025-07-02
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean deleteById(Long id) {
        EnvironmentVariable environmentVariable = environmentVariableRepository.getById(id);
        boolean removed = environmentVariableRepository.removeById(id);
        if (removed && environmentVariable != null) {
            environmentVariableRepository.clearEnvironmentVariableCache(environmentVariable.getAppId());
        }
        return removed;
    }

    /**
     * Excel导入
     *
     * @param multipartFile: 文件
     * @return Integer
     * @author zhouxinlei
     * @since 2025-07-02
     */
    @Override
    public Integer importExcel(MultipartFile multipartFile) {
        return 0;
    }

    /**
     * Excel导出
     *
     * @param environmentVariableDto 应用环境变量导出DTO
     * @param response               http response
     * @author zhouxinlei
     * @since 2025-07-02
     */
    @Override
    public void exportData(EnvironmentVariableDTO environmentVariableDto, HttpServletResponse response) {

    }
}
