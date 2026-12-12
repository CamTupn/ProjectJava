# Checklist chức năng và đối chiếu yêu cầu đề tài ScentStation

> Ngày cập nhật: 12/12/2026. Căn cứ: [đề xuất đề tài ban đầu](project-proposal.md), mục 3.2(c–g), source tích hợp tại `85d0d67` và kết quả kiểm thử sau cleanup do nhóm cung cấp.

Tài liệu dành cho giảng viên đánh giá chức năng và phạm vi sản phẩm. **Đã làm** = có triển khai phần mềm trong phạm vi nêu rõ; **Một phần** = chưa đáp ứng toàn bộ yêu cầu gốc; **Chưa xác nhận** = chưa có đủ căn cứ để đánh dấu hoàn thành. Không đồng nhất kiểm thử mô phỏng với nghiệm thu thiết bị vật lý. Các mã YC dưới đây tương ứng thứ tự nhóm yêu cầu trong đề xuất gốc, không phải mã ticket.

## 1. Đối chiếu yêu cầu chức năng theo vai trò

| Mã | Yêu cầu đề tài | Chức năng đã triển khai / giới hạn | Mức đáp ứng |
|---|---|---|---|
| YC01.01 | Quản lý tenant và tài khoản Brand Admin | Danh sách, tạo, sửa, quản lý trạng thái tenant và tài khoản | Đã làm |
| YC01.02 | Giám sát toàn nền tảng | Dashboard, máy, kết nối, cảnh báo, giao dịch, audit | Đã làm |
| YC01.03 | Cấu hình toàn cục, nhà cung cấp thanh toán, chính sách thiết bị, mẫu thông báo | Chưa xác nhận giao diện cấu hình động đầy đủ | Chưa xác nhận |
| YC01.04 | Quản lý quyền và thu hồi truy cập | RBAC, tenant isolation, quản lý trạng thái tài khoản; thu hồi phiên/thiết bị tức thời và quyền tùy biến chưa xác nhận | Một phần |
| YC02.01 | Quản lý thông tin thương hiệu | Quản lý tenant; logo, nội dung kiosk tùy biến đầy đủ chưa xác nhận | Một phần |
| YC02.02 | Quản lý nhân viên | Tài khoản Ops, Tech, Inventory; vai trò Viewer và quyền tùy biến chưa xác nhận | Một phần |
| YC02.03 | Quản lý sản phẩm | Danh mục, giá, dung tích mỗi lượt, mô tả, ảnh, ghi chú hương và trạng thái | Đã làm |
| YC02.04 | Quản lý địa điểm, máy và khe | Gán máy theo địa điểm, cấu hình sản phẩm/khe, ngưỡng tồn và trạng thái | Đã làm |
| YC02.05 | Giám sát và báo cáo | Đơn, thanh toán, lệnh xịt, tồn kho, cảnh báo, lịch sử nạp và bảo trì | Đã làm |
| YC02.06 | Chiến dịch, giá khuyến mãi, giờ hoạt động và cấu hình thông báo | Chưa xác nhận triển khai đầy đủ | Chưa xác nhận |
| YC03.01 | Giám sát vận hành | Kết nối, heartbeat, trạng thái vận hành, tồn từng khe, cảnh báo | Đã làm |
| YC03.02 | Điều khiển máy/khe | Chuyển bảo trì/hoạt động, khóa khe phục vụ nạp; quyền vô hiệu hóa tổng quát cần đối chiếu riêng | Một phần |
| YC03.03 | Xử lý giao dịch bất thường | Đối soát, yêu cầu xác minh, phê duyệt, hoàn tiền mock; không tự xịt lại khi chưa rõ kết quả | Đã làm trong demo |
| YC03.04 | Điều phối bảo trì | Tạo phiếu, ưu tiên, phân công kỹ thuật viên, theo dõi và nghiệm thu | Đã làm |
| YC03.05 | Dashboard và chỉ số vận hành | Tình trạng máy, tỷ lệ xịt, báo cáo tồn/giao dịch; uptime lịch sử và thời gian xử lý đầy đủ chưa xác nhận | Một phần |
| YC04.01 | Kỹ thuật viên nhận và xử lý phiếu | Danh sách công việc, bắt đầu, ghi nhật ký và gửi biên bản xác minh | Đã làm |
| YC04.02 | Chẩn đoán và bằng chứng | Tra UUID trong SQLite Simulator, đối chiếu lệnh và kết quả | Đã làm trong demo |
| YC04.03 | Bảo trì, xịt thử và kiểm tra sau sửa | Simulator có local test; chưa xác nhận quy trình diagnostic từ portal, checklist động, ảnh, linh kiện và post-test bắt buộc | Một phần |
| YC04.04 | Trách nhiệm đóng phiếu | Tech gửi kết quả, Ops nghiệm thu; khác yêu cầu gốc giao Tech đóng phiếu | Điều chỉnh nghiệp vụ |
| YC05.01 | Quản lý tồn theo khe | Xem lượng còn lại, ngưỡng thấp, tình trạng tồn | Đã làm |
| YC05.02 | Nạp/thay nước hoa | Khóa khe còn nước, kiểm tra telemetry, ghi lượng nạp, người thực hiện, thời gian, lịch sử | Đã làm trong demo |
| YC05.03 | Quản lý lô/chai/cartridge định danh, hạn dùng | Hiện theo dõi dung tích theo khe; chưa có căn cứ về quản lý từng lô/chai độc lập | Một phần |
| YC05.04 | Điều chỉnh tồn, cảnh báo và báo cáo | Có cảnh báo thấp/hết và báo cáo tồn; điều chỉnh tổng quát, hạn dùng và báo cáo theo lô chưa xác nhận | Một phần |
| YC06.01 | Kiosk chọn nước hoa | Catalog backend, chi tiết, giá, lượng xịt, chặn mua khe không khả dụng | Đã làm |
| YC06.02 | Tạo đơn và thanh toán QR | Luồng tạo đơn, thanh toán mô phỏng, hết hạn và theo dõi trạng thái; chưa tích hợp QR/gateway thật | Một phần |
| YC06.03 | Trải nghiệm xịt và kết quả | Hướng dẫn đặt tay, trạng thái đang xịt/thành công/thất bại/chưa xác định, mã hỗ trợ | Đã làm trong demo |
| YC06.04 | QR thông tin sản phẩm và tự quay về khi không thao tác | Có nút kết thúc về danh sách; QR sản phẩm và inactivity timeout chưa xác nhận | Một phần |

## 2. Đối chiếu các nhóm nghiệp vụ hệ thống (YC07–YC17)

| Mã | Yêu cầu đề tài | Kết quả hiện tại | Mức đáp ứng |
|---|---|---|---|
| YC07 | Tài khoản, xác thực, cách ly tenant và kiểm soát quyền | JWT, role guard, quản lý user, kiểm tra tenant ở backend, audit; quyền chi tiết theo địa điểm/máy và thu hồi phiên chưa xác nhận đầy đủ | Một phần |
| YC08 | Quản lý máy và khe | Định danh máy, liên kết tenant/location, sản phẩm/khe, ngưỡng, trạng thái và heartbeat; firmware/config version, lịch sử di dời và cartridge riêng chưa xác nhận | Một phần |
| YC09 | Đơn hàng và thanh toán | Tạo đơn, giá từ backend, expiry, mock payment, chống xử lý lặp, tra cứu, hoàn mock; webhook và đối soát với nhà cung cấp thật chưa có | Một phần |
| YC10 | Điều khiển xịt an toàn | UUID command, MQTT ACK/RESULT, chống lặp, kiểm tra khe và trạng thái, REVIEW/UNCERTAIN; chữ ký lệnh và an toàn phần cứng chưa xác nhận đầy đủ | Một phần |
| YC11 | IoT monitoring | Heartbeat, telemetry, device event, MQTT ACL, simulator lưu bằng chứng SQLite; đồng bộ toàn bộ sự kiện offline, firmware và remote config chưa xác nhận | Một phần |
| YC12 | Tồn kho | Trừ theo kết quả xác nhận, ngưỡng thấp/hết, refill có telemetry, lịch sử; lô, hạn dùng, hao hụt bất thường và diagnostic ledger đầy đủ chưa xác nhận | Một phần |
| YC13 | Cảnh báo/thông báo | Offline, low stock, empty, device error; work inbox theo vai trò, tiếp nhận/xử lý; kênh ngoài, escalation SLA, tự tạo phiếu theo cấu hình chưa xác nhận | Một phần |
| YC14 | Bảo trì | Tạo, phân công, nhật ký, xác minh, nghiệm thu; checklist động, chi phí, ảnh, thay linh kiện và bắt buộc post-test chưa xác nhận | Một phần |
| YC15 | Dashboard/report | Thống kê giao dịch, kết quả xịt, tồn kho, bộ lọc và phạm vi role; tiền mock tách doanh thu thật; định dạng export và chỉ số SLA đầy đủ cần review riêng | Một phần |
| YC16 | Audit và traceability | Audit log, liên kết đơn–payment–command–biên bản–refund; chưa xác nhận mọi trường before/after và mọi sự kiện đề bài | Một phần |
| YC17 | Business rules | Chặn mua khi máy/khe không khả dụng, backend xác nhận thanh toán, chống xịt lặp, bảo toàn UNCERTAIN, tenant isolation; quy tắc cửa/leak/post-test vật lý chưa nghiệm thu | Một phần |

## 3. Checklist chức năng đã thực hiện để demo

### Quản trị và bảo mật
- [x] Đăng nhập, đăng xuất, JWT và điều hướng theo vai trò.
- [x] Quản lý thương hiệu, người dùng, địa điểm, sản phẩm, máy và khe.
- [x] Phân quyền backend và cách ly dữ liệu tenant.
- [x] Giao diện quản trị và tra cứu audit log.

### Kiosk và IoT
- [x] Catalog thực từ backend; tạo đơn, thanh toán mock, theo dõi kết quả.
- [x] MQTT command/ACK/RESULT, heartbeat, telemetry và bằng chứng SQLite.
- [x] NORMAL: xịt mô phỏng thành công, trừ tồn đúng lượng.
- [x] DEVICE_ERROR: thất bại, không trừ tồn, hoàn mock khi đủ điều kiện (đơn #10).
- [x] TIMEOUT_BEFORE_DISPENSE: xác minh chưa xịt và hoàn mock (đơn #11).
- [x] TIMEOUT_AFTER_DISPENSE: xác minh đã xịt, hoàn thành không xịt lại (đơn #12, #13).
- [x] OFFLINE: không dùng kết quả cũ, phục hồi khe và hoàn hỗ trợ mock, command vẫn UNCERTAIN (đơn #14).
- [x] EXPIRED: không tạo payment/command trong ca đã test (đơn #15).
- [x] EMPTY: khe Lavender ID 23 hết nước, chặn mua, phát cảnh báo #29.

### Vận hành và kho
- [x] Brand giám sát đơn lỗi, yêu cầu xác minh từ đơn.
- [x] Ops chủ động xử lý sự cố, tạo phiếu, phân công Tech, duyệt và nghiệm thu.
- [x] Tech nhận thông báo công việc, tra bằng chứng và gửi biên bản.
- [x] Thông báo công việc theo vai trò, tự làm mới và mở chi tiết.
- [x] Inventory nhận cảnh báo kho, nạp khe rỗng và khóa riêng khe còn nước.
- [x] Brand/Ops/Inventory có luồng refill; khóa sử dụng DISABLED + audit, không thêm trạng thái DB.
- [x] Đối chiếu telemetry mới, ghi lịch sử refill và mở bán lại khi đủ điều kiện.
- [x] Dashboard, thống kê và báo cáo theo phạm vi truy cập.

Các mục trên mô tả chức năng có triển khai; mã đơn/cảnh báo là bằng chứng demo lịch sử, không phải dữ liệu bắt buộc tồn tại khi cài mới. Chỉ các ca có bằng chứng cụ thể mới được xem là đã quan sát E2E; kết quả regression không thay thế nghiệm thu thủ công mọi nhánh.

## 4. Yêu cầu phi chức năng (mục 3.2d)

| Yêu cầu | Kết quả | Mức đáp ứng |
|---|---|---|
| Performance | Có polling/telemetry, chưa benchmark độ trễ hoặc tải | Một phần |
| Availability | Chặn mua khi không khả dụng; chưa đo SLA/HA | Một phần |
| Security | JWT, RBAC, tenant isolation, MQTT ACL, audit; TLS toàn tuyến và signed command production chưa nghiệm thu | Một phần |
| Reliability | Idempotency, xử lý timeout, không tự phát lại, regression PASS; chưa thử phần cứng thật | Một phần |
| Scalability | Kiến trúc multi-tenant và nhiều máy/khe; chưa load test | Một phần |
| Usability | Giao diện VI/EN, luồng lỗi và hướng dẫn; accessibility chưa đánh giá chính thức | Một phần |
| Maintainability & Safety | Module, test, tài liệu, quy tắc chặn bán; an toàn cơ điện thực tế chưa nghiệm thu | Một phần |

## 5. Sản phẩm bàn giao theo mục 3.2(f)

| Sản phẩm kỳ vọng | Kết quả hiện tại |
|---|---|
| Kiosk vật lý tối thiểu 4 khe độc lập | Simulator đã minh họa 4 khe; chưa xác nhận prototype vật lý |
| Kiosk cảm ứng, QR payment và trạng thái xịt | Web kiosk và thanh toán mock; chưa xác nhận touchscreen/QR thật |
| Backend, auth, multi-tenant, payment | Có backend; payment mock |
| IoT gateway | MQTT/telemetry/command/alerts; remote config đầy đủ chưa xác nhận |
| Inventory/cartridge/refill | Tồn theo khe, refill, cảnh báo; chưa quản lý vòng đời từng chai/lô đầy đủ |
| Operations/maintenance | Có luồng phiếu và xác minh; checklist động chưa xác nhận |
| Reconciliation/report/notification/audit | Có phần mềm triển khai |
| Source, test, deployment, user guide, technical docs | Source, test và tài liệu đã có; full cloud deployment chưa xác nhận |

## 6. Kết quả kiểm thử cuối sau cleanup

| Thành phần | Kết quả ngày 12/12/2026 |
|---|---|
| Backend (unit, integration, MQTT) | 1.131/1.131 PASS, 0 failures, 0 errors, 0 skipped |
| IoT Simulator | 30/30 PASS, 0 failures, 0 errors, 0 skipped |
| Tổng test tự động | 1.161/1.161 PASS |
| Frontend | ESLint và production build PASS, exit code 0 |
| Database | Schema 21 bảng; test dùng MySQL Testcontainers tạm |
| Giới hạn | Bundle frontend còn cảnh báo; chưa xác nhận full cloud deployment, gateway thật và thiết bị vật lý |

## 7. Hướng dẫn kiểm tra

Xem [hướng dẫn chạy](run-guide.md), [hướng dẫn người dùng](user-manual.md), [luồng nghiệp vụ](business-workflows.md), [UAT](uat-plan.md), [kết quả kiểm thử](testing-document.md), [SRS](software-requirement-specifications.md) và [thiết kế chi tiết](detail-design.md). Demo theo thứ tự: Platform → Brand → Ops → Tech → Inventory → Kiosk; dùng Simulator để tạo sự cố, kiểm tra trạng thái backend và MySQL. Không chuyển tiền thật trong demo.

**Kết luận:** phiên bản hiện tại có nền tảng phần mềm tích hợp và các luồng nghiệp vụ mô phỏng đã kiểm thử. Không tuyên bố đáp ứng 100% đề xuất gốc; các mục một phần/chưa xác nhận cần được thống nhất phạm vi với giảng viên.
