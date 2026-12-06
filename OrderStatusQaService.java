package com.macro.mall.portal.service;

/**
 * E7-01 订单状态问答的统一接口：普通路径与 LLM 路径实现同一业务。
 */
public interface OrderStatusQaService {
    /**
     * 对自然语言问句做订单状态问答。
     * @param query 用户问句（如「我的待付款订单有哪些」）
     * @param memberId 会员 id（事实来源：只查该会员的订单）
     * @return 结构化结果
     */
    OrderStatusQaResult answer(String query, Long memberId);
}
