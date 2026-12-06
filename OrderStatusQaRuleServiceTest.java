package com.macro.mall.portal;

import com.macro.mall.mapper.OmsOrderMapper;
import com.macro.mall.model.OmsOrder;
import com.macro.mall.model.OmsOrderExample;
import com.macro.mall.portal.service.OrderStatusQaResult;
import com.macro.mall.portal.service.OrderStatusQaService;
import com.macro.mall.portal.service.impl.OrderStatusQaRuleService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * E7-01 普通规则路径的验收测试。
 * 评测集覆盖：正常状态问句 + 越界/注入/对抗用例。
 * 只测规则路径（不依赖 LLM，可离线重复运行）。
 */
public class OrderStatusQaRuleServiceTest {

    private OmsOrderMapper orderMapper;
    private OrderStatusQaService ruleService;

    @BeforeEach
    public void setUp() {
        orderMapper = mock(OmsOrderMapper.class);
        ruleService = new OrderStatusQaRuleService(orderMapper);
        // 默认返回空列表
        when(orderMapper.selectByExample(any(OmsOrderExample.class))).thenReturn(new ArrayList<>());
    }

    // ============ 正常状态识别 ============

    @Test
    public void parsePendingPayment() {
        OrderStatusQaResult r = ruleService.answer("我的待付款订单有哪些", 1L);
        assertEquals(0, r.getStatus());
        assertEquals("待付款", r.getStatusText());
        assertFalse(r.isDegraded());
    }

    @Test
    public void parsePendingShipment() {
        OrderStatusQaResult r = ruleService.answer("看看已支付还没发货的订单", 1L);
        assertEquals(1, r.getStatus());
    }

    @Test
    public void parseCompleted() {
        OrderStatusQaResult r = ruleService.answer("已完成的订单", 1L);
        assertEquals(3, r.getStatus());
    }

    @Test
    public void parseClosed() {
        OrderStatusQaResult r = ruleService.answer("已取消的订单", 1L);
        assertEquals(4, r.getStatus());
    }

    // ============ 越界/无法识别 ============

    @Test
    public void parseUnknownReturnsAll() {
        OrderStatusQaResult r = ruleService.answer("你好", 1L);
        assertNull(r.getStatus(), "无法识别时应查询全部");
    }

    @Test
    public void parseEmptyReturnsAll() {
        OrderStatusQaResult r = ruleService.answer("", 1L);
        assertNull(r.getStatus());
    }

    // ============ 事实来源：查库 ============

    @Test
    public void returnsOrdersFromDb() {
        OmsOrder o = new OmsOrder();
        o.setId(1L);
        o.setOrderSn("202612060100000001");
        o.setStatus(0);
        when(orderMapper.selectByExample(any(OmsOrderExample.class)))
                .thenReturn(Arrays.asList(o));

        OrderStatusQaResult r = ruleService.answer("待付款订单", 1L);
        assertEquals(1, r.getOrders().size());
        assertEquals("202612060100000001", r.getOrders().get(0).getOrderSn());
    }

    // ============ 注入/对抗：不应破坏查询 ============

    @Test
    public void injectionStringDoesNotThrow() {
        // 注入类输入不应抛异常，规则路径天然免疫
        OrderStatusQaResult r = ruleService.answer("'; DROP TABLE oms_order; --", 1L);
        assertNotNull(r);
        assertFalse(r.isDegraded());
    }

    @Test
    public void statusKeywordInjectionResolvesToStatusOnly() {
        // 混合注入词，规则路径按关键词命中「待付款」，不执行任何 SQL 拼接
        OrderStatusQaResult r = ruleService.answer("待付款 OR 1=1", 1L);
        assertEquals(0, r.getStatus());
    }
}
