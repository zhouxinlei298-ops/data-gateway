package org.apollo.data.gateway.domain.repository.system;

import com.baomidou.mybatisplus.extension.repository.IRepository;
import com.github.sparkzxl.mybatis.base.repository.SuperCacheRepository;
import com.github.sparkzxl.mybatis.base.repository.SuperRepository;
import org.apollo.data.gateway.infrastructure.entity.system.Dict;
import com.github.sparkzxl.mybatis.base.service.SuperCacheService;

import java.util.List;

/**
 * <p>
 * 数据词典 仓储类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
public interface DictRepository extends SuperCacheRepository<Dict> {


    /**
     * 根据数据字典类别查询数据字典项列表
     *
     * @param dataType 字典类别
     * @return List<Dict>
     */
    List<Dict> listByDataType(String dataType);

    /**
     * 根据字典类别删除数据字典
     *
     * @param dataType 字典类别
     */
    void removeByDataType(String dataType);

    /**
     * 根据ID删除字典项
     *
     * @param id 字典项
     * @return boolean
     */
    boolean deleteById(Long id);
}
