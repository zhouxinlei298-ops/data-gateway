package org.apollo.data.gateway.application.service.system;

import org.apollo.data.gateway.infrastructure.entity.system.MetaData;
import org.apollo.data.gateway.domain.model.vo.system.MetaDataVO;
import org.apollo.data.gateway.domain.model.dto.system.MetaDataSaveDTO;
import org.apollo.data.gateway.domain.model.dto.system.MetaDataUpdateDTO;
import org.apollo.data.gateway.domain.model.dto.system.MetaDataDTO;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import java.util.List;
import org.springframework.web.multipart.MultipartFile;
import javax.servlet.http.HttpServletResponse;

/**
 * <p>
 * 元数据 服务类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-25
 */
public interface MetaDataService {


    /**
    * 元数据分页条件查询
    * @param page 分页入参
    * @param metaDataDto: 元数据DTO分页查询对象
    * @return Page<MetaDataVO>
    */
    Page<MetaDataVO> page(Page<MetaData> page, MetaDataDTO metaDataDto);


    /**
     * 元数据集合条件查询
     * @param metaDataDto: 元数据DTO查询对象
     * @return List<MetaDataVO>
     */
    List<MetaDataVO> list(MetaDataDTO metaDataDto);


    /**
     * 根据id查询元数据
     * @param id id
     * @return MetaDataVO
     */
    MetaDataVO getById(Long id);

    /**
     * 新增元数据
     * @param metaDataSaveDto 元数据新增DTO
     * @return boolean
     */
     boolean save(MetaDataSaveDTO metaDataSaveDto);


    /**
     * 修改元数据
     * @param metaDataUpdateDto 元数据修改DTO
     * @return boolean
     */
     boolean updateById(MetaDataUpdateDTO metaDataUpdateDto);


    /**
     * 根据id删除元数据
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
      * @param metaDataDto 元数据导出DTO
      * @param response http response
      */
     void exportData(MetaDataDTO metaDataDto, HttpServletResponse response);
}
