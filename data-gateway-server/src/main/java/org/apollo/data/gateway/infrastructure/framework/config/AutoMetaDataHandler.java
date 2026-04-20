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

    public AutoMetaDataHandler() {
        log.info("AutoMetaDataHandler constructor is deprecated");
    }

    @Override
    public void insertFill(MetaObject metaObject) {
        injectId(metaObject);
        injectField(metaObject, EntityConstant.TENANT_ID_FIELD, BaseContextConstants.TENANT_ID);
        injectField(metaObject, "createdAt", null);
        injectField(metaObject, "updatedAt", null);
        injectField(metaObject, "createdBy", BaseContextConstants.JWT_KEY_NAME);
        injectField(metaObject, "updatedBy", BaseContextConstants.JWT_KEY_NAME);
    }

    @Override
    public void updateCommonColumn(MetaObject metaObject) {
        injectField(metaObject, "updatedAt", null);
        injectField(metaObject, "updatedBy", BaseContextConstants.JWT_KEY_NAME);
    }
}
