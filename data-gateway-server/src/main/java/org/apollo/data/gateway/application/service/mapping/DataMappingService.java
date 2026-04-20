package org.apollo.data.gateway.application.service.mapping;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apollo.data.gateway.domain.model.dto.mapping.DataMappingDTO;
import org.apollo.data.gateway.domain.model.dto.mapping.DataMappingSaveDTO;
import org.apollo.data.gateway.domain.model.dto.mapping.DataMappingUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.mapping.DataMappingVO;
import org.apollo.data.gateway.infrastructure.entity.mapping.DataMapping;
import org.springframework.web.multipart.MultipartFile;

import jakarta.servlet.http.HttpServletResponse;
import java.util.List;

/**
 * <p>
 * 数据映射规则 服务类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
public interface DataMappingService {


    /**
     * 数据映射规则分页条件查询
     *
     * @param page            分页入参
     * @param dataMappingDto: 数据映射规则DTO分页查询对象
     * @return Page<DataMappingVO>
     */
    Page<DataMappingVO> page(Page<DataMapping> page, DataMappingDTO dataMappingDto);


    /**
     * 数据映射规则集合条件查询
     *
     * @param dataMappingDto: 数据映射规则DTO查询对象
     * @return List<DataMappingVO>
     */
    List<DataMappingVO> list(DataMappingDTO dataMappingDto);


    /**
     * 根据id查询数据映射规则
     *
     * @param id id
     * @return DataMappingVO
     */
    DataMappingVO getById(Long id);

    /**
     * 新增数据映射规则
     *
     * @param dataMappingSaveDto 数据映射规则新增DTO
     * @return boolean
     */
    boolean save(DataMappingSaveDTO dataMappingSaveDto);


    /**
     * 修改数据映射规则
     *
     * @param dataMappingUpdateDto 数据映射规则修改DTO
     * @return boolean
     */
    boolean updateById(DataMappingUpdateDTO dataMappingUpdateDto);


    /**
     * 根据id删除数据映射规则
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
     * @param dataMappingDto 数据映射规则导出DTO
     * @param response       http response
     */
    void exportData(DataMappingDTO dataMappingDto, HttpServletResponse response);
}
