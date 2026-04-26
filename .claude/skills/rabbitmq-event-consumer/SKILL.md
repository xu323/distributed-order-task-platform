---
name: rabbitmq-event-consumer
description: 在本專案需要新增/修改 RabbitMQ exchange、queue、binding、consumer 與 DLQ/retry 行為時使用。
---

# RabbitMQ Consumer 技能

## 何時使用
- 新增事件類型（`payment.refunded` 等）。
- 修改 retry / DLQ 行為。
- consumer 顯示 ack/nack 邏輯異常。

## 工作步驟
1. 在 `RabbitMqConfig` 增加 queue + binding + DLX 設定。
2. `application.yml` 中 `app.rabbit.queues.<key>` / `routing-keys.<key>` 同步補上。
3. `OrderEventConsumer` 加 `@RabbitListener`，使用 manual ack。
4. 失敗時 `channel.basicNack(tag, false, false)` 進 DLX；不要 `requeue=true`，避免無限循環。
5. 更新 `docs/messaging-design.md` 表格。

## 品質標準
- 永遠 manual ack，不要靠 spring-retry 自動處理。
- DLX 設定：每條 queue 都要 `x-dead-letter-exchange` + `x-dead-letter-routing-key`。
- Listener 內**捕捉所有 Exception**，避免 unchecked 流出去導致 channel 中斷。

## 禁止事項
- 不要在 listener 中做大量同步 IO（call HTTP / DB transaction），請丟給 ThreadPool。
- 不要直接呼叫 `rabbitTemplate.send` 跳過 routing 設計。

## 輸出格式
- 修改 config 時請列出整段 `Queue` / `Binding` Bean 給 reviewer 確認。
- 如果新增 queue，務必同步 `RabbitMqConfig.QK_*` 常數。
