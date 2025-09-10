package org.apollo.data.gateway.domain.service.api;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.apollo.data.gateway.domain.repository.mapping.FieldMappingRepository;
import org.apollo.data.gateway.infrastructure.entity.mapping.FieldMapping;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

@SpringBootTest
class ApiRequestFieldServiceImplTest {

    @Autowired
    private FieldMappingRepository fieldMappingRepository;

    @Test
    public void updateById() {
        List<FieldMapping> fieldMappingList = fieldMappingRepository.list(new LambdaQueryWrapper<FieldMapping>()
                .eq(FieldMapping::getSourceFieldId, 1)
                .or()
                .eq(FieldMapping::getTargetFieldId, 2));
    }


}
