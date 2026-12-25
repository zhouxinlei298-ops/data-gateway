package org.apollo.data.gateway.infrastructure.repository.system;

import cn.hutool.core.convert.Convert;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Constants;
import com.github.sparkzxl.core.entity.cache.CacheKey;
import com.github.sparkzxl.core.entity.cache.CacheKeyBuilder;
import com.github.sparkzxl.core.util.ArgumentAssert;
import com.github.sparkzxl.core.util.MapHelper;
import com.github.sparkzxl.mybatis.base.repository.impl.SuperCacheRepositoryImpl;
import com.github.sparkzxl.mybatis.echo.core.LoadService;
import com.github.sparkzxl.mybatis.echo.properties.EchoProperties;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.Strings;
import org.apollo.data.gateway.domain.repository.system.DictRepository;
import org.apollo.data.gateway.infrastructure.entity.system.Dict;
import org.apollo.data.gateway.infrastructure.mapper.DictMapper;
import org.apollo.data.gateway.infrastructure.repository.cache.DictCacheKeyBuilder;
import org.apollo.data.gateway.infrastructure.repository.cache.DictDataTypeCacheKeyBuilder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

import java.io.Serializable;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * <p>
 * 数据词典 仓储实现类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Repository
public class DictRepositoryImpl extends SuperCacheRepositoryImpl<DictMapper, Dict> implements DictRepository, LoadService {

    @Autowired
    private EchoProperties echoProperties;

    @Override
    public List<Dict> listByDataType(String dataType) {
        CacheKey cacheKey = new DictDataTypeCacheKeyBuilder().key(dataType);
        Function<CacheKey, Set<Object>> loader = k -> {
            List<Long> dictIdList = listObjs(new LambdaQueryWrapper<Dict>()
                    .select(Dict::getId).eq(Dict::getDataType, dataType)
                    .eq(Dict::getStatus, true), Convert::toLong);
            if (CollectionUtils.isNotEmpty(dictIdList)) {
                return new HashSet<>(dictIdList);
            }
            return Collections.emptySet();
        };
        List<Dict> dictList = listByKey(cacheKey, loader);
        return dictList.stream().sorted(Comparator.comparing(Dict::getSort)).collect(Collectors.toList());
    }

    @Override
    public Map<String, List<Dict>> mapByDataTypes(List<String> dataTypes) {
        Map<String, List<Dict>> dictMap = new LinkedHashMap<>();
        if (CollectionUtils.isEmpty(dataTypes)) {
            return dictMap;
        }
        for (String dataType : dataTypes) {
            if (StrUtil.isBlank(dataType)) {
                continue;
            }
            dictMap.put(dataType, listByDataType(dataType));
        }
        return dictMap;
    }

    @Override
    public void refreshCache() {
        List<Dict> dictList = list();
        dictList.stream()
                .map(Dict::getId)
                .filter(Objects::nonNull)
                .map(id -> new DictCacheKeyBuilder().key(id))
                .forEach(this::delCache);
        dictList.stream()
                .map(Dict::getDataType)
                .filter(StringUtils::isNotBlank)
                .distinct()
                .map(dataType -> new DictDataTypeCacheKeyBuilder().key(dataType))
                .forEach(this::delCache);
    }

    @Override
    public Map<Serializable, Object> findByIds(Set<Serializable> types) {
        if (types.isEmpty()) {
            return Collections.emptyMap();
        }
        // 1. 根据 字典编码查询可用的字典列表
        List<Dict> finalDictList = Lists.newArrayList();
        for (Serializable type : types) {
            List<Dict> dictList = listByDataType((String) type);
            if (CollectionUtils.isNotEmpty(dictList)) {
                finalDictList.addAll(dictList);
            }
        }
        // 2. 将 list 转换成 Map，Map的key是字典编码，value是字典名称
        ImmutableMap<String, String> typeMap = MapHelper.uniqueIndex(finalDictList,
                (item) -> StrUtil.join(echoProperties.getDictSeparator(), item.getDataType(), item.getDataValue())
                , Dict::getDataName);
        // 3. 将 Map<String, String> 转换成 Map<Serializable, Object>
        Map<Serializable, Object> typeCodeNameMap = new HashMap<>(typeMap.size());
        typeCodeNameMap.putAll(typeMap);
        return typeCodeNameMap;
    }

    @Override
    public Map<Serializable, Object> findByIdsAndFilter(Set<Serializable> ids) {
        return Maps.newHashMap();
    }

    @Override
    public boolean save(Dict dict) {
        boolean saved = super.save(dict);
        CacheKey cacheKey = new DictDataTypeCacheKeyBuilder().key(dict.getDataType());
        delCache(cacheKey);
        return saved;
    }

    @Override
    public boolean batchSave(List<Dict> dictList) {
        if (CollectionUtils.isEmpty(dictList)) {
            return false;
        }
        boolean saved = super.saveBatch(dictList, Constants.DEFAULT_BATCH_SIZE);
        if (saved) {
            // 批量失效涉及的字典类别缓存
            dictList.stream()
                    .map(Dict::getDataType)
                    .filter(StringUtils::isNotBlank)
                    .distinct()
                    .forEach(dataType -> delCache(new DictDataTypeCacheKeyBuilder().key(dataType)));
        }
        return saved;
    }

    @Override
    public boolean updateById(Dict dict) {
        Dict originalDict = getById(dict.getId());
        ArgumentAssert.notNull(originalDict, "字典项为空");
        ArgumentAssert.isTrue(Strings.CS.equals(originalDict.getDataType(), dict.getDataType()), "字典类别不能变更");
        boolean updateBool = super.updateById(dict);
        CacheKey cacheKey = new DictDataTypeCacheKeyBuilder().key(originalDict.getDataType());
        delCache(cacheKey);
        return updateBool;
    }

    @Override
    public boolean deleteById(Long id) {
        Dict dict = getById(id);
        ArgumentAssert.notNull(dict, "字典项为空");
        boolean removed = super.removeById(id);
        CacheKey cacheKey = new DictDataTypeCacheKeyBuilder().key(dict.getDataType());
        delCache(cacheKey);
        return removed;
    }

    @Override
    public void removeByDataType(String dataType) {
        List<Dict> dictList = listByDataType(dataType);
        if (CollectionUtils.isEmpty(dictList)) {
            return;
        }
        List<Long> dictIdList = dictList.stream().map(Dict::getId).collect(Collectors.toList());
        super.removeByIds(dictIdList);
        CacheKey cacheKey = new DictDataTypeCacheKeyBuilder().key(dataType);
        delCache(cacheKey);
    }

    @Override
    protected CacheKeyBuilder cacheKeyBuilder() {
        return new DictCacheKeyBuilder();
    }
}
