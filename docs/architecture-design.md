# Thiết kế kiến trúc

> Mốc tài liệu: source sau merge `85d0d67`, ngày 12/12/2026. Thanh toán hiện là mô phỏng; chưa xác nhận deploy ứng dụng cloud. Các kết quả kiểm thử là kết quả do nhóm cung cấp trước khi dọn source.

## 1. Kiến trúc tổng thể
```mermaid
flowchart LR
 A[Web quản trị] -->|REST JWT| B[Spring Boot]
 K[Kiosk] -->|REST order token| B
 B <-->|JPA JDBC| D[(MySQL 21 bảng)]
 B <-->|MQTT| M[Mosquitto]
 M <-->|MQTT| I[JavaFX Simulator]
 I <--> S[(SQLite)]
```

## 2. Phân lớp backend
Controller tiếp nhận request/validation/role; service quyết định nghiệp vụ và transaction; repository truy cập dữ liệu; entity ánh xạ schema; DTO và mapper tạo hợp đồng API; `contract` tách sự kiện/port giữa module; `mqtt` xử lý thông điệp; scheduler giám sát và phục hồi tiến trình.

## 3. Frontend
`App.tsx` điều hướng theo role; `auth` quản lý phiên; `layouts` và `components` cung cấp UI dùng chung; `services` gọi API; `pages` chia admin, tenant-admin, staff, kiosk; `i18n` hỗ trợ ngôn ngữ. Kiosk dùng LiveKioskPage với các wrapper route.

## 4. Luồng dữ liệu
```mermaid
sequenceDiagram
 participant K as Kiosk
 participant B as Backend
 participant D as MySQL
 participant M as MQTT
 participant I as Simulator
 K->>B: Tạo đơn và thanh toán demo
 B->>D: Ghi nhận đơn/payment
 B->>M: Command UUID
 M->>I: Command
 I->>M: ACK và RESULT
 M->>B: Kết quả
 B->>D: Execution / inventory / order
 K->>B: Poll trạng thái
 B-->>K: Kết quả hoặc cần hỗ trợ
```

## 5. Ranh giới và trade-off
Simulator không ghi MySQL trực tiếp. Telemetry là bằng chứng đo, không mặc nhiên ghi đè ledger. MQTT QoS 1 có thể trùng message; UUID và trạng thái bền vững hạn chế xịt lặp. Cloud DB có độ trễ; tách kết nối event khỏi status giúp tránh backlog. Không chạy nhiều backend dispatch cùng máy khi chưa có thiết kế điều phối phù hợp. Work inbox polling 60 giây giảm phức tạp nhưng không realtime tức thì.


## 6. C4 — System Context
```mermaid
flowchart TB
 Guest[Khách kiosk] --> SS[ScentStation]
 Platform[Platform Super Admin] --> SS
 Brand[Brand Admin] --> SS
 Ops[Operations Manager] --> SS
 Tech[Technician] --> SS
 Inv[Inventory Staff] --> SS
 SS <-->|MQTT| Device[Thiết bị mô phỏng]
 SS <-->|JDBC| DB[(MySQL)]
```

## 7. Architecture Decision Records

| ADR | Quyết định | Lý do | Đánh đổi và kiểm soát |
|---|---|---|---|
| ADR-01 | Backend Spring Boot phân lớp | Dễ tổ chức nghiệp vụ và transaction | Phụ thuộc chung một tiến trình; giữ contract giữa module |
| ADR-02 | SPA nhiều role | Dùng chung component, dịch vụ API | Route guard không thay RBAC server |
| ADR-03 | MySQL quan hệ 21 bảng | FK, transaction, audit | Migration phải kiểm soát cả local và cloud |
| ADR-04 | MQTT tách khỏi REST | Thiết bị bất đồng bộ | Mất kết nối và trùng message; dùng UUID và evidence |
| ADR-05 | SQLite tại simulator | Giữ bằng chứng khi offline | Không tự đồng bộ ghi đè ledger |
| ADR-06 | Hai DB vận hành độc lập | Local dev và cloud deployment | Không dùng chung dữ liệu mặc định; cấu hình rõ profile |
| ADR-07 | Testcontainers | Test MySQL thật không cần schema test thường trực | Cần Docker; khởi tạo chậm hơn unit test |
| ADR-08 | DISABLED + audit cho refill | Không thêm enum DB chỉ để khóa nạp | Phân biệt khóa refill với vô hiệu hóa thông thường |
| ADR-09 | Payment mock tách biệt | Demo không chuyển tiền | Không coi trạng thái REFUNDED là tiền thật về ngân hàng |
| ADR-10 | Work inbox truy vấn định kỳ | Không cần hạ tầng push | Có độ trễ cập nhật; refresh khi cần |

## 8. Deployment view
```mermaid
flowchart LR
 subgraph Local
 F[Vite 5173] --> B[Spring Boot 8080]
 B --> L[(MySQL scentstation 3306)]
 B <--> M[Mosquitto 1883]
 M <--> I[Simulator + SQLite]
 end
 subgraph Cloud_DB_Demo
 BC[Backend profile cloud,demo] --> C[(Cloud MySQL main)]
 end
 subgraph Regression
 T[JUnit] --> TC[(MySQL 8.4 container port động)]
 end
```
Local và cloud demo là các lựa chọn chạy backend, không phải yêu cầu chạy đồng thời. Kiến trúc production mục tiêu cần reverse proxy HTTPS, broker TLS, quản lý secret, backup và kiểm soát một dispatcher; chưa có bằng chứng đã triển khai toàn bộ.

## 9. Failure domains
| Hỏng thành phần | Tác động | Phản ứng |
|---|---|---|
| Frontend | Không thao tác UI | Khôi phục UI, đọc lại trạng thái server; không replay POST mù |
| MySQL | Không xác nhận ghi nghiệp vụ | Không giả định thành công; kiểm tra lịch sử sau phục hồi |
| MQTT | Không giao tiếp thiết bị | Heartbeat timeout; khóa bán theo điều kiện backend |
| Simulator | Không nhận/kết thúc command | Tra bằng chứng SQLite khi phục hồi |
| Payment callback | Trạng thái tài chính chưa rõ | Đối soát riêng, không tạo phiếu kỹ thuật vô cớ |

## 10. Quality attributes
Mục tiêu thiết kế: toàn vẹn dữ liệu, cô lập tenant, khả năng truy vết và phục hồi an toàn quan trọng hơn việc mở bán bằng mọi giá. Chưa có benchmark tải hoặc SLA đo được. Kiểm thử concurrency và MQTT là bằng chứng chức năng, không thay thế đo throughput/latency production.
