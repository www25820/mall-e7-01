package com.macro.mall.portal.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.macro.mall.mapper.OmsOrderMapper;
import com.macro.mall.model.OmsOrder;
import com.macro.mall.model.OmsOrderExample;
import com.macro.mall.portal.service.OrderStatusQaResult;
import com.macro.mall.portal.service.OrderStatusQaService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * E7-01 LLM 路径：用 DeepSeek（OpenAI 兼容接口）理解自然语言问句，抽取状态码，再查库返回事实。
 * <p>
 * 关键设计：模型只负责「理解问句 → 输出状态码」，订单事实一律由数据库查询给出，
 * 不让模型直接编造订单数据（职责分离：Java 管事实/计算/权限，模型管自然语言理解）。
 * <p>
 * 降级策略：模型未配置（无 key）、调用超时、返回异常时，自动降级到规则路径 {@link OrderStatusQaRuleService}。
 */
@Service("orderStatusQaLlmService")
public class OrderStatusQaLlmService implements OrderStatusQaService {

    private static final Logger LOGGER = LoggerFactory.getLogger(OrderStatusQaLlmService.class);
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final OmsOrderMapper orderMapper;
    private final OrderStatusQaRuleService ruleService;

    @Value("${e7.deepseek.api-key:}")
    private String apiKey;
    @Value("${e7.deepseek.base-url:https://api.deepseek.com}")
    private String baseUrl;
    @Value("${e7.deepseek.model:deepseek-chat}")
    private String model;
    @Value("${e7.deepseek.timeout-ms:8000}")
    private long timeoutMs;

    public OrderStatusQaLlmService(OmsOrderMapper orderMapper, OrderStatusQaRuleService ruleService) {
        this.orderMapper = orderMapper;
        this.ruleService = ruleService;
    }

    @Override
    public OrderStatusQaResult answer(String query, Long memberId) {
        long start = System.currentTimeMillis();

        // 模型未配置 key：直接降级到规则路径
        if (apiKey == null || apiKey.isBlank()) {
            OrderStatusQaResult r = ruleService.answer(query, memberId);
            r.setDegraded(true);
            r.setFailureReason("未配置 DeepSeek API Key，降级到规则路径");
            return r;
        }

        try {
            Integer status = callLlm(query);
            return buildFromStatus(status, query, memberId, start);
        } catch (Exception e) {
            LOGGER.warn("LLM 调用失败，降级到规则路径: {}", e.getMessage());
            OrderStatusQaResult r = ruleService.answer(query, memberId);
            r.setDegraded(true);
            r.setFailureReason("LLM 调用失败(" + e.getClass().getSimpleName() + ")，降级到规则路径");
            return r;
        }
    }

    /** 调用 DeepSeek，要求模型只返回状态码数字或 -1 */
    private Integer callLlm(String query) throws Exception {
        String systemPrompt = "你是订单查询助手。请从用户问句中提取订单状态码，只输出一个数字，不要解释。"
                + "映射：0=待付款/未付款,1=待发货/已付款,2=已发货/物流中,3=已完成/已收货,4=已关闭/取消,"
                + "-1=无法判断(查询全部)。";

        Map<String, Object> body = Map.of(
                "model", model,
                "messages", List.of(
                        Map.of("role", "system", "content", systemPrompt),
                        Map.of("role", "user", "content", query)
                ),
                "temperature", 0.0,
                "max_tokens", 16
        );

        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(timeoutMs))
                .build();
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/v1/chat/completions"))
                .timeout(Duration.ofMillis(timeoutMs))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + apiKey)
                .POST(HttpRequest.BodyPublishers.ofString(MAPPER.writeValueAsString(body)))
                .build();

        HttpResponse<String> resp = client.send(request, HttpResponse.BodyHandlers.ofString());
        if (resp.statusCode() != 200) {
            throw new RuntimeException("HTTP " + resp.statusCode() + ": " + resp.body());
        }

        JsonNode root = MAPPER.readTree(resp.body());
        String content = root.path("choices").get(0).path("message").path("content").asText().trim();
        // 提取数字
        String digits = content.replaceAll("[^0-9-]", "");
        int code = Integer.parseInt(digits.isEmpty() ? "-1" : digits);
        return code == -1 ? null : code;
    }

    private OrderStatusQaResult buildFromStatus(Integer status, String query, Long memberId, long start) {
        OrderStatusQaResult result = new OrderStatusQaResult();
        result.setStatus(status);
        result.setStatusText(status == null ? "全部订单" : statusText(status));

        OmsOrderExample example = new OmsOrderExample();
        OmsOrderExample.Criteria criteria = example.createCriteria().andMemberIdEqualTo(memberId);
        if (status != null) {
            criteria.andStatusEqualTo(status);
        }
        List<OmsOrder> orders = orderMapper.selectByExample(example);
        result.setOrders(orders);

        int cnt = orders == null ? 0 : orders.size();
        result.setAnswer(status == null
                ? "您有 " + cnt + " 笔订单"
                : "您有 " + cnt + " 笔" + statusText(status) + "订单");
        result.setElapsedMs(System.currentTimeMillis() - start);
        result.setDegraded(false);
        return result;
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
}
