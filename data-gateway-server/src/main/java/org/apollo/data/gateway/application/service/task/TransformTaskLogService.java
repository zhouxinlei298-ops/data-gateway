package org.apollo.data.gateway.application.service.task;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apollo.data.gateway.domain.model.dto.task.TransformTaskLogDTO;
import org.apollo.data.gateway.domain.model.dto.task.TransformTaskLogSaveDTO;
import org.apollo.data.gateway.domain.model.dto.task.TransformTaskLogUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.task.TransformTaskLogVO;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import java.util.List;

/**
 * 任务调用日志 服务类
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
public interface TransformTaskLogService {

    Page<TransformTaskLogVO> page(Page<?> page, TransformTaskLogDTO transformTaskLogDto);

    List<TransformTaskLogVO> list(TransformTaskLogDTO transformTaskLogDto);

    TransformTaskLogVO getById(Long id);

    boolean save(TransformTaskLogSaveDTO transformTaskLogSaveDto);

    boolean updateById(TransformTaskLogUpdateDTO transformTaskLogUpdateDto);

    boolean deleteById(Long id);

    Integer importExcel(MultipartFile multipartFile);

    void exportData(TransformTaskLogDTO transformTaskLogDto, HttpServletResponse response);
}
