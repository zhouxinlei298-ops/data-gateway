package org.apollo.data.gateway.application.service.application;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apollo.data.gateway.domain.model.dto.application.ApplicationSignatureKeyDTO;
import org.apollo.data.gateway.domain.model.dto.application.ApplicationSignatureKeySaveDTO;
import org.apollo.data.gateway.domain.model.vo.application.ApplicationSignatureKeyVO;
import org.apollo.data.gateway.infrastructure.entity.application.ApplicationSignatureKey;

import java.util.List;

/**
 * 应用签名密钥管理用例。
 *
 * @author zhouxinlei
 * @since 2026-09-05
 */
public interface ApplicationSignatureKeyService {

    /**
     * 分页查询应用签名密钥。
     *
     * @param page 分页参数
     * @param queryDTO 查询条件
     * @return 密钥分页结果，密钥内容已脱敏
     */
    Page<ApplicationSignatureKeyVO> page(Page<ApplicationSignatureKey> page, ApplicationSignatureKeyDTO queryDTO);

    /**
     * 查询应用签名密钥列表。
     *
     * @param queryDTO 查询条件
     * @return 密钥列表，密钥内容已脱敏
     */
    List<ApplicationSignatureKeyVO> list(ApplicationSignatureKeyDTO queryDTO);

    /**
     * 查询应用签名密钥详情。
     *
     * @param id 主键ID
     * @return 密钥详情，密钥内容已脱敏
     */
    ApplicationSignatureKeyVO getById(Long id);

    /**
     * 新增密钥版本并执行轮换。
     *
     * @param rotateDTO 轮换命令
     * @return 是否轮换成功
     */
    boolean rotate(ApplicationSignatureKeySaveDTO rotateDTO);

    /**
     * 撤销密钥版本。
     *
     * @param id 密钥主键ID
     * @return 是否撤销成功
     */
    boolean revoke(Long id);
}
