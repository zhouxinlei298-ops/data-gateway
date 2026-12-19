package org.apollo.data.gateway.domain.service.system;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.sparkzxl.core.util.ArgumentAssert;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.system.DictService;
import org.apollo.data.gateway.domain.convert.system.DictConvert;
import org.apollo.data.gateway.domain.model.dto.system.DictBatchSaveDTO;
import org.apollo.data.gateway.domain.model.dto.system.DictDTO;
import org.apollo.data.gateway.domain.model.dto.system.DictSaveDTO;
import org.apollo.data.gateway.domain.model.dto.system.DictUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.system.DictVO;
import org.apollo.data.gateway.domain.repository.system.DictRepository;
import org.apollo.data.gateway.infrastructure.entity.system.Dict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * <p>
 * 数据词典 服务实现类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DictServiceImpl implements DictService {

    private final DictRepository dictRepository;

    /**
     * 分页条件查询
     *
     * @param dictDto: 数据词典DTO对象
     * @param page:    分页入参
     * @return Page<DictVO>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public Page<DictVO> page(Page<Dict> page, DictDTO dictDto) {
        queryPageCheck(dictDto);
        Dict dict = convertPageQueryDict(dictDto);
        QueryWrapper<Dict> queryWrapper = new QueryWrapper<>(dict);
        buildPageQueryWrapper(dict, queryWrapper);
        Page<Dict> dictPage = dictRepository.page(page, queryWrapper);
        return assignment(convertDictVoPage(dictPage));
    }

    /**
     * 分页条件检查
     *
     * @param dictDto: 数据词典DTO对象
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void queryPageCheck(DictDTO dictDto) {

    }

    /**
     * 分页查询模型转换
     *
     * @param dictDto: 数据词典DTO对象
     * @return Dict
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private Dict convertPageQueryDict(DictDTO dictDto) {
        return DictConvert.INSTANCE.convertDict(dictDto);
    }

    /**
     * 构建分页查询条件
     *
     * @param dict:         数据词典
     * @param queryWrapper: 查询Wrapper
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void buildPageQueryWrapper(Dict dict, QueryWrapper<Dict> queryWrapper) {

    }

    /**
     * 分页,增强返回参数追加
     *
     * @param dictVOPage: 分页显示VO
     * @return Page<Dict>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private Page<DictVO> assignment(Page<DictVO> dictVOPage) {
        dictVOPage.getRecords().forEach(dictVO -> {
        });
        return dictVOPage;
    }

    /**
     * 分页显示模型转换
     *
     * @param page: 分页显示VO
     * @return Page<Dict>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private Page<DictVO> convertDictVoPage(Page<Dict> page) {
        return DictConvert.INSTANCE.convertDictVoPage(page);
    }

    /**
     * 集合条件查询
     *
     * @param dictDto: 数据词典DTO对象
     * @return List<DictVO>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public List<DictVO> list(DictDTO dictDto) {
        queryListCheck(dictDto);
        Dict dict = convertDictListQuery(dictDto);
        QueryWrapper<Dict> queryWrapper = new QueryWrapper<>(dict);
        buildListQueryWrapper(dict, queryWrapper);
        List<Dict> dictList = dictRepository.list(queryWrapper);
        List<DictVO> dictVoList = convertDictVoList(dictList);
        return assignment(dictVoList);
    }

    /**
     * 集合条件检查
     *
     * @param dictDto: 数据词典DTO对象
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void queryListCheck(DictDTO dictDto) {

    }

    /**
     * 列表查询模型转换
     *
     * @param dictDto: 数据词典DTO对象
     * @return Page<Dict>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private Dict convertDictListQuery(DictDTO dictDto) {
        return DictConvert.INSTANCE.convertDict(dictDto);
    }

    /**
     * 构建列表查询条件
     *
     * @param dict:         数据词典
     * @param queryWrapper: 查询Wrapper
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void buildListQueryWrapper(Dict dict, QueryWrapper<Dict> queryWrapper) {

    }

    /**
     * 列表显示模型转换
     *
     * @param dictList: 数据词典列表
     * @return List<DictVO>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    public List<DictVO> convertDictVoList(List<Dict> dictList) {
        return DictConvert.INSTANCE.convertDictVoList(dictList);
    }

    /**
     * 集合,增强返回参数追加
     *
     * @param dictVoList: 数据词典VO列表
     * @return List<Dict>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private List<DictVO> assignment(List<DictVO> dictVoList) {
        dictVoList.forEach(dictVO -> {
        });
        return dictVoList;
    }

    @Override
    public List<DictVO> listByDataType(String dataType) {
        List<Dict> dictList = dictRepository.listByDataType(dataType);
        List<DictVO> dictVoList = convertDictVoList(dictList);
        return assignment(dictVoList);
    }

    @Override
    public Map<String, List<DictVO>> listByDataTypes(List<String> dataTypes) {
        return dictRepository.mapByDataTypes(dataTypes).entrySet().stream()
                .collect(Collectors.toMap(
                        Map.Entry::getKey,
                        entry -> assignment(convertDictVoList(entry.getValue())),
                        (left, right) -> left,
                        java.util.LinkedHashMap::new));
    }

    @Override
    public boolean refreshCache() {
        dictRepository.refreshCache();
        return true;
    }

    /**
     * 单条条件查询
     *
     * @param id: id
     * @return DictVO
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public DictVO getById(Long id) {
        Dict dict = dictRepository.getById(id);
        DictVO dictVo = convertDictVo(dict);
        return assignment(dictVo);
    }

    /**
     * 详情显示模型转换
     *
     * @param dict: 数据词典
     * @return DictVO
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private DictVO convertDictVo(Dict dict) {
        return DictConvert.INSTANCE.convertDictVo(dict);
    }

    /**
     * 单条，增强返回参数追加
     *
     * @param dictVO: 数据词典VO
     * @return Dict
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private DictVO assignment(DictVO dictVO) {
        return dictVO;
    }

    /**
     * 新增数据词典
     *
     * @param dictSaveDto 数据词典新增对象
     * @return boolean
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean save(DictSaveDTO dictSaveDto) {
        saveCheck(dictSaveDto);
        Dict dict = convertDictSaveModel(dictSaveDto);
        return dictRepository.save(dict);
    }

    /**
     * 批量新增字典项
     *
     * @param batchSaveDto 字典项批量新增对象
     * @return boolean
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean batchSave(DictBatchSaveDTO batchSaveDto) {
        List<DictSaveDTO> dictSaveDtoList = batchSaveDto.getDictList();
        if (dictSaveDtoList == null || dictSaveDtoList.isEmpty()) {
            return false;
        }
        List<Dict> dictList = dictSaveDtoList.stream()
                .peek(this::saveCheck)
                .map(this::convertDictSaveModel)
                .collect(Collectors.toList());
        return dictRepository.batchSave(dictList);
    }

    /**
     * 保存检查
     *
     * @param dictSaveDto: 数据词典保存Dto
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void saveCheck(DictSaveDTO dictSaveDto) {

    }

    /**
     * 新增模型转换
     *
     * @param dictSaveDto: 数据词典保存Dto
     * @return Dict
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private Dict convertDictSaveModel(DictSaveDTO dictSaveDto) {
        return DictConvert.INSTANCE.convertDict(dictSaveDto);
    }

    /**
     * 修改数据词典
     *
     * @param dictUpdateDto 数据词典修改Dto
     * @return boolean
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean updateById(DictUpdateDTO dictUpdateDto) {
        updateCheck(dictUpdateDto);
        Dict dict = convertUpdateDictModel(dictUpdateDto);
        LambdaUpdateWrapper<Dict> lambdaUpdateWrapper = new LambdaUpdateWrapper<>();
        buildUpdateWrapper(dict, lambdaUpdateWrapper);
        return dictRepository.update(dict, lambdaUpdateWrapper);
    }

    /**
     * 更新检查
     *
     * @param dictUpdateDto: 数据词典更新对象
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void updateCheck(DictUpdateDTO dictUpdateDto) {

    }

    /**
     * 构建修改条件
     *
     * @param dict:          数据词典
     * @param updateWrapper: 更新Wrapper
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void buildUpdateWrapper(Dict dict, LambdaUpdateWrapper<Dict> updateWrapper) {
        // 更新条件以及设值
        updateWrapper.eq(Dict::getId, dict.getId());
    }

    /**
     * 修改模型转换
     *
     * @param dictUpdateDto: 数据词典更新对象
     * @return Dict
     * @author zhouxinlei
     * @since 2025-06-09
     */
    public Dict convertUpdateDictModel(DictUpdateDTO dictUpdateDto) {
        ArgumentAssert.notNull(dictUpdateDto.getId(), "id不能为空");
        return DictConvert.INSTANCE.convertDict(dictUpdateDto);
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
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean deleteById(Long id) {
        return dictRepository.removeById(id);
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
     * @param dictDto  数据词典导出DTO
     * @param response http response
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public void exportData(DictDTO dictDto, HttpServletResponse response) {

    }
}
