# TASK-039A: Dashboard & Reporting REST API

## 1. Mục tiêu & Phạm vi
- Cung cấp REST API số liệu thật từ MySQL cho **Dashboard** (8 endpoints) và **Reporting** (5 endpoints) theo thời gian, máy, thương hiệu (tenant).
- Toàn bộ truy vấn tổng hợp sử dụng native SQL aggregation độc lập theo từng bảng, lọc `tenant_id` ngay tại tầng SQL, không `findAll()`, không N+1, không cross-join nhân bản số tiền/số lượng.
- Không tạo `@Entity` trùng cho `maintenance_tickets` (chờ TASK-038); truy vấn trực tiếp bảng `maintenance_tickets` theo `database/schema.sql`.

## 2. Quy ước thời gian & Công thức
- **Timezone lưu DB**: UTC (`spring.jpa.properties.hibernate.jdbc.time_zone=UTC`).
- **Timezone nghiệp vụ**: `Asia/Ho_Chi_Minh` (`UTC+7`).
- **Khoảng lọc nửa mở**: `[from 00:00:00 +07:00, (to + 1 ngày) 00:00:00 +07:00)` quy đổi sang UTC khi query MySQL.
- **Validation**:
  - `from` và `to` phải đi cùng nhau (nếu chỉ truyền 1 trong 2 -> `400 Bad Request`).
  - `from <= to`, khoảng tối đa `366` ngày.
  - `groupBy`: `DAY` | `MONTH` (mặc định `DAY`).
  - `page >= 0`, `1 <= size <= 100`.
  - Dashboard mặc định lấy ngày hôm nay theo `Asia/Ho_Chi_Minh`; Reports mặc định lấy 30 ngày gần nhất (`[today - 29, today]`).
- **Bucket**: `items` trả về các bucket có dữ liệu theo thứ tự thời gian (`[]` nếu không có dữ liệu).
- **Doanh thu (`Revenue`)**:
  - Tổng giá trị thanh toán `payments.status = 'SUCCESS'` lọc theo `payments.paid_at`, JOIN `orders` để scope `tenant_id` / `machine_id`.
  - Dùng `BigDecimal`, nhóm theo `currency`, không dùng `SUM(DISTINCT amount)`.
  - Đơn `REVIEW`/`FAILED` có payment `SUCCESS` vẫn được tính vào gross successful payments; `REFUNDED` hiển thị riêng (`refundedPaymentCount`, `refundedPaymentAmount`), không trừ vào gross.
- **Dispensing**:
  - Lọc theo `dispense_commands.created_at`.
  - `processing = PENDING + SENT + ACKNOWLEDGED`; `UNCERTAIN` tách riêng, không gộp vào `FAILED`.
  - `successRate = SUCCESS * 100 / (SUCCESS + FAILED)` (đơn vị `PERCENT`, làm tròn 2 chữ số thập phân; trả `0.00` nếu mẫu số = 0).
- **Inventory**:
  - Phân loại loại trừ nhau trên các slot đã gắn `product_id` và `status NOT IN ('DISABLED', 'ERROR')`:
    - `emptySlots`: `current_volume_ml = 0`
    - `lowStockSlots`: `current_volume_ml > 0 AND current_volume_ml <= low_stock_threshold_ml`
    - `healthySlots`: `current_volume_ml > low_stock_threshold_ml`
  - `unassignedOrInactiveSlots`: `product_id IS NULL OR status IN ('DISABLED', 'ERROR')`.

## 3. Phân quyền (RBAC)
| Role | Scope | Dashboard | Reports |
|---|---|---|---|
| `PLATFORM_SUPER_ADMIN` | Global (có thể lọc `tenantId`, `machineId`) | Tất cả 8 nhóm | `/revenue`, `/orders`, `/dispense`, `/machines`, `/tenants` |
| `BRAND_ADMIN` | Chỉ tenant của mình | Tất cả 8 nhóm | `/revenue`, `/orders`, `/dispense`, `/machines` (`403` cho `/tenants`) |
| `OPERATIONS_MANAGER` | Chỉ tenant của mình | Trừ `revenue` (`revenue = null` trong `/overview`, `403` cho `/dashboard/revenue`) | `/orders`, `/dispense`, `/machines` (ẩn cột tài chính, `403` cho `/revenue`, `/tenants`) |
| `TECHNICIAN` | Chỉ phiếu bảo trì gán cho chính mình | Chỉ `/maintenance` và `/overview` (chỉ trả nhóm `maintenance` với `scope = OWN_ASSIGNED`) | `403` tất cả |
| `INVENTORY_STAFF` | Chỉ tenant của mình | Chỉ `/inventory` và `/overview` (chỉ trả nhóm `inventory`) | `403` tất cả |

## 4. Danh sách Endpoint (Envelope `ApiResponse<T>`)
### Dashboard
- `GET /api/v1/dashboard/overview?tenantId=&machineId=&from=&to=`
- `GET /api/v1/dashboard/machines?tenantId=&machineId=`
- `GET /api/v1/dashboard/orders?tenantId=&machineId=&from=&to=`
- `GET /api/v1/dashboard/revenue?tenantId=&machineId=&from=&to=`
- `GET /api/v1/dashboard/dispense?tenantId=&machineId=&from=&to=`
- `GET /api/v1/dashboard/inventory?tenantId=&machineId=`
- `GET /api/v1/dashboard/alerts?tenantId=&machineId=`
- `GET /api/v1/dashboard/maintenance?tenantId=&machineId=`

### Reports
- `GET /api/v1/reports/revenue?from=&to=&groupBy=DAY|MONTH&machineId=&tenantId=`
- `GET /api/v1/reports/orders?from=&to=&groupBy=DAY|MONTH&machineId=&tenantId=`
- `GET /api/v1/reports/dispense?from=&to=&groupBy=DAY|MONTH&machineId=&tenantId=`
- `GET /api/v1/reports/machines?from=&to=&machineId=&tenantId=&page=0&size=20&sortBy=id&sortDir=ASC`
- `GET /api/v1/reports/tenants?from=&to=&tenantId=&page=0&size=20`

## 5. SQL đối chiếu mẫu (thay `<tenant_id>`, `<start_utc>`, `<end_utc>`)
```sql
-- 1. Thanh toán thành công theo currency
SELECT p.currency, COUNT(*) AS payment_count, COALESCE(SUM(p.amount), 0) AS total_amount
FROM payments p
JOIN orders o ON o.id = p.order_id
WHERE p.status = 'SUCCESS'
  AND o.tenant_id = <tenant_id>
  AND p.paid_at >= '<start_utc>'
  AND p.paid_at < '<end_utc>'
GROUP BY p.currency;

-- 2. Đơn hàng theo trạng thái
SELECT status, COUNT(*)
FROM orders
WHERE tenant_id = <tenant_id>
  AND created_at >= '<start_utc>'
  AND created_at < '<end_utc>'
GROUP BY status;

-- 3. Trạng thái kết nối & vận hành máy
SELECT connection_status, operational_status, COUNT(*)
FROM machines
WHERE tenant_id = <tenant_id>
GROUP BY connection_status, operational_status;

-- 4. Dispensing
SELECT dc.status, COUNT(*)
FROM dispense_commands dc
JOIN machines m ON m.id = dc.machine_id
WHERE m.tenant_id = <tenant_id>
  AND dc.created_at >= '<start_utc>'
  AND dc.created_at < '<end_utc>'
GROUP BY dc.status;
```

## 6. Giới hạn còn tồn tại
- Chưa có integration test chạy trực tiếp với MySQL/MariaDB server trong môi trường archive không có DB test sẵn; toàn bộ logic query, scope, công thức, và security đã được kiểm thử qua unit test và MockMvc security test.
- Sau khi TASK-038 merge vào `main`, cần rà soát lại mapping enum trạng thái `maintenance_tickets` nếu TASK-038 có thay đổi so với `database/schema.sql`.
