package org.apollo.data.gateway.application.service.system;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.servlet.http.HttpServletResponse;
import org.apollo.data.gateway.domain.model.dto.system.DictBatchSaveDTO;
import org.apollo.data.gateway.domain.model.dto.system.DictDTO;
import org.apollo.data.gateway.domain.model.dto.system.DictSaveDTO;
import org.apollo.data.gateway.domain.model.dto.system.DictUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.system.DictVO;
import org.apollo.data.gateway.infrastructure.entity.system.Dict;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

/**
 * <p>
 * 数据词典 服务类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
public interface DictService {


    /**
     * 数据词典分页条件查询
     *
     * @param page     分页入参
     * @param dictDto: 数据词典DTO分页查询对象
     * @return Page<DictVO>
     */
    Page<DictVO> page(Page<Dict> page, DictDTO dictDto);


    /**
     * 数据词典集合条件查询
     *
     * @param dictDto: 数据词典DTO查询对象
     * @return List<DictVO>
     */
    List<DictVO> list(DictDTO dictDto);

    /**
     * 根据数据类型查询字典项
     *
     * @param dataType 字典类别
     * @return List<DictVO>
     */
    List<DictVO> listByDataType(String dataType);

    /**
     * 根据多个数据类型分组查询字典项
     *
     * @param dataTypes 字典类别集合
     * @return dataType -> List<DictVO>
     */
    Map<String, List<DictVO>> listByDataTypes(List<String> dataTypes);

    /**
     * 刷新字典缓存
     *
     * @return 是否成功
     */
    boolean refreshCache();


    /**
     * 根据id查询数据词典
     *
     * @param id id
     * @return DictVO
     */
    DictVO getById(Long id);

    /**
     * 新增数据词典
     *
     * @param dictSaveDto 数据词典新增DTO
     * @return boolean
     */
    boolean save(DictSaveDTO dictSaveDto);


    /**
     * 批量新增字典项
     *
     * @param batchSaveDto 字典项批量新增DTO
     * @return boolean
     */
    boolean batchSave(DictBatchSaveDTO batchSaveDto);


    /**
     * 修改数据词典
     *
     * @param dictUpdateDto 数据词典修改DTO
     * @return boolean
     */
    boolean updateById(DictUpdateDTO dictUpdateDto);


    /**
     * 根据id删除数据词典
     *
     * @param id id
     * @return boolean
     */
    boolean deleteById(Long id);


    /**
     * Excel导入
     *
     * @param multipartFile 文件
     * @return Integer
     */
    Integer importExcel(MultipartFile multipartFile);


    /**
     * Excel导出
     *
     * @param dictDto  数据词典导出DTO
     * @param response http response
     */
    void exportData(DictDTO dictDto, HttpServletResponse response);
}
