package org.apollo.open.docking.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Objects;

/**
 * @author leo
 * @version v1.0.0
 * @Description : 推送到数据对接平台的接口编码code
 * @Create on : 2024/5/30 11:17
 **/
@AllArgsConstructor
@Getter
public enum ApiCodeEnum {

    /**
     * 限额系统推送到数据对接平台的接口编码code
     */
    ENTERPRISE_API_CODE("xe_push_enterprise", "企业信息的接口编码code"),
    USER_API_CODE("xe_push_user", "账号信息的接口编码code"),
    PROPRIETOR_UNIT_API_CODE("xe_push_proprietor_unit", "业主单位信息的接口编码code"),
    SSO_API_CODE("xe_push_sso", "单点登录接口编码code"),
    PROJECT_SECTION_API_CODE("xe_push_project_section", "项目标段信息（工程建设）的接口编码code"),
    PROJECT_CONTRACT_API_CODE("xe_push_project_contract", "项目合同信息的接口编码code"),
    TRADING_CENTER_API_CODE("xe_push_trading_center", "交易中心机构信息的接口编码code"),
    PROJECT_SECTION_PROCUREMENT_API_CODE("xe_push_project_section_procurement", "项目标段信息（采购）的接口编码code"),
    PROJECT_SECTION_PROPERTY_API_CODE("xe_push_project_section_property", "项目标段信息（产权）的接口编码code"),
    TRADING_NOTICE_APPROVAL_API_CODE("xe_push_trading_notice_approval", "交易公告审批完成通知的接口编码code"),
    PROJECT_TERMINATION_API_CODE("xe_push_project_termination", "项目关闭（终止）信息的接口编码code"),
    /**
     * 交易系统推送到数据对接平台的接口编码code
     */
    TRADING_NOTICE_API_CODE("jy_push_trading_notice", "交易公告新增的接口编码code"),
    TRADING_NODE_API_CODE("jy_push_trading_node", "交易节点新增/变更的接口编码code"),
    TODO_LIST_API_CODE("jy_push_todo_list", "待办事项新增/变更的接口编码code"),
    BID_WINNING_ENTERPRISE_API_CODE("jy_push_bid_winning_enterprise", "中标企业信息的接口编码code"),
    BIDDING_ENTERPRISE_API_CODE("jy_push_bidding_enterprise", "投标企业信息的接口编码code"),
    TENDER_ENTERPRISE_API_CODE("jy_push_tender_enterprise", "企业信息同步（投标企业）的接口编码code"),
    QUERY_INTEGEREGRITY_SCORE_API_CODE("jy_query_integeregrity_score", "响应人限制交易情况查询的接口编码code"),
    BID_OPENING_API_CODE("jy_push_bid_opening", "开标信息的接口编码code"),
    EXPERT_CONSULTATION_API_CODE("jy_push_expert_consultation", "评审咨询会信息的接口编码code"),
    EXPERT_API_CODE("jy_push_expert", "评审人员信息的接口编码code"),
    EXPERT_RESULT_API_CODE("jy_push_expert_result", "评审结果信息的接口编码code"),
    EXPERT_RESULT_DETAILS_API_CODE("jy_push_expert_result_details", "评审结果明细信息的接口编码code"),
    PROJECT_ABNORMAL_API_CODE("jy_push_project_abnormal", "项目交易异常信息的接口编码code"),
    INVITATION_LETTER_API_CODE("jy_push_invitation_letter", "邀请书信息的接口编码code"),
    PROJECT_ARCHIVE_API_CODE("jy_push_project_archive", "项目归档资料的接口编码code"),
    /**
     * 浙政钉-政府端的接口编码code-华数传媒
     */
    GOV_ACCESSTOKEN_API_CODE("hs_query_gov_accessToken", "获取访问凭证(accessToken)的接口编码code"),
    GOV_USER_HS_API_CODE("hs_query_gov_user", "查询政府用户信息的接口编码code"),
    GOV_USER_AUTHORIZE_API_CODE("hs_query_gov_user_authorize", "校验用户是否有应用权限的接口编码code"),
    /**
     * 浙里办-企业端的接口编码code-数智政通
     */
    GOV_USER_SZ_API_CODE("sz_query_gov_user", "查询政府用户信息的接口编码code"),
    COMPANY_USER_API_CODE("sz_query_company_user", "查询企业用户信息的接口编码code"),
    ;

    private final String code;
    private final String name;

    public static ApiCodeEnum getByValue(String value) {
        if (value == null) {
            return null;
        }
        ApiCodeEnum[] values = values();
        for (ApiCodeEnum obj : values) {
            if (Objects.equals(obj.getCode(), value)) {
                return obj;
            }
        }
        return null;
    }

}
