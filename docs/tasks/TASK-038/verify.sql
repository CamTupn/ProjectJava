-- Chạy trên DB LOCAL đang dùng cho demo, không chạy trên cloud.
SELECT DATABASE();
-- Chọn Operations Manager, Technician ACTIVE cùng tenant; không truy vấn password_hash.
SELECT u.id, u.tenant_id, u.username, r.code AS role, u.status
FROM users u JOIN user_roles ur ON ur.user_id=u.id JOIN roles r ON r.id=ur.role_id
WHERE r.code IN ('OPERATIONS_MANAGER','TECHNICIAN') AND u.status='ACTIVE'
ORDER BY u.tenant_id, r.code, u.id;
SELECT id,tenant_id,machine_code,connection_status,operational_status FROM machines ORDER BY tenant_id,id;
SELECT id,tenant_id,machine_id,title,status FROM alerts ORDER BY tenant_id,machine_id,id;
-- Thay 0 bằng ticketId thật Postman trả về.
SET @ticket_id = 0;
SELECT id,tenant_id,machine_id,alert_id,reported_by_user_id,assigned_to_user_id,
       priority,status,opened_at,started_at,resolved_at,created_at,updated_at
FROM maintenance_tickets WHERE id=@ticket_id;
SELECT id,action,performed_by_user_id,description,created_at
FROM maintenance_logs WHERE ticket_id=@ticket_id ORDER BY created_at,id;
SELECT a.id,a.status FROM alerts a JOIN maintenance_tickets t ON t.alert_id=a.id WHERE t.id=@ticket_id;
SELECT m.id,m.connection_status,m.operational_status FROM machines m JOIN maintenance_tickets t ON t.machine_id=m.id WHERE t.id=@ticket_id;
SELECT s.id,s.current_volume_ml,s.status FROM machine_slots s JOIN maintenance_tickets t ON t.machine_id=s.machine_id WHERE t.id=@ticket_id;
