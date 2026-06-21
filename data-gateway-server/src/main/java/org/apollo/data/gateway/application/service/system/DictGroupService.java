package org.apollo.data.gateway.application.service.system;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.servlet.http.HttpServletResponse;
import org.apollo.data.gateway.domain.model.dto.system.DictGroupDTO;
import org.apollo.data.gateway.domain.model.dto.system.DictGroupSaveDTO;
import org.apollo.data.gateway.domain.model.dto.system.DictGroupUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.system.DictGroupVO;
import org.apollo.data.gateway.infrastructure.entity.system.DictGroup;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * <p>
 * 字典类型分组 服务类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
public interface DictGroupService {


    /**
     * 字典类型分组分页条件查询
     *
     * @param page          分页入参
     * @param dictGroupDto: 字典类型分组DTO分页查询对象
     * @return Page<DictGroupVO>
     */
    Page<DictGroupVO> page(Page<DictGroup> page, DictGroupDTO dictGroupDto);


    /**
     * 字典类型分组集合条件查询
     *
     * @param dictGroupDto: 字典类型分组DTO查询对象
     * @return List<DictGroupVO>
     */
    List<DictGroupVO> list(DictGroupDTO dictGroupDto);


    /**
     * 根据id查询字典类型分组
     *
     * @param id id
     * @return DictGroupVO
     */
    DictGroupVO getById(Long id);

    /**
     * 新增字典类型分组
     *
     * @param dictGroupSaveDto 字典类型分组新增DTO
     * @return boolean
     */
    boolean save(DictGroupSaveDTO dictGroupSaveDto);


    /**
     * 修改字典类型分组
     *
     * @param dictGroupUpdateDto 字典类型分组修改DTO
     * @return boolean
     */
    boolean updateById(DictGroupUpdateDTO dictGroupUpdateDto);


    /**
     * 根据id删除字典类型分组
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
     * @param dictGroupDto 字典类型分组导出DTO
     * @param response     http response
     */
    void exportData(DictGroupDTO dictGroupDto, HttpServletResponse response);
}
