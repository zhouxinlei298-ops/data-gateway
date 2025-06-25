package org.apollo.data.gateway.application.service.system;

import org.apollo.data.gateway.infrastructure.entity.system.MetaDataField;
import org.apollo.data.gateway.domain.model.vo.system.MetaDataFieldVO;
import org.apollo.data.gateway.domain.model.dto.system.MetaDataFieldSaveDTO;
import org.apollo.data.gateway.domain.model.dto.system.MetaDataFieldUpdateDTO;
import org.apollo.data.gateway.domain.model.dto.system.MetaDataFieldDTO;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import java.util.List;
import org.springframework.web.multipart.MultipartFile;
import javax.servlet.http.HttpServletResponse;

/**
 * <p>
 * 元数据字段 服务类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-25
 */
public interface MetaDataFieldService {


    /**
    * 元数据字段分页条件查询
    * @param page 分页入参
    * @param metaDataFieldDto: 元数据字段DTO分页查询对象
    * @return Page<MetaDataFieldVO>
    */
    Page<MetaDataFieldVO> page(Page<MetaDataField> page, MetaDataFieldDTO metaDataFieldDto);


    /**
     * 元数据字段集合条件查询
     * @param metaDataFieldDto: 元数据字段DTO查询对象
     * @return List<MetaDataFieldVO>
     */
    List<MetaDataFieldVO> list(MetaDataFieldDTO metaDataFieldDto);


    /**
     * 根据id查询元数据字段
     * @param id id
     * @return MetaDataFieldVO
     */
    MetaDataFieldVO getById(Long id);

    /**
     * 新增元数据字段
     * @param metaDataFieldSaveDto 元数据字段新增DTO
     * @return boolean
     */
     boolean save(MetaDataFieldSaveDTO metaDataFieldSaveDto);


    /**
     * 修改元数据字段
     * @param metaDataFieldUpdateDto 元数据字段修改DTO
     * @return boolean
     */
     boolean updateById(MetaDataFieldUpdateDTO metaDataFieldUpdateDto);


    /**
     * 根据id删除元数据字段
     * @param id id
     * @return boolean
     */
     boolean deleteById(Long id);


    /**
     * Excel导入
     * @param multipartFile 文件
     * @return Integer
     */
     Integer importExcel(MultipartFile multipartFile);


     /**
      * Excel导出
      * @param metaDataFieldDto 元数据字段导出DTO
      * @param response http response
      */
     void exportData(MetaDataFieldDTO metaDataFieldDto, HttpServletResponse response);
}
