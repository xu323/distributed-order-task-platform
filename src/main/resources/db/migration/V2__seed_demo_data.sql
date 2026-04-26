-- =====================================================================
-- 範例 seed data：方便初次啟動就能看到 monitoring API 有資料。
-- =====================================================================

INSERT INTO event_inbox (event_id, event_type, order_id, routing_key, status, received_at)
VALUES
('seed-event-1', 'ORDER_CREATED', 'seed-order-1', 'order.created', 'PROCESSED', NOW(6)),
('seed-event-2', 'ORDER_PAID',    'seed-order-1', 'order.paid',    'PROCESSED', NOW(6)),
('seed-event-3', 'ORDER_CREATED', 'seed-order-2', 'order.created', 'DUPLICATED', NOW(6));

INSERT INTO task_jobs (task_id, task_type, status, event_id, order_id, attempt_count, max_attempts, created_at)
VALUES
('seed-task-1', 'SEND_ORDER_CREATED_NOTIFICATION', 'SUCCESS', 'seed-event-1', 'seed-order-1', 1, 3, NOW(6)),
('seed-task-2', 'SEND_PAYMENT_SUCCESS_NOTIFICATION', 'SUCCESS', 'seed-event-2', 'seed-order-1', 1, 3, NOW(6));

INSERT INTO notifications (notification_id, task_id, order_id, channel, status, recipient, subject, content, attempt_count, created_at)
VALUES
('seed-notif-1', 'seed-task-1', 'seed-order-1', 'EMAIL', 'SENT', 'demo@example.com', '訂單成立', '感謝您下單', 1, NOW(6));
