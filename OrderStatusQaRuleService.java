package com.macro.mall.portal.service.impl;

import com.macro.mall.mapper.OmsOrderMapper;
import com.macro.mall.model.OmsOrder;
import com.macro.mall.model.OmsOrderExample;
import com.macro.mall.portal.service.OrderStatusQaResult;
import com.macro.mall.portal.service.OrderStatusQaService;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * E7-01 普通规则路径：用关键词规则从问句提取状态码，再查库返回事实。
 * 不依赖任何 LLM，作为可靠替代路径（降级后系统仍能提供的能力）。
 */
@Service("orderStatusQaRuleService")
public class OrderStatusQaRuleService implements OrderStatusQaService {

    private final OmsOrderMapper orderMapper;

    public OrderStatusQaRuleService(OmsOrderMapper orderMapper) {
        this.orderMapper = orderMapper;
    }

    @Override
    public OrderStatusQaResult answer(String query, Long memberId) {
        long start = System.currentTimeMillis();
        OrderStatusQaResult result = new OrderStatusQaResult();

        Integer status = parseStatus(query);
        result.setStatus(status);
        result.setStatusText(statusText(status));

        OmsOrderExample example = new OmsOrderExample();
        OmsOrderExample.Criteria criteria = example.createCriteria().andMemberIdEqualTo(memberId);
        if (status != null) {
            criteria.andStatusEqualTo(status);
        }
        List<OmsOrder> orders = orderMapper.selectByExample(example);
        result.setOrders(orders);

        result.setAnswer(buildAnswer(status, orders));
        result.setElapsedMs(System.currentTimeMillis() - start);
        result.setDegraded(false);
        return result;
    }

    /** 从问句提取状态码；无法识别返回 null（表示查询全部） */
    private Integer parseStatus(String query) {
        if (query == null) return null;
        String q = query;
        if (q.contains("待付款") || q.contains("未付款") || q.contains("待支付") || q.contains("未支付")) return 0;
        if (q.contains("待发货") || q.contains("已付款") || q.contains("已支付") || q.contains("待收货")) return 1;
        if (q.contains("已发货") || q.contains("运输中") || q.contains("配送中") || q.contains("物流")) return 2;
        if (q.contains("已完成") || q.contains("完成") || q.contains("已收货") || q.contains("交易成功")) return 3;
        if (q.contains("已关闭") || q.contains("取消") || q.contains("已取消") || q.contains("关闭")) return 4;
        return null;
    }

    private String statusText(Integer status) {
        if (status == null) return "全部订单";
        switch (status) {
            case 0: return "待付款";
            case 1: return "待发货";
            case 2: return "已发货";
            case 3: return "已完成";
            case 4: return "已关闭";
            default: return "未知状态";
        }
    }

    private String buildAnswer(Integer status, List<OmsOrder> orders) {
        if (orders == null || orders.isEmpty()) {
            return status == null ? "您暂无订单" : "您暂无" + statusText(status) + "的订单";
        }
        return "共 " + orders.size() + " 笔" + (status == null ? "" : statusText(status)) + "订单";
    }
}
