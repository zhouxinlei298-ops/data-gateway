package org.apollo.data.gateway.infrastructure.framework.config;

import com.github.sparkzxl.core.constant.BaseContextConstants;
import com.github.sparkzxl.mybatis.constant.EntityConstant;
import com.github.sparkzxl.mybatis.mybatis.hander.MetaDataHandler;
import lombok.extern.slf4j.Slf4j;
import org.apache.ibatis.reflection.MetaObject;
import org.springframework.stereotype.Component;

/**
 * description: 自动插入数据处理
 *
 * @author zhouxinlei
 * @since 2022-10-31 11:01:14
 */
@Component
@Slf4j
public class AutoMetaDataHandler extends MetaDataHandler {

    /**
     * 构造函数，初始化自动元数据处理器。
     * <p>
     * 注意：该构造函数已标记为过时，后续版本可能移除。
     * </p>
     */
    public AutoMetaDataHandler() {
        log.debug("AutoMetaDataHandler constructor is deprecated");
    }

    /**
     * 插入数据时自动填充公共字段。
     * <p>
     * 自动填充以下字段：主键ID、租户ID、创建时间、更新时间、创建人、更新人。
     * 其中租户ID和创建人/更新人从当前上下文中获取。
     * </p>
     *
     * @param metaObject MyBatis 元对象，用于获取和设置实体字段值
     */
    @Override
    public void insertFill(MetaObject metaObject) {
        injectId(metaObject);
        injectField(metaObject, EntityConstant.TENANT_ID_FIELD, BaseContextConstants.TENANT_ID);
        injectField(metaObject, "createdAt", null);
        injectField(metaObject, "updatedAt", null);
        injectField(metaObject, "createdBy", BaseContextConstants.JWT_KEY_NAME);
        injectField(metaObject, "updatedBy", BaseContextConstants.JWT_KEY_NAME);
    }

    /**
     * 更新数据时自动填充公共字段。
     * <p>
     * 自动填充更新时间和更新人字段，更新人从当前上下文中获取。
     * </p>
     *
     * @param metaObject MyBatis 元对象，用于获取和设置实体字段值
     */
    @Override
    public void updateCommonColumn(MetaObject metaObject) {
        injectField(metaObject, "updatedAt", null);
        injectField(metaObject, "updatedBy", BaseContextConstants.JWT_KEY_NAME);
    }
}
