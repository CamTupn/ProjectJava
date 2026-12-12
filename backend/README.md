# ScentStation Backend

Java 21 / Spring Boot 4.1.2 / Maven Wrapper. REST API `/api/v1`, JWT, RBAC, tenant isolation, JPA/MySQL, MQTT and scheduler.

## Run
- [Cài đặt](../docs/installation-guide.md), [Local và Cloud demo](../docs/run-guide.md).
- Local dùng `scentstation`; cloud dùng URL từ env; Hibernate validate, không tự sửa schema.
- `run-cloud.ps1` hiện dành cho demo, ép MQTT localhost và bật scheduler; không dùng nguyên script để deploy production.
- API health: `GET /api/v1/health`. Không có đăng ký tài khoản công khai; cấp tài khoản theo quyền quản trị.

## Development
`controller` → `service` → `repository` → `entity`; `dto`, `mapper`, `contract`, `mqtt`, `scheduler`, `security` hỗ trợ các module. Xem [thiết kế chi tiết](../docs/detail-design.md), [API](../docs/api-documentation.md), [bảo mật](../docs/module-core-security.md) và [luồng nghiệp vụ](../docs/business-workflows.md).

## Test
Xem [testing-document](../docs/testing-document.md). Integration dùng MySQL 8.4 Testcontainers và fixture riêng, không cần tạo database test thường trực. Bật RUN_INTEGRATION_TESTS và MQTT_INTEGRATION_TEST để chạy full regression; TEST_JWT_SECRET chỉ dùng test. Không lưu mật khẩu hoặc log trong Git. Baseline 1131 tests pass trước cleanup.
