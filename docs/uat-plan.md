# Kế hoạch nghiệm thu người dùng (UAT)

> Mốc tài liệu: source sau merge `85d0d67`, ngày 12/12/2026. Thanh toán hiện là mô phỏng; chưa xác nhận deploy ứng dụng cloud. Các kết quả kiểm thử là kết quả do nhóm cung cấp trước khi dọn source.

## 1. Chuẩn bị
Dùng môi trường demo riêng, máy SCENT-M001 nếu đúng cấu hình, broker và simulator online, ledger và SQLite khớp trước từng test. Ghi order ID, command UUID, volume trước/sau, payment status, ticket/report ID. Không chuyển tiền thật.

| ID | Role / kịch bản | Thao tác | Kết quả kỳ vọng |
|---|---|---|---|
| U01 | Tất cả role | Login, logout, truy cập URL trái quyền | Đúng dashboard, từ chối trái quyền |
| U02 | Hai tenant | Đọc/sửa ID thuộc tenant khác | Bị từ chối, không ghi dữ liệu |
| U03 | Kiosk NORMAL | Mua và thanh toán demo | DISPENSED, SUCCESS, giảm đúng lượng |
| U04 | Kiosk EXPIRED | Chờ quá hạn, thử lại | EXPIRED, không tạo lệnh xịt |
| U05 | DEVICE_ERROR | Đổi scenario, mua, hoàn mock | FAILED, actual 0, refund hợp lệ |
| U06 | TIMEOUT_BEFORE | Mua, tra đúng UUID, xác minh | REVIEW rồi xử lý thất bại có bằng chứng |
| U07 | TIMEOUT_AFTER | Mua, tra UUID, xác minh | REVIEW rồi DISPENSED; giảm một lần |
| U08 | OFFLINE | Mất kết nối trong giao dịch | Không khẳng định kết quả; kiểm tra đúng UUID |
| U09 | UNKNOWN refund | Online+maintenance, recovery, Ops duyệt | REFUNDED/REFUNDED/UNCERTAIN, tồn không đổi |
| U10 | Brand/Ops/Tech | Yêu cầu, phân công, biên bản, duyệt | Chuông đúng role, link đúng đối tượng |
| U11 | Ops bảo trì thường | Tạo, giao, Tech xử lý, Ops đóng | Lịch sử, đúng quyền |
| U12 | Khe EMPTY | Tạo khe 0 ở cả hai phía | Kiosk chặn, cảnh báo kho |
| U13 | Refill EMPTY | Nạp, telemetry khớp, record | Một phiếu, ledger khớp, mở bán |
| U14 | Refill còn nước | Lock, thử mua, nạp, record | Chỉ khe đó bị khóa; mở lại đúng trạng thái |
| U15 | Hủy khóa | Chưa nạp, telemetry mới khớp | Hủy thành công; sai volume phải chặn |
| U16 | Retry/duplicate | Gửi lại khi kết quả đã ghi | Không ghi trùng hoặc xịt lại |
| U17 | Stale/mismatch | Telemetry cũ hoặc lệch target | Refill/recovery bị chặn |
| U18 | Reports | Lọc theo máy/thời gian | Đơn/command/stock đúng; mock tách rõ |
| U19 | Late RESULT | Sau recovery, gửi kết quả cũ trong test | Không trừ kho tự động lần nữa |
| U20 | Reboot simulator | Tra UUID đã lưu | Evidence còn, dedup không xịt lại |
| U21 | Deploy staging | HTTPS, route reload, MQTT | Smoke test pass trước public |

## 2. Biên bản
Mỗi ca ghi ngày, tester, commit, điều kiện, kết quả thực tế, PASS/FAIL/BLOCKED, ảnh/log và issue. UAT đã quan sát xem testing-document; ca chưa có bằng chứng riêng cần chạy lại. Không dùng database thật cho negative test.


## 3. Phiếu thực thi từng nhóm chức năng

Các phiếu sau là kế hoạch chạy lại sau cleanup, chưa đánh dấu PASS tự động.

### UAT-FR-01: Xác thực và tài khoản

- Actor: Nhân viên và quản trị.
- Chuẩn bị: Tên đăng nhập, mật khẩu; JWT cho thao tác sau đăng nhập. Ghi nhận ID và trạng thái trước test.
- Thực hiện: Kiểm tra tài khoản và mật khẩu; phát token; tải thông tin người dùng; điều hướng đúng role.
- Kỳ vọng: Phiên xác thực, thông tin tài khoản và quyền.
- Negative test: Sai mật khẩu, token hết hạn, tài khoản bị khóa hoặc quyền không phù hợp: từ chối; không cấp quyền từ dữ liệu client.
- Kiểm tra DB/audit: Không trả password hash; kiểm tra tenant khi thao tác user.
- Kết quả thực tế: ______; người test: ______; bằng chứng: ______.

### UAT-FR-02: Quản trị thương hiệu

- Actor: Platform Super Admin; Brand Admin trong phạm vi được cấp.
- Chuẩn bị: Thông tin thương hiệu, tài khoản, role. Ghi nhận ID và trạng thái trước test.
- Thực hiện: Chọn phạm vi; kiểm tra dữ liệu; lưu; tải lại danh sách.
- Kỳ vọng: Bản ghi tenant/user và trạng thái.
- Negative test: Trùng mã hoặc tài khoản, tenant ngoài phạm vi: từ chối.
- Kiểm tra DB/audit: Tenant là ranh giới dữ liệu; không cấp quyền platform tùy ý.
- Kết quả thực tế: ______; người test: ______; bằng chứng: ______.

### UAT-FR-03: Danh mục và thiết bị

- Actor: Quản trị có quyền; Ops theo phạm vi API.
- Chuẩn bị: Địa điểm, SKU, giá, lượng mỗi lượt, máy, khe và sản phẩm. Ghi nhận ID và trạng thái trước test.
- Thực hiện: Kiểm tra liên kết tenant; xác thực giá và dung tích; lưu cấu hình; kiểm tra danh sách.
- Kỳ vọng: Danh mục đã lưu; trạng thái máy/khe.
- Negative test: Sản phẩm/địa điểm đang dùng hoặc dữ liệu không hợp lệ: từ chối thao tác không an toàn.
- Kiểm tra DB/audit: Số khe hiển thị khác khóa chính slot ID; không dùng trạng thái vận hành thay heartbeat.
- Kết quả thực tế: ______; người test: ______; bằng chứng: ______.

### UAT-FR-04: Kiosk catalog

- Actor: Khách kiosk.
- Chuẩn bị: Machine ID, khe lựa chọn. Ghi nhận ID và trạng thái trước test.
- Thực hiện: Tải catalog; chọn sản phẩm; kiểm tra trạng thái; hiển thị giá từ server.
- Kỳ vọng: Danh sách giá, lượng xịt, khả dụng.
- Negative test: Máy offline hoặc khe hết/khóa: chặn mua.
- Kiểm tra DB/audit: Không tin giá từ client; không dùng mock catalog thay backend.
- Kết quả thực tế: ______; người test: ______; bằng chứng: ______.

### UAT-FR-05: Tạo đơn và hết hạn

- Actor: Khách kiosk; quản lý xem đơn.
- Chuẩn bị: Machine ID, slot ID, token đơn khi truy vấn. Ghi nhận ID và trạng thái trước test.
- Thực hiện: Kiểm tra khe; tạo đơn; trả token; poll đến trạng thái kết thúc.
- Kỳ vọng: Đơn hàng và thời hạn thanh toán.
- Negative test: Đơn cạnh tranh, thiếu tồn kho, hết hạn: từ chối hoặc hiển thị trạng thái thích hợp.
- Kiểm tra DB/audit: Không phát lệnh xịt cho đơn chưa được xác nhận thanh toán.
- Kết quả thực tế: ______; người test: ______; bằng chứng: ______.

### UAT-FR-06: Thanh toán mô phỏng

- Actor: Khách kiosk; quản lý theo RBAC.
- Chuẩn bị: Đơn, token, dữ liệu thanh toán demo. Ghi nhận ID và trạng thái trước test.
- Thực hiện: Xác thực phiên và cấu hình demo; xử lý giao dịch; cập nhật trạng thái; theo dõi lệnh.
- Kỳ vọng: Payment và trạng thái đơn.
- Negative test: Sai token, callback trùng, hết hạn hoặc sai số tiền: xử lý theo guard.
- Kiểm tra DB/audit: Không chuyển tiền thật; không tính giao dịch mock là doanh thu thật.
- Kết quả thực tế: ______; người test: ______; bằng chứng: ______.

### UAT-FR-08: Điều khiển xịt

- Actor: Backend và IoT.
- Chuẩn bị: Command UUID, máy, khe, lượng yêu cầu; ACK/RESULT. Ghi nhận ID và trạng thái trước test.
- Thực hiện: Ghi command; dispatch MQTT; nhận ACK/RESULT; xử lý kết quả; cập nhật đơn.
- Kỳ vọng: Trạng thái lệnh, execution, biến động tồn.
- Negative test: Timeout/mất kết nối: giữ UNCERTAIN khi chưa rõ; không tự phát lệnh mới.
- Kiểm tra DB/audit: Kiểm tra định danh, chống xử lý trùng, không trừ kho hai lần.
- Kết quả thực tế: ______; người test: ______; bằng chứng: ______.

### UAT-FR-09: Giám sát và cảnh báo

- Actor: Ops, Brand, Tech, Inventory theo quyền.
- Chuẩn bị: Heartbeat, telemetry, bộ lọc cảnh báo. Ghi nhận ID và trạng thái trước test.
- Thực hiện: Nhận MQTT; lưu dữ liệu; đánh giá offline/tồn kho; hiển thị việc cần xử lý.
- Kỳ vọng: Kết nối, cảnh báo và dữ liệu cảm biến.
- Negative test: Telemetry cũ hoặc sai identity: không dùng làm bằng chứng mới.
- Kiểm tra DB/audit: Tồn kho ghi sổ và cảm biến là hai nguồn cần đối chiếu.
- Kết quả thực tế: ______; người test: ______; bằng chứng: ______.

### UAT-FR-10: Đối soát

- Actor: Quản lý có quyền.
- Chuẩn bị: Order/command ID, bằng chứng và lý do. Ghi nhận ID và trạng thái trước test.
- Thực hiện: Mở sự cố; tra dữ liệu; kiểm tra bằng chứng; xử lý theo trạng thái.
- Kỳ vọng: Quyết định đối soát và audit.
- Negative test: Thiếu bằng chứng: giữ REVIEW/UNCERTAIN; không khẳng định thất bại vì timeout.
- Kiểm tra DB/audit: Không xịt lại để xử lý sự cố cũ.
- Kết quả thực tế: ______; người test: ______; bằng chứng: ______.

### UAT-FR-11: Xác minh kỹ thuật

- Actor: Brand/Ops yêu cầu; Tech được giao; quản lý quyết định.
- Chuẩn bị: Command ID, phiếu, outcome, lượng thực tế, mô tả bằng chứng. Ghi nhận ID và trạng thái trước test.
- Thực hiện: Yêu cầu; phân công; tra UUID; gửi biên bản; duyệt hoặc từ chối.
- Kỳ vọng: Biên bản và quyết định.
- Negative test: Không có local record: ghi UNKNOWN nếu chưa đủ bằng chứng; không dùng Last Result cũ.
- Kiểm tra DB/audit: Tech không tự hoàn tiền; quyết định phải có audit.
- Kết quả thực tế: ______; người test: ______; bằng chứng: ______.

### UAT-FR-12: Hoàn tiền hỗ trợ

- Actor: Ops/Platform với UNKNOWN theo guard.
- Chuẩn bị: Biên bản, payment, quyết định, bằng chứng phục hồi. Ghi nhận ID và trạng thái trước test.
- Thực hiện: Kiểm tra trạng thái và điều kiện; ghi hoàn mock; giữ kết quả vật lý chưa xác định.
- Kỳ vọng: Đơn/payment REFUNDED nếu hợp lệ.
- Negative test: Không đủ điều kiện: không thay đổi tài chính.
- Kiểm tra DB/audit: Không gọi gateway thật; không tự đổi UNCERTAIN thành FAILED.
- Kết quả thực tế: ______; người test: ______; bằng chứng: ______.

### UAT-FR-13: Phục hồi khe

- Actor: Quản lý có quyền.
- Chuẩn bị: Command, máy, telemetry, ledger. Ghi nhận ID và trạng thái trước test.
- Thực hiện: Đưa máy bảo trì; kiểm tra an toàn; đối chiếu dung tích; ghi phục hồi.
- Kỳ vọng: Bản ghi phục hồi và giải phóng khóa khi hợp lệ.
- Negative test: Máy offline, thiếu bằng chứng an toàn hoặc tồn lệch: giữ khóa.
- Kiểm tra DB/audit: Không phát lại lệnh cũ; phục hồi không tự hoàn tiền.
- Kết quả thực tế: ______; người test: ______; bằng chứng: ______.

### UAT-FR-14: Nạp nước hoa có xác minh

- Actor: Inventory Staff, Brand, Ops, Platform theo API.
- Chuẩn bị: Slot ID, lượng bổ sung, sản phẩm và dung tích dự kiến, xác nhận thực tế. Ghi nhận ID và trạng thái trước test.
- Thực hiện: Khóa khe còn nước; nạp thực tế; lấy telemetry mới; xác nhận; ghi sổ và mở bán.
- Kỳ vọng: Phiếu refill, tồn kho và trạng thái khe.
- Negative test: Telemetry cũ/lệch, vượt sức chứa, đơn đang chạy hoặc request timeout: không tự nạp lại.
- Kiểm tra DB/audit: DISABLED + audit marker; khe EMPTY đã chặn bán; hủy khóa chỉ khi chưa nạp và có bằng chứng phù hợp.
- Kết quả thực tế: ______; người test: ______; bằng chứng: ______.

### UAT-FR-15: Bảo trì

- Actor: Ops và Tech được phân công.
- Chuẩn bị: Máy, nội dung phiếu, người được giao, nhật ký. Ghi nhận ID và trạng thái trước test.
- Thực hiện: Ops tạo/phân công; Tech thực hiện và ghi log; Ops nghiệm thu.
- Kỳ vọng: Phiếu bảo trì và lịch sử.
- Negative test: Sai người hoặc trạng thái không cho phép: từ chối.
- Kiểm tra DB/audit: Không tạo phiếu kỹ thuật chỉ vì lỗi thanh toán.
- Kết quả thực tế: ______; người test: ______; bằng chứng: ______.

### UAT-FR-16: Việc cần xử lý

- Actor: Brand, Ops, Tech, Inventory.
- Chuẩn bị: Phiên người dùng và trạng thái nghiệp vụ. Ghi nhận ID và trạng thái trước test.
- Thực hiện: Tải danh sách; mở liên kết; xử lý; làm mới.
- Kỳ vọng: Danh sách công việc theo vai trò.
- Negative test: Việc không còn đủ điều kiện biến mất sau refresh.
- Kiểm tra DB/audit: Không phải lịch sử notification đã đọc; polling mỗi phút.
- Kết quả thực tế: ______; người test: ______; bằng chứng: ______.

### UAT-FR-17: Dashboard và báo cáo

- Actor: Quản lý theo phạm vi quyền.
- Chuẩn bị: Khoảng ngày, tenant, máy, địa điểm theo API. Ghi nhận ID và trạng thái trước test.
- Thực hiện: Chọn bộ lọc; truy vấn; xem số liệu; đối chiếu giao dịch.
- Kỳ vọng: Số liệu tổng hợp và chi tiết.
- Negative test: Phạm vi sai hoặc bộ lọc không hợp lệ: từ chối/hiển thị phù hợp.
- Kiểm tra DB/audit: Phân biệt tiền mock, đơn hoàn tiền và doanh thu thật.
- Kết quả thực tế: ______; người test: ______; bằng chứng: ______.
