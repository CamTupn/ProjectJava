# Bộ tài liệu ScentStation

> Mốc tài liệu: source sau merge `85d0d67`, ngày 12/12/2026. Thanh toán hiện là mô phỏng; chưa xác nhận deploy ứng dụng cloud. Các kết quả kiểm thử là kết quả do nhóm cung cấp trước khi dọn source.

## Danh mục
- [README](README.md)
- [api-documentation](api-documentation.md)
- [architecture-design](architecture-design.md)
- [business-workflows](business-workflows.md)
- [database-design](database-design.md)
- [deployment-guide](deployment-guide.md)
- [detail-design](detail-design.md)
- [feature-checklist](feature-checklist.md)
- [installation-guide](installation-guide.md)
- [module-core-security](module-core-security.md)
- [project-summary](project-summary.md)
- [run-guide](run-guide.md)
- [software-requirement-specifications](software-requirement-specifications.md)
- [system-implementation](system-implementation.md)
- [system-specification](system-specification.md)
- [testing-document](testing-document.md)
- [uat-plan](uat-plan.md)
- [user-manual](user-manual.md)
- [user-requirements](user-requirements.md)

Tài liệu giao thức MQTT: [mqtt-message-contract](../iot/protocol/mqtt-message-contract.md). DDL chính thức: [schema.sql](../database/schema.sql). Sơ đồ Mermaid trong tài liệu là phiên bản hiện hành; các sơ đồ drawio cũ được giữ riêng để tham khảo lịch sử.


## Quy trình đọc và cập nhật

Đọc URS → SRS → kiến trúc → thiết kế chi tiết → database/API → run guide → UAT. Các danh mục trích tự động cần review khi code thay đổi. Chỉ bộ Markdown trong gói này được thay đổi; không có migration, source Java/TS hay cấu hình runtime.
