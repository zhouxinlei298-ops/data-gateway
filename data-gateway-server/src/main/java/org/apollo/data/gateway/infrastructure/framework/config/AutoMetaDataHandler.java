package org.apollo.data.gateway.infrastructure.framework.config;

import lombok.extern.slf4j.Slf4j;
import org.apache.ibatis.reflection.MetaObject;
import org.phoenix.constant.BaseContextConstants;
import org.phoenix.core.context.RequestLocalContextHolder;
import org.phoenix.database.mybatis.hander.MetaDataHandler;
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
    public void insertCommonColumn(MetaObject metaObject) {
        super.insertCommonColumn(metaObject);
        Long sourceOrgId = RequestLocalContextHolder.get(BaseContextConstants.SOURCE_ORG_ID, Long.TYPE);
        log.info("Inserting common column sourceOrgId value: {}", sourceOrgId);
        injectField(metaObject, "createdAt", null);
        injectField(metaObject, "updatedAt", null);
        injectField(metaObject, "createdBy", BaseContextConstants.JWT_KEY_USER_ID);
        injectField(metaObject, "updatedBy", BaseContextConstants.JWT_KEY_USER_ID);
    }
}
