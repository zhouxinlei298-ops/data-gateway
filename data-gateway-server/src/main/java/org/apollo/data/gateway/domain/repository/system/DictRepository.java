package org.apollo.data.gateway.domain.repository.system;

import com.github.sparkzxl.mybatis.base.repository.SuperCacheRepository;
import org.apollo.data.gateway.infrastructure.entity.system.Dict;

import java.util.List;
import java.util.Map;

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
     * 批量保存字典项，并按字典类别失效缓存
     *
     * @param dictList 字典项列表
     * @return boolean
     */
    boolean batchSave(List<Dict> dictList);

    /**
     * 根据多个数据字典类别分组查询数据字典项列表
     *
     * @param dataTypes 字典类别集合
     * @return dataType -> List<Dict>
     */
    Map<String, List<Dict>> mapByDataTypes(List<String> dataTypes);

    /**
     * 失效全部字典项与字典类型缓存
     */
    void refreshCache();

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
