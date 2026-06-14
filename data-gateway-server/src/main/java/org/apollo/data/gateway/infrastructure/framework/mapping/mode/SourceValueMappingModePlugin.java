package org.apollo.data.gateway.infrastructure.framework.mapping.mode;

import org.apollo.data.gateway.infrastructure.framework.mapping.MappingModeEnum;
import org.springframework.stereotype.Component;

@Component
public class SourceValueMappingModePlugin extends AbstractMappingModePlugin {

    @Override
    public MappingModeEnum mode() {
        return MappingModeEnum.SOURCE_VALUE;
    }
}
