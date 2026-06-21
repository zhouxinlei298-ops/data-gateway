package org.apollo.data.gateway.domain.convert.application;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apollo.data.gateway.domain.model.dto.application.ApplicationDTO;
import org.apollo.data.gateway.domain.model.dto.application.ApplicationSaveDTO;
import org.apollo.data.gateway.domain.model.dto.application.ApplicationUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.application.ApplicationExportVO;
import org.apollo.data.gateway.domain.model.vo.application.ApplicationVO;
import org.apollo.data.gateway.infrastructure.entity.application.Application;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * <p>
 * 应用信息 转换类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Mapper
public interface ApplicationConvert {

    ApplicationConvert INSTANCE = Mappers.getMapper(ApplicationConvert.class);

    /**
     * applicationDto转换为Application
     *
     * @param applicationDto 应用信息DTO对象
     * @return Application
     */
    Application convertApplication(ApplicationDTO applicationDto);

    /**
     * applicationSaveDto转换为Application
     *
     * @param applicationSaveDto 应用信息保存对象
     * @return Application
     */
    Application convertApplication(ApplicationSaveDTO applicationSaveDto);

    /**
     * applicationUpdateDto转换为Application
     *
     * @param applicationUpdateDto 应用信息更新对象
     * @return Application
     */
    Application convertApplication(ApplicationUpdateDTO applicationUpdateDto);

    /**
     * Application转换为ApplicationVO
     *
     * @param application 应用信息DTO对象
     * @return ApplicationVO
     */
    ApplicationVO convertApplicationVo(Application application);

    /**
     * application列表转换为ApplicationVO列表
     *
     * @param applicationList 应用信息列表
     * @return List<ApplicationVO>
     */
    List<ApplicationVO> convertApplicationVoList(List<Application> applicationList);

    /**
     * 应用信息分页对象转换为ApplicationVO分页对象
     *
     * @param applicationPage 应用信息分页对象
     * @return Page<ApplicationVO>
     */
    Page<ApplicationVO> convertApplicationVoPage(Page<Application> applicationPage);

    /**
     * 应用信息对象转换为应用信息导出VO对象
     *
     * @param application 应用信息
     * @return ApplicationExportVO
     */
    ApplicationExportVO convertApplicationExportVo(Application application);
}
