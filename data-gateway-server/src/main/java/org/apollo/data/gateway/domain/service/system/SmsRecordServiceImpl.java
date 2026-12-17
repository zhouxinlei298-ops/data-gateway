package org.apollo.data.gateway.domain.service.system;

import com.google.common.net.HttpHeaders;
import com.github.sparkzxl.core.util.ArgumentAssert;
import jakarta.servlet.http.HttpServletResponse;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import cn.hutool.core.util.DesensitizedUtil;
import org.apollo.data.gateway.application.service.system.SmsRecordService;
import org.apollo.data.gateway.domain.convert.system.SmsRecordConvert;
import org.apollo.data.gateway.domain.model.dto.system.SmsRecordDTO;
import org.apollo.data.gateway.domain.model.vo.system.SmsRecordVO;
import org.apollo.data.gateway.domain.repository.system.SmsRecordRepository;
import org.apollo.data.gateway.infrastructure.entity.system.SmsRecord;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 短信消息记录 服务实现类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-23
 * @see SmsRecordService
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SmsRecordServiceImpl implements SmsRecordService {

    private final SmsRecordRepository smsRecordRepository;

    /**
     * 分页条件查询
     *
     * @param smsRecordDto 短信消息记录DTO对象
     * @param page 分页入参
     * @return 匹配条件的分页查询结果
     * @author zhouxinlei
     * @since 2025-06-23
     */
    @Override
    public Page<SmsRecordVO> page(Page<SmsRecord> page, SmsRecordDTO smsRecordDto) {
        return queryPageBeforeId(page, smsRecordDto, null);
    }

    /**
     * 复用管理查询条件读取记录，导出时使用排他 ID 游标而非不断增加页码。
     *
     * @param page 分页参数，导出固定读取第一页且不执行总数查询
     * @param smsRecordDto 记录筛选条件
     * @param beforeId 只读取小于该 ID 的记录；为空时读取最新一批
     * @return 按 ID 倒序排列的记录
     */
    private Page<SmsRecordVO> queryPageBeforeId(Page<SmsRecord> page, SmsRecordDTO smsRecordDto, Long beforeId) {
        queryPageCheck(smsRecordDto);
        SmsRecord smsRecord = convertPageQuerySmsRecord(smsRecordDto);
        QueryWrapper<SmsRecord> queryWrapper = new QueryWrapper<>(smsRecord);
        queryWrapper.lt(beforeId != null, "id", beforeId).orderByDesc("id");
        applyCreateTimeRange(queryWrapper, smsRecordDto.getCreateTimeList());
        buildPageQueryWrapper(smsRecord, queryWrapper);
        Page<SmsRecord> smsRecordPage = smsRecordRepository.page(page, queryWrapper);
        return assignment(convertSmsRecordVoPage(smsRecordPage));
    }

    /**
     * 分页条件检查
     *
     * @param smsRecordDto 短信消息记录DTO对象
     * @author zhouxinlei
     * @since 2025-06-23
     */
    private void queryPageCheck(SmsRecordDTO smsRecordDto) {

    }

    /**
     * 追加发送时间范围条件（create_time GTE/LTE）。
     *
     * @param queryWrapper 查询包装器
     * @param createTimeList 发送时间范围（[开始, 结束]，yyyy-MM-dd HH:mm:ss 或 yyyy-MM-dd）
     */
    private void applyCreateTimeRange(QueryWrapper<SmsRecord> queryWrapper, List<String> createTimeList) {
        if (createTimeList == null || createTimeList.isEmpty()) {
            return;
        }
        LocalDateTime start = parseCreateTime(createTimeList.get(0), true);
        LocalDateTime end = createTimeList.size() > 1 ? parseCreateTime(createTimeList.get(1), false) : null;
        if (start != null && end != null) {
            ArgumentAssert.isFalse(start.isAfter(end), "发送时间范围有误，开始时间不能大于结束时间");
        }
        queryWrapper.ge(start != null, "create_time", start);
        queryWrapper.le(end != null, "create_time", end);
    }

    private LocalDateTime parseCreateTime(String text, boolean startOfDay) {
        if (text == null || text.isBlank()) {
            return null;
        }
        try {
            return LocalDateTime.parse(text, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        } catch (DateTimeParseException ignored) {
            // 仅传日期时按当天起始/结束时刻展开
        }
        LocalDate date = LocalDate.parse(text, DateTimeFormatter.ofPattern("yyyy-MM-dd"));
        return startOfDay ? date.atStartOfDay() : date.atTime(23, 59, 59);
    }

    /**
     * 分页查询模型转换
     *
     * @param smsRecordDto 短信消息记录DTO对象
     * @return 转换后的SmsRecord 对象
     * @author zhouxinlei
     * @since 2025-06-23
     */
    private SmsRecord convertPageQuerySmsRecord(SmsRecordDTO smsRecordDto) {
        return SmsRecordConvert.INSTANCE.convertSmsRecord(smsRecordDto);
    }

    /**
     * 构建分页查询条件
     *
     * @param smsRecord 短信消息记录
     * @param queryWrapper 查询Wrapper
     * @author zhouxinlei
     * @since 2025-06-23
     */
    private void buildPageQueryWrapper(SmsRecord smsRecord, QueryWrapper<SmsRecord> queryWrapper) {

    }

    /**
     * 分页,增强返回参数追加
     *
     * @param smsRecordVOPage 分页显示VO
     * @return 完成字段补充后的分页记录
     * @author zhouxinlei
     * @since 2025-06-23
     */
    private Page<SmsRecordVO> assignment(Page<SmsRecordVO> smsRecordVOPage) {
        smsRecordVOPage.getRecords().forEach(SmsRecordServiceImpl::maskReceiver);
        return smsRecordVOPage;
    }

    /**
     * 分页显示模型转换
     *
     * @param page 分页显示VO
     * @return 转换后的Page<SmsRecordVO> 对象
     * @author zhouxinlei
     * @since 2025-06-23
     */
    private Page<SmsRecordVO> convertSmsRecordVoPage(Page<SmsRecord> page) {
        return SmsRecordConvert.INSTANCE.convertSmsRecordVoPage(page);
    }

    /**
     * 集合条件查询
     *
     * @param smsRecordDto 短信消息记录DTO对象
     * @return 匹配条件的记录列表
     * @author zhouxinlei
     * @since 2025-06-23
     */
    @Override
    public List<SmsRecordVO> list(SmsRecordDTO smsRecordDto) {
        queryListCheck(smsRecordDto);
        SmsRecord smsRecord = convertSmsRecordListQuery(smsRecordDto);
        QueryWrapper<SmsRecord> queryWrapper = new QueryWrapper<>(smsRecord);
        queryWrapper.orderByDesc("id");
        buildListQueryWrapper(smsRecord, queryWrapper);
        List<SmsRecord> smsRecordList = smsRecordRepository.list(queryWrapper);
        List<SmsRecordVO> smsRecordVoList = convertSmsRecordVoList(smsRecordList);
        return assignment(smsRecordVoList);
    }

    /**
     * 集合条件检查
     *
     * @param smsRecordDto 短信消息记录DTO对象
     * @author zhouxinlei
     * @since 2025-06-23
     */
    private void queryListCheck(SmsRecordDTO smsRecordDto) {

    }

    /**
     * 列表查询模型转换
     *
     * @param smsRecordDto 短信消息记录DTO对象
     * @return 转换后的SmsRecord 对象
     * @author zhouxinlei
     * @since 2025-06-23
     */
    private SmsRecord convertSmsRecordListQuery(SmsRecordDTO smsRecordDto) {
        return SmsRecordConvert.INSTANCE.convertSmsRecord(smsRecordDto);
    }

    /**
     * 构建列表查询条件
     *
     * @param smsRecord 短信消息记录
     * @param queryWrapper 查询Wrapper
     * @author zhouxinlei
     * @since 2025-06-23
     */
    private void buildListQueryWrapper(SmsRecord smsRecord, QueryWrapper<SmsRecord> queryWrapper) {

    }

    /**
     * 列表显示模型转换
     *
     * @param smsRecordList 短信消息记录列表
     * @return 转换后的List<SmsRecordVO> 对象
     * @author zhouxinlei
     * @since 2025-06-23
     */
    public List<SmsRecordVO> convertSmsRecordVoList(List<SmsRecord> smsRecordList) {
        return SmsRecordConvert.INSTANCE.convertSmsRecordVoList(smsRecordList);
    }

    /**
     * 集合,增强返回参数追加
     *
     * @param smsRecordVoList 短信消息记录VO列表
     * @return 匹配条件的记录列表
     * @author zhouxinlei
     * @since 2025-06-23
     */
    private List<SmsRecordVO> assignment(List<SmsRecordVO> smsRecordVoList) {
        smsRecordVoList.forEach(SmsRecordServiceImpl::maskReceiver);
        return smsRecordVoList;
    }

    /**
     * 单条条件查询
     *
     * @param id 记录标识
     * @return 短信发送记录详情
     * @author zhouxinlei
     * @since 2025-06-23
     */
    @Override
    public SmsRecordVO getById(Long id) {
        SmsRecord smsRecord = smsRecordRepository.getById(id);
        SmsRecordVO smsRecordVo = convertSmsRecordVo(smsRecord);
        return assignment(smsRecordVo);
    }

    /**
     * 详情显示模型转换
     *
     * @param smsRecord 短信消息记录
     * @return 转换后的SmsRecordVO 对象
     * @author zhouxinlei
     * @since 2025-06-23
     */
    private SmsRecordVO convertSmsRecordVo(SmsRecord smsRecord) {
        return SmsRecordConvert.INSTANCE.convertSmsRecordVo(smsRecord);
    }

    /**
     * 单条，增强返回参数追加
     *
     * @param smsRecordVO 短信消息记录VO
     * @return 短信发送记录详情
     * @author zhouxinlei
     * @since 2025-06-23
     */
    private SmsRecordVO assignment(SmsRecordVO smsRecordVO) {
        return maskReceiver(smsRecordVO);
    }

    /**
     * 使用 Hutool 手机号规则脱敏，空白值返回空字符串。
     *
     * @param record 短信记录显示对象
     * @return 已脱敏的记录
     */
    private static SmsRecordVO maskReceiver(SmsRecordVO record) {
        if (record != null) {
            record.setReceiver(DesensitizedUtil.mobilePhone(record.getReceiver()));
        }
        return record;
    }

    /**
     * 导出短信发送记录为 UTF-8 CSV
     *
     * @param smsRecordDto 短信消息记录导出DTO
     * @param response 承载 UTF-8 CSV 下载内容的 Servlet 响应
     * @author zhouxinlei
     * @since 2025-06-23
     */
    @Override
    public void exportData(SmsRecordDTO smsRecordDto, HttpServletResponse response) {
        response.setContentType("text/csv;charset=UTF-8");
        response.setHeader(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=sms-records.csv");
        try {
            java.io.Writer writer = response.getWriter();
            writer.write("\uFEFFID,标题,业务编码,接收号码,状态,短信内容,模板参数,厂商结果,发送时间\r\n");
            // 沿 ID 倒序游标读取，避免并发新增记录推动偏移分页，导致旧记录重复导出。
            Long beforeId = null;
            while (true) {
                Page<SmsRecordVO> result = queryPageBeforeId(new Page<>(1, 500, false), smsRecordDto, beforeId);
                for (SmsRecordVO record : result.getRecords()) {
                    writer.write(java.util.stream.Stream
                        .of(record.getId(), record.getTitle(), record.getType(), record.getReceiver(),
                                record.getStatus(), record.getContext(), record.getTemplateParam(),
                                record.getSmsResult(), record.getCreateTime())
                        .map(SmsRecordServiceImpl::csvCell)
                        .collect(java.util.stream.Collectors.joining(",")));
                    writer.write("\r\n");
                }
                if (result.getRecords().size() < 500) {
                    break;
                }
                beforeId = result.getRecords().getLast().getId();
            }
            writer.flush();
        }
        catch (java.io.IOException e) {
            throw new IllegalStateException("短信记录导出失败", e);
        }
    }

    private static String csvCell(Object value) {
        String text = value == null ? "" : value.toString();
        if ((!text.stripLeading().isEmpty() && "=+@-".indexOf(text.stripLeading().charAt(0)) >= 0)
                || text.startsWith("\t") || text.startsWith("\r")) {
            text = "'" + text;
        }
        return "\"" + text.replace("\"", "\"\"") + "\"";
    }

}
