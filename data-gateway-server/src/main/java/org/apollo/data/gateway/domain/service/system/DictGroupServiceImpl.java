package org.apollo.data.gateway.domain.service.system;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.sparkzxl.core.entity.cache.CacheKey;
import com.github.sparkzxl.core.util.ArgumentAssert;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.Strings;
import org.apollo.data.gateway.application.service.system.DictGroupService;
import org.apollo.data.gateway.domain.convert.system.DictGroupConvert;
import org.apollo.data.gateway.domain.model.dto.system.DictGroupDTO;
import org.apollo.data.gateway.domain.model.dto.system.DictGroupSaveDTO;
import org.apollo.data.gateway.domain.model.dto.system.DictGroupUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.system.DictGroupVO;
import org.apollo.data.gateway.domain.repository.system.DictGroupRepository;
import org.apollo.data.gateway.domain.repository.system.DictRepository;
import org.apollo.data.gateway.infrastructure.entity.system.Dict;
import org.apollo.data.gateway.infrastructure.entity.system.DictGroup;
import org.apollo.data.gateway.infrastructure.repository.cache.DictDataTypeCacheKeyBuilder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * <p>
 * 字典类型分组 服务实现类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DictGroupServiceImpl implements DictGroupService {

    private final DictGroupRepository dictGroupRepository;
    private final DictRepository dictRepository;

    /**
     * 分页条件查询
     *
     * @param dictGroupDto: 字典类型分组DTO对象
     * @param page:         分页入参
     * @return Page<DictGroupVO>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public Page<DictGroupVO> page(Page<DictGroup> page, DictGroupDTO dictGroupDto) {
        queryPageCheck(dictGroupDto);
        DictGroup dictGroup = convertPageQueryDictGroup(dictGroupDto);
        QueryWrapper<DictGroup> queryWrapper = new QueryWrapper<>(dictGroup);
        buildPageQueryWrapper(dictGroup, queryWrapper);
        Page<DictGroup> dictGroupPage = dictGroupRepository.page(page, queryWrapper);
        return assignment(convertDictGroupVoPage(dictGroupPage));
    }

    /**
     * 分页条件检查
     *
     * @param dictGroupDto: 字典类型分组DTO对象
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void queryPageCheck(DictGroupDTO dictGroupDto) {

    }

    /**
     * 分页查询模型转换
     *
     * @param dictGroupDto: 字典类型分组DTO对象
     * @return DictGroup
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private DictGroup convertPageQueryDictGroup(DictGroupDTO dictGroupDto) {
        return DictGroupConvert.INSTANCE.convertDictGroup(dictGroupDto);
    }

    /**
     * 构建分页查询条件
     *
     * @param dictGroup:    字典类型分组
     * @param queryWrapper: 查询Wrapper
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void buildPageQueryWrapper(DictGroup dictGroup, QueryWrapper<DictGroup> queryWrapper) {

    }

    /**
     * 分页,增强返回参数追加
     *
     * @param dictGroupVOPage: 分页显示VO
     * @return Page<DictGroup>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private Page<DictGroupVO> assignment(Page<DictGroupVO> dictGroupVOPage) {
        dictGroupVOPage.getRecords().forEach(dictGroupVO -> {
        });
        return dictGroupVOPage;
    }

    /**
     * 分页显示模型转换
     *
     * @param page: 分页显示VO
     * @return Page<DictGroup>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private Page<DictGroupVO> convertDictGroupVoPage(Page<DictGroup> page) {
        return DictGroupConvert.INSTANCE.convertDictGroupVoPage(page);
    }

    /**
     * 集合条件查询
     *
     * @param dictGroupDto: 字典类型分组DTO对象
     * @return List<DictGroupVO>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public List<DictGroupVO> list(DictGroupDTO dictGroupDto) {
        queryListCheck(dictGroupDto);
        DictGroup dictGroup = convertDictGroupListQuery(dictGroupDto);
        QueryWrapper<DictGroup> queryWrapper = new QueryWrapper<>(dictGroup);
        buildListQueryWrapper(dictGroup, queryWrapper);
        List<DictGroup> dictGroupList = dictGroupRepository.list(queryWrapper);
        List<DictGroupVO> dictGroupVoList = convertDictGroupVoList(dictGroupList);
        return assignment(dictGroupVoList);
    }

    /**
     * 集合条件检查
     *
     * @param dictGroupDto: 字典类型分组DTO对象
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void queryListCheck(DictGroupDTO dictGroupDto) {

    }

    /**
     * 列表查询模型转换
     *
     * @param dictGroupDto: 字典类型分组DTO对象
     * @return Page<DictGroup>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private DictGroup convertDictGroupListQuery(DictGroupDTO dictGroupDto) {
        return DictGroupConvert.INSTANCE.convertDictGroup(dictGroupDto);
    }

    /**
     * 构建列表查询条件
     *
     * @param dictGroup:    字典类型分组
     * @param queryWrapper: 查询Wrapper
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void buildListQueryWrapper(DictGroup dictGroup, QueryWrapper<DictGroup> queryWrapper) {
        // 管理端类型列表按创建时间倒序：新建类型置顶便于核对；id 兜底同批写入的稳定序（与 spark-user-web 字典类型列表同语义）
        queryWrapper.lambda().orderByDesc(DictGroup::getCreatedAt).orderByDesc(DictGroup::getId);
    }

    /**
     * 列表显示模型转换
     *
     * @param dictGroupList: 字典类型分组列表
     * @return List<DictGroupVO>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    public List<DictGroupVO> convertDictGroupVoList(List<DictGroup> dictGroupList) {
        return DictGroupConvert.INSTANCE.convertDictGroupVoList(dictGroupList);
    }

    /**
     * 集合,增强返回参数追加
     *
     * @param dictGroupVoList: 字典类型分组VO列表
     * @return List<DictGroup>
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private List<DictGroupVO> assignment(List<DictGroupVO> dictGroupVoList) {
        dictGroupVoList.forEach(dictGroupVO -> {
        });
        return dictGroupVoList;
    }

    /**
     * 单条条件查询
     *
     * @param id: id
     * @return DictGroupVO
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public DictGroupVO getById(Long id) {
        DictGroup dictGroup = dictGroupRepository.getById(id);
        DictGroupVO dictGroupVo = convertDictGroupVo(dictGroup);
        return assignment(dictGroupVo);
    }

    /**
     * 详情显示模型转换
     *
     * @param dictGroup: 字典类型分组
     * @return DictGroupVO
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private DictGroupVO convertDictGroupVo(DictGroup dictGroup) {
        return DictGroupConvert.INSTANCE.convertDictGroupVo(dictGroup);
    }

    /**
     * 单条，增强返回参数追加
     *
     * @param dictGroupVO: 字典类型分组VO
     * @return DictGroup
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private DictGroupVO assignment(DictGroupVO dictGroupVO) {
        return dictGroupVO;
    }

    /**
     * 新增字典类型分组
     *
     * @param dictGroupSaveDto 字典类型分组新增对象
     * @return boolean
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean save(DictGroupSaveDTO dictGroupSaveDto) {
        saveCheck(dictGroupSaveDto);
        DictGroup dictGroup = convertDictGroupSaveModel(dictGroupSaveDto);
        return dictGroupRepository.save(dictGroup);
    }

    /**
     * 保存检查
     *
     * @param dictGroupSaveDto: 字典类型分组保存Dto
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void saveCheck(DictGroupSaveDTO dictGroupSaveDto) {

    }

    /**
     * 新增模型转换
     *
     * @param dictGroupSaveDto: 字典类型分组保存Dto
     * @return DictGroup
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private DictGroup convertDictGroupSaveModel(DictGroupSaveDTO dictGroupSaveDto) {
        return DictGroupConvert.INSTANCE.convertDictGroup(dictGroupSaveDto);
    }

    /**
     * 修改字典类型分组
     *
     * @param dictGroupUpdateDto 字典类型分组修改Dto
     * @return boolean
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.DEFAULT, timeout = 300, rollbackFor = Exception.class)
    public boolean updateById(DictGroupUpdateDTO dictGroupUpdateDto) {
        updateCheck(dictGroupUpdateDto);
        DictGroup dictCategory = convertUpdateDictGroupModel(dictGroupUpdateDto);
        DictGroup originalDictCategory = dictGroupRepository.getById(dictCategory.getId());
        boolean updated = dictGroupRepository.updateById(dictCategory);
        if (updated) {
            // 判断数据类别编码是否一致，如果不一致，更新字典项
            if (!Strings.CS.equals(originalDictCategory.getCode(), dictCategory.getCode())) {
                // 查询是否有数据字典，如果存在，更新数据类别编码，使缓存失效
                List<Dict> dictList = dictRepository.listByDataType(originalDictCategory.getCode());
                if (CollectionUtils.isNotEmpty(dictList)) {
                    for (Dict dict : dictList) {
                        dict.setDataType(dictCategory.getCode());
                    }
                    dictRepository.updateBatchById(dictList, dictList.size());
                    CacheKey cacheKey = new DictDataTypeCacheKeyBuilder().key(dictCategory.getCode());
                    dictRepository.delCache(cacheKey);
                }
            }
        }
        return updated;
    }

    /**
     * 更新检查
     *
     * @param dictGroupUpdateDto: 字典类型分组更新对象
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void updateCheck(DictGroupUpdateDTO dictGroupUpdateDto) {

    }

    /**
     * 构建修改条件
     *
     * @param dictGroup:     字典类型分组
     * @param updateWrapper: 更新Wrapper
     * @author zhouxinlei
     * @since 2025-06-09
     */
    private void buildUpdateWrapper(DictGroup dictGroup, LambdaUpdateWrapper<DictGroup> updateWrapper) {
        // 更新条件以及设值
        updateWrapper.eq(DictGroup::getId, dictGroup.getId());
    }

    /**
     * 修改模型转换
     *
     * @param dictGroupUpdateDto: 字典类型分组更新对象
     * @return DictGroup
     * @author zhouxinlei
     * @since 2025-06-09
     */
    public DictGroup convertUpdateDictGroupModel(DictGroupUpdateDTO dictGroupUpdateDto) {
        ArgumentAssert.notNull(dictGroupUpdateDto.getId(), "id不能为空");
        return DictGroupConvert.INSTANCE.convertDictGroup(dictGroupUpdateDto);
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
        return dictGroupRepository.removeById(id);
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
     * @param dictGroupDto 字典类型分组导出DTO
     * @param response     http response
     * @author zhouxinlei
     * @since 2025-06-09
     */
    @Override
    public void exportData(DictGroupDTO dictGroupDto, HttpServletResponse response) {

    }
}

