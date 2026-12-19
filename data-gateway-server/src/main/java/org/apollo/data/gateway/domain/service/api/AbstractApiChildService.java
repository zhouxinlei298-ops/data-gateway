package org.apollo.data.gateway.domain.service.api;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.github.sparkzxl.core.util.ArgumentAssert;
import org.apollo.data.gateway.domain.repository.api.ApiRepository;
import org.apollo.data.gateway.infrastructure.framework.cache.TransactionCacheEvictionSupport;

import java.util.List;

/**
 * 接口子表（请求头 / 请求字段 / 响应字段）服务的通用骨架（审计 R-01）。
 *
 * <p>三个子表服务的 CRUD 骨架完全同构：查询三件套（page/list/getById）与写三件套
 * （save/updateById/deleteById）仅实体、DTO、VO、Convert、Repository 类型与少量
 * 校验/缓存钩子不同。本类以模板方法收敛公共骨架，差异点全部以钩子留给子类：</p>
 *
 * <ul>
 *   <li>校验钩子：{@link #saveCheck(Object)} / {@link #updateCheck(Object, Object)}
 *       （含 updateCheck 的 apiId 防改与 headerKey/fieldCode/fieldPath 层级校验）；</li>
 *   <li>缓存钩子：{@link #evictApiDataCacheOnSave(Object)}、
 *       {@link #updateEntity(Object, LambdaUpdateWrapper)}、
 *       {@link #evictApiDataCacheOnDelete(Object)}，保留三者提交后失效的既有形态；</li>
 *   <li>联动钩子：{@link #afterSaveSuccess(Object)} / {@link #afterUpdateSuccess(Object, Object, Object)} /
 *       {@link #afterDeleteSuccess(Object)}，承接模型数据范围刷新与裁剪；</li>
 *   <li>查询钩子：{@code buildPageQueryWrapper} / {@code buildListQueryWrapper} /
 *       {@code buildUpdateWrapper} 与 {@code assignment} 空实现默认值。</li>
 * </ul>
 *
 * <p>事务边界约定：{@code @Transactional} 注解保留在各子类的公共方法上，
 * 本类模板方法只承载方法体逻辑，Spring 代理入口与注解位置同重构前保持一致，
 * 不改变事务与缓存失效的代理语义。</p>
 *
 * @author zhouxinlei
 * @since 2026-12-19
 */
public abstract class AbstractApiChildService<E, D, S, U, V> {

    protected final ApiRepository apiRepository;
    protected final TransactionCacheEvictionSupport transactionCacheEvictionSupport;

    protected AbstractApiChildService(ApiRepository apiRepository,
                                      TransactionCacheEvictionSupport transactionCacheEvictionSupport) {
        this.apiRepository = apiRepository;
        this.transactionCacheEvictionSupport = transactionCacheEvictionSupport;
    }

    /**
     * 子表仓储，承载 MyBatis-Plus 通用 CRUD。
     */
    protected abstract IService<E> getRepository();

    // ==================================================================
    // 查询骨架
    // ==================================================================

    /**
     * 分页条件查询骨架。
     */
    protected Page<V> pageInternal(Page<E> page, D dto) {
        queryPageCheck(dto);
        E entity = convertPageQuery(dto);
        QueryWrapper<E> queryWrapper = new QueryWrapper<>(entity);
        buildPageQueryWrapper(entity, queryWrapper);
        Page<E> entityPage = getRepository().page(page, queryWrapper);
        return assignment(convertVoPage(entityPage));
    }

    /**
     * 集合条件查询骨架。
     */
    protected List<V> listInternal(D dto) {
        queryListCheck(dto);
        E entity = convertListQuery(dto);
        QueryWrapper<E> queryWrapper = new QueryWrapper<>(entity);
        buildListQueryWrapper(entity, queryWrapper);
        List<E> entityList = getRepository().list(queryWrapper);
        return assignment(convertVoList(entityList));
    }

    /**
     * 单条条件查询骨架。
     */
    protected V getByIdInternal(Long id) {
        E entity = getRepository().getById(id);
        return assignment(convertVo(entity));
    }

    // ==================================================================
    // 写骨架（@Transactional 由子类公共方法声明，代理入口不变）
    // ==================================================================

    /**
     * 新增骨架：校验 → 转换 → 提交后失效接口数据缓存 → 保存 → 成功后联动钩子。
     */
    protected boolean saveInternal(S dto) {
        saveCheck(dto);
        E entity = convertSaveModel(dto);
        evictApiDataCacheOnSave(entity);
        boolean saved = getRepository().save(entity);
        if (saved) {
            afterSaveSuccess(entity);
        }
        return saved;
    }

    /**
     * 修改骨架：原记录加载 → 更新校验 → 转换 → 构建条件 → 更新（含缓存钩子）→ 成功后联动钩子。
     */
    protected boolean updateByIdInternal(U dto) {
        E original = getRepository().getById(updateId(dto));
        updateCheck(dto, original);
        E entity = convertUpdateModel(dto);
        LambdaUpdateWrapper<E> lambdaUpdateWrapper = new LambdaUpdateWrapper<>();
        buildUpdateWrapper(entity, lambdaUpdateWrapper);
        boolean updated = updateEntity(entity, lambdaUpdateWrapper);
        if (updated) {
            afterUpdateSuccess(dto, original, entity);
        }
        return updated;
    }

    /**
     * 删除骨架：存在性校验 → 缓存钩子 → 删除 → 成功后联动钩子。
     */
    protected boolean deleteByIdInternal(Long id) {
        E entity = getRepository().getById(id);
        ArgumentAssert.notNull(entity, notFoundMessage());
        evictApiDataCacheOnDelete(entity);
        boolean removed = getRepository().removeById(id);
        if (removed) {
            afterDeleteSuccess(entity);
        }
        return removed;
    }

    // ==================================================================
    // 差异钩子
    // ==================================================================

    /**
     * 取更新 DTO 的主键（三者 DTO 无公共父类）。
     */
    protected abstract Long updateId(U dto);

    /**
     * 新增校验钩子（唯一性、字段格式与层级等）。
     */
    protected abstract void saveCheck(S dto);

    /**
     * 更新校验钩子：apiId 为不可变父键的防改校验（W-03）在各自实现中保留。
     */
    protected abstract void updateCheck(U dto, E original);

    protected abstract E convertPageQuery(D dto);

    protected abstract E convertListQuery(D dto);

    protected abstract E convertSaveModel(S dto);

    /**
     * 修改转换钩子（含 id 非空校验）。
     */
    protected abstract E convertUpdateModel(U dto);

    protected abstract V convertVo(E entity);

    protected abstract Page<V> convertVoPage(Page<E> page);

    protected abstract List<V> convertVoList(List<E> list);

    protected abstract String notFoundMessage();

    /**
     * 构建分页查询条件钩子（当前三者均为空）。
     */
    protected void buildPageQueryWrapper(E entity, QueryWrapper<E> queryWrapper) {

    }

    /**
     * 构建列表查询条件钩子（当前三者均为空）。
     */
    protected void buildListQueryWrapper(E entity, QueryWrapper<E> queryWrapper) {

    }

    /**
     * 构建修改条件钩子（按 id 等值更新）。
     */
    protected void buildUpdateWrapper(E entity, LambdaUpdateWrapper<E> updateWrapper) {

    }

    /**
     * 新增后的接口数据缓存失效钩子。
     */
    protected void evictApiDataCacheOnSave(E entity) {

    }

    /**
     * 更新执行钩子：三者提交后失效的注册时机不同（请求字段为更新成功后注册，
     * 请求头/响应字段为更新前注册），由子类覆写保持原顺序。
     */
    protected boolean updateEntity(E entity, LambdaUpdateWrapper<E> updateWrapper) {
        return getRepository().update(entity, updateWrapper);
    }

    /**
     * 更新成功后的联动钩子（模型数据范围刷新与旧范围裁剪）。
     */
    protected void afterUpdateSuccess(U dto, E original, E entity) {

    }

    /**
     * 删除时的接口数据缓存失效钩子。
     */
    protected void evictApiDataCacheOnDelete(E entity) {

    }

    /**
     * 删除成功后的联动钩子。
     */
    protected void afterDeleteSuccess(E entity) {

    }

    /**
     * 保存成功后的联动钩子。
     */
    protected void afterSaveSuccess(E entity) {

    }

    // ==================================================================
    // 查询增强钩子（保留生成器空壳默认行为）
    // ==================================================================

    protected void queryPageCheck(D dto) {

    }

    protected void queryListCheck(D dto) {

    }

    protected Page<V> assignment(Page<V> voPage) {
        voPage.getRecords().forEach(vo -> {
        });
        return voPage;
    }

    protected List<V> assignment(List<V> voList) {
        voList.forEach(vo -> {
        });
        return voList;
    }

    protected V assignment(V vo) {
        return vo;
    }
}