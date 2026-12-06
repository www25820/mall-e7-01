# E7-01 我的订单查询与状态问答（AI 功能接入与验收）

学号 20244350112（姓名已做隐私化处理）

## 作品文件

| 文件 | 说明 |
|---|---|
| `E7-一页说明-20244350112.md` | 一页说明（讲清楚/有依据/验证过） |
| `E7-发言稿-20244350112.md` | 2 分钟录屏发言稿 |
| `OrderStatusQaService.java` / `OrderStatusQaResult.java` | 接口 + 结构化结果 |
| `OrderStatusQaRuleService.java` | 普通规则路径 |
| `OrderStatusQaLlmService.java` | LLM 路径（DeepSeek，可降级） |
| `OrderStatusQaRuleServiceTest.java` | 规则路径测试（9 用例） |
| `OrderStatusQaLlmServiceDegradationTest.java` | 降级测试（2 用例） |
| `OrderStatusQaComparisonRunner.java` | 对比采集器（真实 DB） |
| `evidence/*.log` | 三份运行日志 |
| `run_e7-01.bat` | 一键运行脚本 |

## 证据链接

- 规则路径测试：`evidence/1_rule_test.log`（9 通过）
- 降级测试：`evidence/2_degradation_test.log`（2 通过）
- 对比结果：`evidence/3_comparison.log`（真实 DB，59 订单）

## 摘要

订单状态问答：普通规则路径 + LLM 路径（DeepSeek），模型只提取状态码、订单事实一律查库。
模型不可用时降级到规则路径。真实 LLM 调用未执行（未填 key），不声称模型达标。
