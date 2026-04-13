package org.apollo.data.gateway.application.service.mapping;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apollo.data.gateway.domain.model.dto.mapping.FieldMappingDTO;
import org.apollo.data.gateway.domain.model.dto.mapping.FieldMappingSaveDTO;
import org.apollo.data.gateway.domain.model.dto.mapping.FieldMappingUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.mapping.FieldMappingVO;
import org.apollo.data.gateway.infrastructure.entity.mapping.FieldMapping;
import org.springframework.web.multipart.MultipartFile;

import jakarta.servlet.http.HttpServletResponse;
import java.util.List;

/**
 * <p>
 * 字段映射关系表 服务类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
public interface FieldMappingService {


    /**
     * 字段映射关系表分页条件查询
     *
     * @param page             分页入参
     * @param fieldMappingDto: 字段映射关系表DTO分页查询对象
     * @return Page<FieldMappingVO>
     */
    Page<FieldMappingVO> page(Page<FieldMapping> page, FieldMappingDTO fieldMappingDto);


    /**
     * 字段映射关系表集合条件查询
     *
     * @param fieldMappingDto: 字段映射关系表DTO查询对象
     * @return List<FieldMappingVO>
     */
    List<FieldMappingVO> list(FieldMappingDTO fieldMappingDto);


    /**
     * 根据id查询字段映射关系表
     *
     * @param id id
     * @return FieldMappingVO
     */
    FieldMappingVO getById(Long id);

    /**
     * 新增字段映射关系表
     *
     * @param fieldMappingSaveDto 字段映射关系表新增DTO
     * @return boolean
     */
    boolean save(FieldMappingSaveDTO fieldMappingSaveDto);


    /**
     * 修改字段映射关系表
     *
     * @param fieldMappingUpdateDto 字段映射关系表修改DTO
     * @return boolean
     */
    boolean updateById(FieldMappingUpdateDTO fieldMappingUpdateDto);


    /**
     * 根据id删除字段映射关系表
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
     * @param fieldMappingDto 字段映射关系表导出DTO
     * @param response        http response
     */
    void exportData(FieldMappingDTO fieldMappingDto, HttpServletResponse response);
}
