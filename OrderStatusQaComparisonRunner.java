package com.macro.mall.portal;

import com.macro.mall.mapper.OmsOrderMapper;
import com.macro.mall.portal.service.OrderStatusQaResult;
import com.macro.mall.portal.service.OrderStatusQaService;
import com.macro.mall.portal.service.impl.OrderStatusQaLlmService;
import com.macro.mall.portal.service.impl.OrderStatusQaRuleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

/**
 * E7-01 同一验收输入对比普通/LLM 路径。
 * 用 SpringBootTest 连真实 MySQL，跑一组评测问句，对比两路径的结构化结果、耗时、失败处理。
 * <p>
 * 运行：需要真实 MySQL（mall 库）+ 可选 DEEPSEEK_API_KEY 环境变量。
 * 无 key 时 LLM 路径降级到规则路径，对比中会记录 degraded=true。
 * 这不是单测（不断言通过/失败），是「保留原始结果」的证据采集器。
 */
@SpringBootTest
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:mysql://localhost:3306/mall?useUnicode=true&characterEncoding=utf-8&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true",
        "spring.datasource.username=root",
        "spring.datasource.password=caoqiong1"
})
public class OrderStatusQaComparisonRunner {

    @Autowired
    @Qualifier("orderStatusQaRuleService")
    private OrderStatusQaService ruleService;

    @Autowired
    @Qualifier("orderStatusQaLlmService")
    private OrderStatusQaLlmService llmService;

    @Autowired
    private OmsOrderMapper orderMapper;

    // 通过一个被 @Test 标注的方法触发，便于 mvn test 运行
    @org.junit.jupiter.api.Test
    public void runComparison() {
        // 找第一个会员 id（保证有订单数据）
        Long memberId = findFirstMemberId();
        System.out.println("==== E7-01 对比验收 ==== memberId=" + memberId);

        String[] queries = {
                "我的待付款订单有哪些",
                "看看已支付还没发货的订单",
                "已完成的订单",
                "已取消的订单",
                "你好",                                   // 无法识别
                "'; DROP TABLE oms_order; --",           // 注入
                "待付款 OR 1=1"                          // 对抗
        };

        for (String q : queries) {
            System.out.println("\n--- 问句: " + q + " ---");

            OrderStatusQaResult rule = ruleService.answer(q, memberId);
            print("普通", rule);

            OrderStatusQaResult llm = llmService.answer(q, memberId);
            print("LLM", llm);
        }
    }

    private void print(String tag, OrderStatusQaResult r) {
        System.out.printf("  [%s] status=%s(%s) orders=%d elapsed=%dms degraded=%s reason=%s answer=%s%n",
                tag,
                r.getStatus(), r.getStatusText(),
                r.getOrders() == null ? 0 : r.getOrders().size(),
                r.getElapsedMs(),
                r.isDegraded(),
                r.getFailureReason() == null ? "-" : r.getFailureReason(),
                r.getAnswer());
    }

    private Long findFirstMemberId() {
        // 简单取第一个有订单的会员（通过 orderMapper 查询，若为空则返回 1）
        try {
            var example = new com.macro.mall.model.OmsOrderExample();
            example.setOrderByClause("member_id asc");
            var list = orderMapper.selectByExample(example);
            if (list != null && !list.isEmpty()) {
                return list.get(0).getMemberId();
            }
        } catch (Exception ignored) {
        }
        return 1L;
    }
}
