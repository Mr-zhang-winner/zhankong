-- XKD protocol table incremental upgrade script (2026-06-09)
-- Run once only on databases created from older install scripts.

-- Parameter change log query indexes.
ALTER TABLE t_param_change_log
  ADD KEY idx_param_id (param_id),
  ADD KEY idx_param_code (param_code),
  ADD KEY idx_change_time (change_time);

-- Device config station and UDP endpoint indexes.
ALTER TABLE t_device_config
  ADD KEY idx_station_id (station_id),
  ADD KEY idx_device_endpoint (ip_address, udp_port);

-- Station altitude, used by pointing/orbit related calculations.
ALTER TABLE t_station_config
  ADD COLUMN altitude DECIMAL(10,3) DEFAULT NULL COMMENT '站址海拔，单位：米' AFTER latitude;

-- Device status remains a history table. Latest status uses Redis first,
-- then falls back to the newest row by device_id + report_time.
ALTER TABLE t_device_status
  ADD COLUMN protocol_log_id BIGINT DEFAULT NULL COMMENT '来源协议日志ID，用于反查原始协议帧' AFTER status_id,
  ADD KEY idx_protocol_log_id (protocol_log_id),
  ADD KEY idx_collect_time (collect_time),
  ADD KEY idx_device_report_time (device_id, report_time);

-- Alarm source protocol log.
ALTER TABLE t_alarm_log
  ADD COLUMN protocol_log_id BIGINT DEFAULT NULL COMMENT '来源协议日志ID，用于反查原始协议帧' AFTER alarm_id,
  ADD KEY idx_protocol_log_id (protocol_log_id),
  ADD KEY idx_handle_occur_time (handle_status, occur_time);

-- Protocol log common indexes. Current antenna communication is UDP only,
-- so transport_type is intentionally not added yet.
ALTER TABLE t_antenna_protocol_log
  MODIFY COLUMN payload_json TEXT COMMENT '解析后的完整内容JSON；前端列表展示摘要，完整内容放详情，不建议等值检索',
  ADD KEY idx_device_time (device_code, create_time),
  ADD KEY idx_cmd_time (cmd_code, create_time);

-- Control log links to the original SEND protocol log. ACK still matches the
-- latest WAITING command by device_code + cmd_code, and timeout task closes stale rows.
ALTER TABLE t_device_control_log
  ADD COLUMN send_protocol_log_id BIGINT DEFAULT NULL COMMENT '发送来源协议日志ID' AFTER device_code,
  ADD KEY idx_send_protocol_log_id (send_protocol_log_id),
  ADD KEY idx_cmd_status_time (cmd_code, send_status, send_time),
  ADD KEY idx_ack_match (device_code, command_key, send_status, send_time);
