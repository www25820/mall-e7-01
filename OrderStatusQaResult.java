package com.macro.mall.portal.service;

import com.macro.mall.model.OmsOrder;

import java.util.List;

/**
 * E7-01 订单状态问答的结构化结果。
 * 普通路径与 LLM 路径都返回本类型，便于同一验收输入下对比结构化结果、耗时与失败处理。
 */
public class OrderStatusQaResult {
    /** 识别出的订单状态码（0待付款/1待发货/2已发货/3已完成/4已关闭；null 表示未识别或查询全部） */
    private Integer status;
    /** 状态中文文本 */
    private String statusText;
    /** 查到的订单（事实来源） */
    private List<OmsOrder> orders;
    /** 生成的自然语言回答 */
    private String answer;
    /** 本次处理耗时（毫秒） */
    private long elapsedMs;
    /** 是否发生降级（模型不可用/超时/未配置时 true） */
    private boolean degraded;
    /** 失败或降级原因 */
    private String failureReason;

    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }
    public String getStatusText() { return statusText; }
    public void setStatusText(String statusText) { this.statusText = statusText; }
    public List<OmsOrder> getOrders() { return orders; }
    public void setOrders(List<OmsOrder> orders) { this.orders = orders; }
    public String getAnswer() { return answer; }
    public void setAnswer(String answer) { this.answer = answer; }
    public long getElapsedMs() { return elapsedMs; }
    public void setElapsedMs(long elapsedMs) { this.elapsedMs = elapsedMs; }
    public boolean isDegraded() { return degraded; }
    public void setDegraded(boolean degraded) { this.degraded = degraded; }
    public String getFailureReason() { return failureReason; }
    public void setFailureReason(String failureReason) { this.failureReason = failureReason; }
}
