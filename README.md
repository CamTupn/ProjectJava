# ScentStation — IoT Fragrance Kiosk

![Java](https://img.shields.io/badge/Java-21-orange) ![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.1.2-brightgreen) ![React](https://img.shields.io/badge/React-19-blue) ![TypeScript](https://img.shields.io/badge/TypeScript-6-blue) ![MySQL](https://img.shields.io/badge/MySQL-8.x-blue) ![MQTT](https://img.shields.io/badge/MQTT-Mosquitto-purple) ![Payment](https://img.shields.io/badge/Payment-Demo-yellow)

**Nền tảng quản lý và vận hành máy trải nghiệm nước hoa tự động theo mô hình đa thương hiệu (multi-tenant).**

ScentStation kết nối khách hàng tại kiosk, nhân sự quản lý và thiết bị IoT trong một hệ thống thống nhất. Khách hàng chọn mùi hương và thực hiện giao dịch thử nghiệm; backend điều phối lệnh xịt qua MQTT, nhận kết quả thiết bị, ghi nhận tồn kho và hỗ trợ xử lý sự cố. Hệ thống quản trị cung cấp không gian làm việc riêng theo vai trò, từ quản trị nền tảng đến vận hành, kỹ thuật và kho.

> **Phạm vi hiện tại:** thanh toán và hoàn tiền là mô phỏng, không chuyển tiền thật. JavaFX Simulator mô phỏng thiết bị ESP32, không phải phép đo phần cứng thực tế. MySQL cloud đã được sử dụng trong demo; chưa xác nhận triển khai toàn bộ ứng dụng trên cloud.

## Mục lục

- [1. Mục tiêu và phạm vi](#1-mục-tiêu-và-phạm-vi)
- [2. Kiến trúc hệ thống](#2-kiến-trúc-hệ-thống)
- [3. Công nghệ](#3-công-nghệ)
- [4. Chức năng và phân quyền](#4-chức-năng-và-phân-quyền)
- [5. Quy trình nghiệp vụ](#5-quy-trình-nghiệp-vụ)
- [6. Cơ sở dữ liệu và giao tiếp IoT](#6-cơ-sở-dữ-liệu-và-giao-tiếp-iot)
- [7. Cấu trúc repository](#7-cấu-trúc-repository)
- [8. Cài đặt và chạy thử](#8-cài-đặt-và-chạy-thử)
- [9. Kiểm thử](#9-kiểm-thử)
- [10. Bảo mật](#10-bảo-mật)
- [11. Triển khai và giới hạn](#11-triển-khai-và-giới-hạn)
- [12. Tài liệu dự án](#12-tài-liệu-dự-án)
- [13. Đóng góp mã nguồn](#13-đóng-góp-mã-nguồn)

## 1. Mục tiêu và phạm vi

Hệ thống hướng đến việc quản lý tập trung nhiều thương hiệu, địa điểm và máy nước hoa, giảm thao tác thủ công khi theo dõi giao dịch, tồn kho và bảo trì. Các mục tiêu chính:

- Cung cấp trải nghiệm chọn nước hoa, thanh toán và theo dõi kết quả tại kiosk.
- Quản lý dữ liệu thương hiệu, người dùng, địa điểm, sản phẩm, máy và khe chứa theo phạm vi được cấp quyền.
- Kết nối backend với thiết bị qua MQTT, theo dõi heartbeat, telemetry và kết quả lệnh xịt.
- Hạn chế giao dịch trùng, phát lại lệnh không an toàn và ghi nhận tồn kho sai khi mất kết nối.
- Phân công công việc, lưu bằng chứng kỹ thuật, đối soát giao dịch và ghi nhận hoàn tiền mô phỏng.
- Hỗ trợ nạp hàng từng khe, giám sát tồn kho và báo cáo vận hành.

## 2. Kiến trúc hệ thống

```mermaid
flowchart TB
    Customer[Khách hàng] --> Kiosk[Kiosk Web]
    Staff[Quản trị và nhân sự] --> Web[Management Web]
    subgraph Frontend[React / TypeScript / Vite]
        Kiosk
        Web
    end
    Kiosk -->|REST API và token đơn| API[Spring Boot API]
    Web -->|REST API và JWT| API
    subgraph Backend[Backend]
        API --> Security[Authentication / RBAC]
        Security --> Business[Business Services]
        Business --> Repo[JPA Repositories]
        Business --> Gateway[MQTT Gateway]
    end
    Repo --> DB[(MySQL)]
    Gateway <-->|Command / status / event| MQTT[Mosquitto Broker]
    MQTT <--> Device[JavaFX IoT Simulator]
    Device --> SQLite[(SQLite local evidence)]
```

Backend là nguồn quản lý trạng thái giao dịch và tồn kho ghi sổ; simulator lưu trạng thái thực thi mô phỏng và bằng chứng cục bộ. Telemetry không được xem là một giao dịch nạp hàng tự động. Khi kết quả thực thi không xác định, hệ thống cần đối soát thay vì giả định thành công hoặc thất bại.

Frontend sử dụng REST API; giao diện và route guard hỗ trợ trải nghiệm theo vai trò nhưng quyền thực tế được xác minh ở backend. Thông báo việc cần xử lý được cập nhật bằng polling, không phải dịch vụ push realtime.

Chi tiết: [Architecture Design](docs/architecture-design.md) · [Detail Design](docs/detail-design.md).

## 3. Công nghệ

| Thành phần | Công nghệ |
|---|---|
| Backend | Java 21, Spring Boot 4.1.2, Maven Wrapper |
| REST và bảo mật | Spring MVC, Spring Security, JWT |
| Persistence | Spring Data JPA, Hibernate, MySQL Connector/J |
| Frontend | React 19, TypeScript 6, Vite 8 |
| Giao diện và biểu đồ | Tailwind CSS 4, Lucide React, Recharts |
| HTTP client và routing | Axios, React Router |
| IoT messaging | MQTT, Eclipse Mosquitto 2, Eclipse Paho |
| Thiết bị mô phỏng | JavaFX 21.0.5, SQLite |
| Kiểm thử | JUnit, Mockito, Spring Boot Test, Testcontainers MySQL 8.4 |
| Hạ tầng phát triển | Docker Desktop, Docker Compose, Git |

Phiên bản trên phản ánh snapshot mã nguồn tích hợp; lockfile và `pom.xml` là nguồn xác định dependency cụ thể.

## 4. Chức năng và phân quyền

### 4.1 Vai trò

| Vai trò | Phạm vi và trách nhiệm | Trang truy cập |
|---|---|---|
| `PLATFORM_SUPER_ADMIN` | Quản trị nền tảng, thương hiệu, tài khoản và giám sát theo phạm vi API | `/admin` |
| `BRAND_ADMIN` | Quản trị danh mục và nhân sự thương hiệu, giám sát đơn hàng, yêu cầu xác minh khi cần | `/tenant-admin/dashboard` |
| `OPERATIONS_MANAGER` | Điều phối vận hành, theo dõi sự cố, tạo và phân công phiếu, phê duyệt theo quyền | `/operations/dashboard` |
| `TECHNICIAN` | Tiếp nhận việc được giao, kiểm tra thiết bị, ghi biên bản và bằng chứng | `/technician/dashboard` |
| `INVENTORY_STAFF` | Theo dõi tồn kho, khóa khe, ghi nhận bổ sung và mở bán theo điều kiện | `/inventory/dashboard` |
| Khách hàng kiosk | Chọn sản phẩm và thực hiện giao dịch thử nghiệm | `/kiosk/fragrances` |

### 4.2 Nhóm chức năng

| Module | Chức năng |
|---|---|
| Authentication | Đăng nhập, đăng xuất, hồ sơ, đổi mật khẩu, JWT và role guard |
| Tenant & User | Quản lý thương hiệu, tài khoản và phạm vi dữ liệu |
| Catalog & Device | Địa điểm, sản phẩm, máy, khe, trạng thái vận hành |
| Kiosk | Danh mục thực từ API, tìm kiếm, chi tiết, giá, tạo đơn và theo dõi kết quả |
| Order & Payment | Đơn hàng, thanh toán mock, hết hạn, lịch sử và hoàn tiền mock |
| Dispense | Điều phối MQTT, ACK/RESULT, timeout, kiểm soát lệnh trùng |
| Reconciliation | Đối soát đơn/lệnh, bằng chứng, phê duyệt và phục hồi khe |
| Maintenance | Tạo phiếu thường, yêu cầu xác minh, phân công, ghi nhật ký, nghiệm thu |
| Inventory | Tồn kho, khóa khe, xác minh telemetry, lịch sử refill |
| Monitoring | Heartbeat, trạng thái online/offline, telemetry, cảnh báo |
| Reporting | Dashboard, báo cáo đơn hàng, thanh toán mô phỏng, lệnh xịt và tồn kho |
| Work inbox | Việc cần xử lý theo vai trò, số lượng, liên kết đến nghiệp vụ |
| Audit | Lịch sử thay đổi và bằng chứng nghiệp vụ |

### 4.3 Phối hợp vận hành

Ops chịu trách nhiệm xử lý công việc vận hành hằng ngày; Brand giám sát toàn thương hiệu và có thể chủ động yêu cầu xác minh đơn hàng. Technician thực hiện kiểm tra được giao, không quyết định hoàn tiền. Inventory Staff có quyền khóa khe để nạp mà không cần chuyển cả máy sang bảo trì. Brand và Ops cũng có thể thao tác refill trong phạm vi quyền.

Quyền cụ thể có ngoại lệ theo endpoint và trạng thái nghiệp vụ: ví dụ Brand có thể duyệt một số kết quả xác minh thông thường; hoàn hỗ trợ khi kết quả UNKNOWN thuộc Ops/Platform theo guard. Xem [ma trận bảo mật](docs/module-core-security.md) thay vì suy ra quyền chỉ từ bảng tổng quan này. Phạm vi tenant không đồng nghĩa đã triển khai giới hạn riêng theo từng cửa hàng.

## 5. Quy trình nghiệp vụ

### 5.1 Giao dịch kiosk

```mermaid
sequenceDiagram
    actor C as Khách hàng
    participant K as Kiosk
    participant B as Backend
    participant M as MQTT Broker
    participant D as Simulator
    C->>K: Chọn mùi hương
    K->>B: Tạo đơn
    B-->>K: Đơn và token phiên
    C->>K: Thanh toán mô phỏng
    K->>B: Xác nhận giao dịch demo
    B->>M: Dispense command
    M->>D: Command UUID
    D-->>M: ACK / RESULT
    M-->>B: Kết quả thiết bị
    K->>B: Poll trạng thái
    B-->>K: Kết quả hoặc mã hỗ trợ
```

Kiosk không được tự xác nhận xịt thành công chỉ vì thanh toán thành công. Đơn hết hạn trước khi thanh toán không được phát lệnh xịt. Khi thiết bị trả lỗi rõ ràng, đơn được xử lý theo kết quả thất bại; khi chưa đủ bằng chứng, đơn chuyển sang diện cần đối soát.

### 5.2 Đối soát và xác minh kỹ thuật

```mermaid
flowchart TD
    A[Đơn cần đối soát] --> B[Ops xử lý hoặc Brand yêu cầu xác minh]
    B --> C[Phiếu xác minh]
    C --> D[Ops phân công Technician]
    D --> E[Tra cứu UUID, log và bằng chứng thiết bị]
    E --> F[Biên bản kỹ thuật]
    F --> G[Quản lý xét duyệt theo quyền]
    G --> H{Kết quả có đủ bằng chứng?}
    H -->|Đã xịt| I[Đối soát hoàn thành]
    H -->|Chưa xịt| J[Xử lý thất bại và hoàn mock nếu đủ điều kiện]
    H -->|Chưa xác định| K[Điều tra thêm hoặc phục hồi khe an toàn]
    K --> L[Hoàn hỗ trợ mock nếu đáp ứng guard]
```

- Không phát lại lệnh xịt chỉ vì timeout.
- Tra cứu bằng đúng `command_token` UUID, không sử dụng kết quả của lệnh trước.
- Phục hồi khe và xử lý thanh toán là hai quyết định riêng; hoàn hỗ trợ không biến kết quả xịt UNCERTAIN thành FAILED hoặc SUCCESS.
- Phiếu xác minh không mặc nhiên yêu cầu sửa chữa thiết bị. Phiếu bảo trì định kỳ là một nghiệp vụ vận hành riêng.

### 5.3 Nạp nước hoa

1. Chọn đúng máy, sản phẩm và Slot ID. Khe rỗng đã bị chặn bán; khe còn nước cần khóa riêng trước khi bổ sung.
2. Kiểm tra không có giao dịch/lệnh chưa xử lý hoặc điều kiện chặn nạp. Khóa refill sử dụng trạng thái `DISABLED` kết hợp audit marker, không thêm trạng thái schema mới.
3. Bổ sung nước hoa thực tế (trong demo: cập nhật đúng khe trong simulator), không phát MQTT command tự động nạp.
4. Kiểm tra telemetry mới và dung tích dự kiến; ghi nhận lượng bổ sung khi bằng chứng khớp.
5. Ghi lịch sử, mở bán lại theo điều kiện và kiểm tra tồn kho/cảnh báo. Nếu request timeout, kiểm tra lịch sử trước khi gửi lại.

### 5.4 Kịch bản IoT

| Kịch bản | Kết quả mong đợi |
|---|---|
| NORMAL | Xịt mô phỏng thành công, cập nhật đơn và tồn kho |
| DEVICE_ERROR | Thiết bị báo lỗi, xử lý đơn thất bại |
| TIMEOUT_BEFORE_DISPENSE | Chưa xịt ở simulator; cần xác minh bằng chứng nếu backend chưa nhận kết quả |
| TIMEOUT_AFTER_DISPENSE | Simulator đã xịt; backend chưa xác nhận, cần đối soát |
| OFFLINE | Không mặc định kết luận đã xịt hay chưa xịt chỉ từ mất kết nối |
| Khe rỗng thực tế | Kiosk chặn mua khi tồn kho đã được xác định hết, phát cảnh báo theo điều kiện |

Chi tiết quy tắc và ngoại lệ: [Business Workflows](docs/business-workflows.md).

## 6. Cơ sở dữ liệu và giao tiếp IoT

### 6.1 Môi trường dữ liệu

| Môi trường | Mục đích |
|---|---|
| MySQL Local (`scentstation`) | Phát triển và chạy demo local |
| MySQL Cloud (`main`) | Dữ liệu ứng dụng cloud dùng chung |
| MySQL Testcontainers | Database tạm, port động, dùng cho integration tests |
| SQLite Simulator | Bằng chứng lệnh và tồn kho mô phỏng tại thiết bị |

Schema ứng dụng gồm **21 bảng**, quản lý các nhóm dữ liệu: tenant/người dùng/quyền; địa điểm/sản phẩm/máy/khe; đơn/thanh toán/lệnh xịt; nạp hàng; telemetry/cảnh báo; bảo trì; audit và thông báo. Không cần duy trì database MySQL test cố định. SQLite là kho dữ liệu cục bộ của thiết bị, không thay thế database ứng dụng.

Xem [Database Design](docs/database-design.md), [schema.sql](database/schema.sql) và [seed.sql](database/seed.sql). Chỉ dùng seed trên môi trường demo mới phù hợp; không chạy lại seed trên database đang có dữ liệu.

### 6.2 MQTT contract

| Topic | Hướng | Nội dung |
|---|---|---|
| `scentstation/{machineId}/command` | Backend → Device | Lệnh xịt |
| `scentstation/{machineId}/status` | Device → Backend | Heartbeat, telemetry |
| `scentstation/{machineId}/event` | Device → Backend | ACK, RESULT và sự kiện thiết bị |

Broker yêu cầu xác thực và ACL; username thiết bị tương ứng machine ID. Định danh thiết bị, UUID và timestamp là thành phần quan trọng trong kiểm tra sự kiện. Xem [MQTT Message Contract](iot/protocol/mqtt-message-contract.md).

## 7. Cấu trúc repository

```text
ProjectJava/
├── backend/                  # Spring Boot API
│   ├── src/main/java/         # Controller, service, repository, entity, MQTT
│   ├── src/main/resources/    # Cấu hình ứng dụng
│   ├── src/test/              # Unit, security, integration tests
│   ├── pom.xml
│   └── run-cloud.ps1
├── frontend/                 # React / TypeScript
│   ├── src/components/
│   ├── src/layouts/
│   ├── src/pages/
│   ├── src/services/
│   └── package.json
├── database/                 # DDL, seed và migration
├── infra/                    # Cấu hình Mosquitto
├── iot/
│   ├── protocol/             # MQTT contract
│   └── simulator/            # JavaFX / SQLite
├── docs/                     # Tài liệu chính thức
├── compose.mqtt.yml
├── CONTRIBUTING.md
└── README.md
```

## 8. Cài đặt và chạy thử

### 8.1 Yêu cầu

JDK 21, Git, Node.js tương thích Vite 8 (khuyến nghị Node 22/24 phù hợp yêu cầu dependency), npm, MySQL 8.x, Docker Desktop (Linux containers). MySQL Workbench hỗ trợ thao tác SQL. Maven Wrapper đã có trong backend và simulator.

```powershell
java -version
node -v
npm -v
git --version
docker version
```

### 8.2 Chuẩn bị source và cấu hình

```powershell
git clone https://github.com/CamTupn/ProjectJava.git
cd ProjectJava
```

Thực hiện [Installation Guide](docs/installation-guide.md) để tạo schema local, user MySQL, MQTT passwordfile/ACL và cấu hình môi trường. Nếu dùng cloud demo, cấu hình `backend/.env.cloud` từ file mẫu tương ứng. Không đưa secret vào Git.

### 8.3 Khởi động hệ thống

Dùng các terminal độc lập, bắt đầu từ thư mục root. Chỉ chọn **một** backend ứng dụng đang điều phối cùng thiết bị.

**Terminal 1 — MQTT Broker** (sau khi tạo ACL và passwordfile):

```powershell
docker compose -f compose.mqtt.yml up -d
docker compose -f compose.mqtt.yml ps
```

**Terminal 2 — Backend local demo** (sau khi thiết lập biến môi trường theo Run Guide):

```powershell
cd backend
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=demo"
```

Hoặc chạy cloud database demo bằng `cd backend` rồi `.\run-cloud.ps1`. Script cloud hiện là launcher demo dùng MQTT local, không phải launcher production.

**Terminal 3 — Frontend:**

```powershell
cd frontend
npm ci
# Tạo .env từ .env.example nếu chưa có, điền machine ID/code phù hợp.
npm run dev
```

**Terminal 4 — IoT Simulator:**

```powershell
cd iot/simulator
.\mvnw.cmd javafx:run '-Djavafx.args=--machine-id=1 --device-identity=scent-device-0001'
```

Machine ID 1 và identity trên là ví dụ demo. Nhập thông tin broker và tài khoản thiết bị đúng ACL, chọn NORMAL, Connect. Đồng bộ Slot ID và tồn kho trước khi test.

### 8.4 Địa chỉ và smoke test

| Thành phần | Địa chỉ mặc định local |
|---|---|
| Management login | http://localhost:5173/login |
| Kiosk | http://localhost:5173/kiosk/fragrances |
| Backend REST | http://localhost:8080/api/v1 |
| Health | http://localhost:8080/api/v1/health |
| MQTT | tcp://localhost:1883 |
| MySQL Local | localhost:3306 |

```powershell
curl.exe -i http://localhost:8080/api/v1/health
curl.exe -i http://localhost:8080/api/v1/kiosk/machines/1/catalog
```

Health phải trả HTTP 200; catalog chỉ khả dụng theo trạng thái máy và dữ liệu cấu hình. Sau khi simulator online, kiểm tra heartbeat trong giao diện quản lý, thực hiện một đơn demo và đối chiếu kết quả với tồn kho simulator. Không đặt trạng thái ONLINE thủ công bằng SQL để bỏ qua lỗi kết nối.

Xem [Run Guide](docs/run-guide.md) để biết đầy đủ các biến môi trường, thao tác kiểm tra và xử lý lỗi.

## 9. Kiểm thử

### 9.1 Baseline tích hợp ngày 12/12/2026

| Hạng mục | Kết quả |
|---|---|
| Backend full regression | 1.131 tests, 0 failures, 0 errors, 0 skipped |
| IoT Simulator | 30 tests, 0 failures, 0 errors, 0 skipped |
| Frontend build | PASS (exit 0; còn cảnh báo bundle) |
| Frontend ESLint | PASS (exit 0) |
| E2E thủ công | NORMAL, DEVICE_ERROR, timeout trước/sau xịt, offline, hết hạn, empty/refill, thông báo và đối soát |

Kết quả trên là baseline do nhóm cung cấp trước cleanup (mốc merge `85d0d67`), không phải kết quả kiểm thử mới phát sinh từ README này.

### 9.2 Chạy lại

Backend unit tests:

```powershell
cd backend
.\mvnw.cmd clean test
```

Để chạy full integration suite, bật `RUN_INTEGRATION_TESTS=true`, `MQTT_INTEGRATION_TEST=true`, thiết lập `TEST_JWT_SECRET` riêng, cấu hình broker/test credentials và scheduler theo [Testing Document](docs/testing-document.md). Testcontainers cần Docker hoạt động; không trỏ datasource sang database ứng dụng đang dùng. Không coi suite có skipped tests là full regression.

Simulator (từ root):

```powershell
cd iot/simulator
.\mvnw.cmd clean test
```

Frontend (từ root):

```powershell
cd frontend
npm ci
npm run lint
npm run build
```

Tiêu chí nghiệm thu: full regression không lỗi/skip, UAT theo vai trò, kiểm tra tenant isolation, tồn kho, idempotency, lỗi kết nối và không lộ secret. Xem [UAT Plan](docs/uat-plan.md) và [Feature Checklist](docs/feature-checklist.md).

## 10. Bảo mật

- Xác thực nhân sự bằng JWT và kiểm tra quyền tại backend; không tin role/tenant do client tự khai báo.
- Kiểm tra tenant scope khi truy cập tài nguyên; token kiosk gắn với đơn hàng theo contract.
- MQTT sử dụng tài khoản riêng và ACL theo thiết bị, không cho anonymous.
- Đối soát, refill và khôi phục khe cần bằng chứng và audit phù hợp; không tự replay lệnh chưa xác định.
- Không commit `.env.cloud`, mật khẩu, JWT/Kiosk secret, MQTT passwordfile hoặc dữ liệu SQLite thiết bị.
- Trước khi public, rà soát endpoint kiểm thử phân quyền, API legacy, secret mặc định, TLS, CORS và chính sách truy cập mạng.

Xem [Module Core Security](docs/module-core-security.md).

## 11. Triển khai và giới hạn

| Thành phần | Trạng thái tại mốc tích hợp |
|---|---|
| Backend, Frontend | Đã tích hợp, chạy demo từ máy local |
| MySQL Cloud | Đã kết nối và sử dụng trong demo |
| MQTT Broker | Đã chạy Docker local |
| IoT Simulator | Đã chạy và kiểm thử trên local |
| Hosting Backend/Frontend/MQTT | Chưa xác nhận deploy toàn bộ |
| Thanh toán thực | Chưa tích hợp gateway và hoàn tiền thật |
| Thiết bị thực | Chưa nghiệm thu phần cứng vật lý |

Hướng triển khai đề xuất: frontend hosting với SPA routing và HTTPS, backend service chạy với cấu hình riêng cho môi trường triển khai, MySQL cloud, MQTT broker bảo mật TLS và giới hạn truy cập. Simulator có thể tiếp tục chạy tại máy demo để mô phỏng thiết bị từ xa. Không dùng cloud-demo launcher trực tiếp làm production launcher.

Trước khi triển khai, cần review bảo mật, chạy regression sau cleanup, chuẩn bị backup/rollback và smoke test end-to-end trên staging. Frontend còn cảnh báo kích thước bundle và dynamic import chưa hiệu quả; đây là hạng mục tối ưu, không phải lỗi build đã ghi nhận.

Xem [Deployment Guide](docs/deployment-guide.md) và [Project Summary](docs/project-summary.md).

## 12. Tài liệu dự án

| Tài liệu | Nội dung |
|---|---|
| [User Requirements](docs/user-requirements.md) | Yêu cầu theo vai trò |
| [SRS](docs/software-requirement-specifications.md) | Đặc tả yêu cầu phần mềm |
| [System Specification](docs/system-specification.md) | Đặc tả hệ thống |
| [Architecture Design](docs/architecture-design.md) | Kiến trúc và thành phần |
| [Detail Design](docs/detail-design.md) | Thiết kế module, class và phương thức |
| [Database Design](docs/database-design.md) | Mô hình dữ liệu và ràng buộc |
| [API Documentation](docs/api-documentation.md) | REST endpoint và DTO |
| [Module Core Security](docs/module-core-security.md) | Xác thực, RBAC, tenant isolation và MQTT ACL |
| [Business Workflows](docs/business-workflows.md) | Luồng nghiệp vụ và ngoại lệ |
| [System Implementation](docs/system-implementation.md) | Triển khai mã nguồn |
| [Installation Guide](docs/installation-guide.md) | Cài đặt từ môi trường mới |
| [Run Guide](docs/run-guide.md) | Chạy local/cloud demo |
| [Deployment Guide](docs/deployment-guide.md) | Kế hoạch triển khai và rollback |
| [User Manual](docs/user-manual.md) | Hướng dẫn sử dụng theo vai trò |
| [Testing Document](docs/testing-document.md) | Chiến lược và kết quả kiểm thử |
| [UAT Plan](docs/uat-plan.md) | Kịch bản nghiệm thu |
| [Feature Checklist](docs/feature-checklist.md) | Checklist chức năng và release gates |
| [Project Summary](docs/project-summary.md) | Tổng kết, giới hạn và hướng phát triển |

Mục lục toàn bộ tài liệu: [docs/README.md](docs/README.md).

## 13. Đóng góp mã nguồn

Làm việc trên feature branch, chia commit theo chức năng, kiểm thử trước khi mở Pull Request vào `main`. Không đưa log runtime, build artifact hoặc thông tin kết nối bí mật vào commit. Thay đổi nghiệp vụ phải cập nhật tài liệu và test tương ứng.

Ví dụ commit: `feat: Bổ sung xác minh kết quả xịt`, `fix: Xử lý lỗi kết nối MQTT`, `docs: Cập nhật hướng dẫn vận hành`.

Xem [CONTRIBUTING.md](CONTRIBUTING.md) để biết quy ước của repository.
