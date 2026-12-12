# Yêu cầu người dùng (URS)

> Mốc tài liệu: source sau merge `85d0d67`, ngày 12/12/2026. Thanh toán hiện là mô phỏng; chưa xác nhận deploy ứng dụng cloud. Các kết quả kiểm thử là kết quả do nhóm cung cấp trước khi dọn source.

## 1. Bối cảnh và mục tiêu
ScentStation là nền tảng quản lý nhiều thương hiệu máy trải nghiệm nước hoa. Khách tại kiosk chọn hương, xem giá và thực hiện một lượt xịt; nhân viên quản lý vận hành, kỹ thuật và tồn kho theo vai trò. Hệ thống phải phân biệt kết quả giao dịch tài chính với kết quả vật lý của lệnh xịt.

## 2. Nhóm người dùng
| Vai trò | Nhu cầu chính |
|---|---|
| Platform Super Admin | Quản trị tenant, tài khoản và giám sát toàn hệ thống |
| Brand Admin | Quản trị cấu hình thương hiệu, xem báo cáo, giám sát sự cố và yêu cầu xác minh khi cần |
| Operations Manager | Điều phối vận hành, tạo/phân công/nghiệm thu bảo trì, xử lý đơn và cảnh báo |
| Technician | Kiểm tra thiết bị, thực hiện công việc được giao, cung cấp bằng chứng kỹ thuật |
| Inventory Staff | Theo dõi tồn kho, khóa khe, nạp hàng và ghi nhận có xác minh |
| Khách kiosk | Chọn nước hoa, thanh toán mô phỏng, nhận kết quả hoặc mã hỗ trợ |

## 3. Nhu cầu nghiệp vụ
| ID | Yêu cầu | Tiêu chí chấp nhận |
|---|---|---|
| UR-01 | Đăng nhập và phân quyền | Đúng trang theo role; truy cập trái quyền bị từ chối |
| UR-02 | Quản lý danh mục | Cấu hình địa điểm, sản phẩm, máy, khe theo tenant |
| UR-03 | Mua lượt xịt | Giá/lượng lấy từ backend; khe không khả dụng không bán |
| UR-04 | Nhận kết quả thật từ thiết bị | Không báo thành công chỉ vì thanh toán thành công |
| UR-05 | Xử lý sự cố | Không phát lại lệnh chưa rõ; có mã hỗ trợ, bằng chứng và lịch sử |
| UR-06 | Điều phối công việc | Ops phân công Tech; Brand giám sát; thông báo theo trạng thái |
| UR-07 | Nạp hàng an toàn | Khóa riêng khe còn nước; đo lại, ghi sổ, mở bán khi hợp lệ |
| UR-08 | Báo cáo | Theo dõi đơn, lệnh, tồn kho, cảnh báo; phân biệt tiền mô phỏng |

## 4. Ngoài phạm vi hiện tại
Gateway tiền thật, hoàn tiền thật, phần cứng ESP32 vật lý đã nghiệm thu, triển khai cloud hoàn chỉnh và SLA production chưa được xác nhận.


## 5. Use case chi tiết

### UC-01: Xác thực và tài khoản

**Người dùng:** Nhân viên và quản trị.

**Mục tiêu:** Phiên xác thực, thông tin tài khoản và quyền.

**Điều kiện/đầu vào:** Tên đăng nhập, mật khẩu; JWT cho thao tác sau đăng nhập.

**Thao tác:** Kiểm tra tài khoản và mật khẩu; phát token; tải thông tin người dùng; điều hướng đúng role.

**Tình huống thay thế:** Sai mật khẩu, token hết hạn, tài khoản bị khóa hoặc quyền không phù hợp: từ chối; không cấp quyền từ dữ liệu client.

**Chấp nhận:** Không trả password hash; kiểm tra tenant khi thao tác user.

### UC-02: Quản trị thương hiệu

**Người dùng:** Platform Super Admin; Brand Admin trong phạm vi được cấp.

**Mục tiêu:** Bản ghi tenant/user và trạng thái.

**Điều kiện/đầu vào:** Thông tin thương hiệu, tài khoản, role.

**Thao tác:** Chọn phạm vi; kiểm tra dữ liệu; lưu; tải lại danh sách.

**Tình huống thay thế:** Trùng mã hoặc tài khoản, tenant ngoài phạm vi: từ chối.

**Chấp nhận:** Tenant là ranh giới dữ liệu; không cấp quyền platform tùy ý.

### UC-03: Danh mục và thiết bị

**Người dùng:** Quản trị có quyền; Ops theo phạm vi API.

**Mục tiêu:** Danh mục đã lưu; trạng thái máy/khe.

**Điều kiện/đầu vào:** Địa điểm, SKU, giá, lượng mỗi lượt, máy, khe và sản phẩm.

**Thao tác:** Kiểm tra liên kết tenant; xác thực giá và dung tích; lưu cấu hình; kiểm tra danh sách.

**Tình huống thay thế:** Sản phẩm/địa điểm đang dùng hoặc dữ liệu không hợp lệ: từ chối thao tác không an toàn.

**Chấp nhận:** Số khe hiển thị khác khóa chính slot ID; không dùng trạng thái vận hành thay heartbeat.

### UC-04: Kiosk catalog

**Người dùng:** Khách kiosk.

**Mục tiêu:** Danh sách giá, lượng xịt, khả dụng.

**Điều kiện/đầu vào:** Machine ID, khe lựa chọn.

**Thao tác:** Tải catalog; chọn sản phẩm; kiểm tra trạng thái; hiển thị giá từ server.

**Tình huống thay thế:** Máy offline hoặc khe hết/khóa: chặn mua.

**Chấp nhận:** Không tin giá từ client; không dùng mock catalog thay backend.

### UC-05: Tạo đơn và hết hạn

**Người dùng:** Khách kiosk; quản lý xem đơn.

**Mục tiêu:** Đơn hàng và thời hạn thanh toán.

**Điều kiện/đầu vào:** Machine ID, slot ID, token đơn khi truy vấn.

**Thao tác:** Kiểm tra khe; tạo đơn; trả token; poll đến trạng thái kết thúc.

**Tình huống thay thế:** Đơn cạnh tranh, thiếu tồn kho, hết hạn: từ chối hoặc hiển thị trạng thái thích hợp.

**Chấp nhận:** Không phát lệnh xịt cho đơn chưa được xác nhận thanh toán.

### UC-06: Thanh toán mô phỏng

**Người dùng:** Khách kiosk; quản lý theo RBAC.

**Mục tiêu:** Payment và trạng thái đơn.

**Điều kiện/đầu vào:** Đơn, token, dữ liệu thanh toán demo.

**Thao tác:** Xác thực phiên và cấu hình demo; xử lý giao dịch; cập nhật trạng thái; theo dõi lệnh.

**Tình huống thay thế:** Sai token, callback trùng, hết hạn hoặc sai số tiền: xử lý theo guard.

**Chấp nhận:** Không chuyển tiền thật; không tính giao dịch mock là doanh thu thật.

### UC-08: Điều khiển xịt

**Người dùng:** Backend và IoT.

**Mục tiêu:** Trạng thái lệnh, execution, biến động tồn.

**Điều kiện/đầu vào:** Command UUID, máy, khe, lượng yêu cầu; ACK/RESULT.

**Thao tác:** Ghi command; dispatch MQTT; nhận ACK/RESULT; xử lý kết quả; cập nhật đơn.

**Tình huống thay thế:** Timeout/mất kết nối: giữ UNCERTAIN khi chưa rõ; không tự phát lệnh mới.

**Chấp nhận:** Kiểm tra định danh, chống xử lý trùng, không trừ kho hai lần.

### UC-09: Giám sát và cảnh báo

**Người dùng:** Ops, Brand, Tech, Inventory theo quyền.

**Mục tiêu:** Kết nối, cảnh báo và dữ liệu cảm biến.

**Điều kiện/đầu vào:** Heartbeat, telemetry, bộ lọc cảnh báo.

**Thao tác:** Nhận MQTT; lưu dữ liệu; đánh giá offline/tồn kho; hiển thị việc cần xử lý.

**Tình huống thay thế:** Telemetry cũ hoặc sai identity: không dùng làm bằng chứng mới.

**Chấp nhận:** Tồn kho ghi sổ và cảm biến là hai nguồn cần đối chiếu.

### UC-10: Đối soát

**Người dùng:** Quản lý có quyền.

**Mục tiêu:** Quyết định đối soát và audit.

**Điều kiện/đầu vào:** Order/command ID, bằng chứng và lý do.

**Thao tác:** Mở sự cố; tra dữ liệu; kiểm tra bằng chứng; xử lý theo trạng thái.

**Tình huống thay thế:** Thiếu bằng chứng: giữ REVIEW/UNCERTAIN; không khẳng định thất bại vì timeout.

**Chấp nhận:** Không xịt lại để xử lý sự cố cũ.

### UC-11: Xác minh kỹ thuật

**Người dùng:** Brand/Ops yêu cầu; Tech được giao; quản lý quyết định.

**Mục tiêu:** Biên bản và quyết định.

**Điều kiện/đầu vào:** Command ID, phiếu, outcome, lượng thực tế, mô tả bằng chứng.

**Thao tác:** Yêu cầu; phân công; tra UUID; gửi biên bản; duyệt hoặc từ chối.

**Tình huống thay thế:** Không có local record: ghi UNKNOWN nếu chưa đủ bằng chứng; không dùng Last Result cũ.

**Chấp nhận:** Tech không tự hoàn tiền; quyết định phải có audit.

### UC-12: Hoàn tiền hỗ trợ

**Người dùng:** Ops/Platform với UNKNOWN theo guard.

**Mục tiêu:** Đơn/payment REFUNDED nếu hợp lệ.

**Điều kiện/đầu vào:** Biên bản, payment, quyết định, bằng chứng phục hồi.

**Thao tác:** Kiểm tra trạng thái và điều kiện; ghi hoàn mock; giữ kết quả vật lý chưa xác định.

**Tình huống thay thế:** Không đủ điều kiện: không thay đổi tài chính.

**Chấp nhận:** Không gọi gateway thật; không tự đổi UNCERTAIN thành FAILED.

### UC-13: Phục hồi khe

**Người dùng:** Quản lý có quyền.

**Mục tiêu:** Bản ghi phục hồi và giải phóng khóa khi hợp lệ.

**Điều kiện/đầu vào:** Command, máy, telemetry, ledger.

**Thao tác:** Đưa máy bảo trì; kiểm tra an toàn; đối chiếu dung tích; ghi phục hồi.

**Tình huống thay thế:** Máy offline, thiếu bằng chứng an toàn hoặc tồn lệch: giữ khóa.

**Chấp nhận:** Không phát lại lệnh cũ; phục hồi không tự hoàn tiền.

### UC-14: Nạp nước hoa có xác minh

**Người dùng:** Inventory Staff, Brand, Ops, Platform theo API.

**Mục tiêu:** Phiếu refill, tồn kho và trạng thái khe.

**Điều kiện/đầu vào:** Slot ID, lượng bổ sung, sản phẩm và dung tích dự kiến, xác nhận thực tế.

**Thao tác:** Khóa khe còn nước; nạp thực tế; lấy telemetry mới; xác nhận; ghi sổ và mở bán.

**Tình huống thay thế:** Telemetry cũ/lệch, vượt sức chứa, đơn đang chạy hoặc request timeout: không tự nạp lại.

**Chấp nhận:** DISABLED + audit marker; khe EMPTY đã chặn bán; hủy khóa chỉ khi chưa nạp và có bằng chứng phù hợp.

### UC-15: Bảo trì

**Người dùng:** Ops và Tech được phân công.

**Mục tiêu:** Phiếu bảo trì và lịch sử.

**Điều kiện/đầu vào:** Máy, nội dung phiếu, người được giao, nhật ký.

**Thao tác:** Ops tạo/phân công; Tech thực hiện và ghi log; Ops nghiệm thu.

**Tình huống thay thế:** Sai người hoặc trạng thái không cho phép: từ chối.

**Chấp nhận:** Không tạo phiếu kỹ thuật chỉ vì lỗi thanh toán.

### UC-16: Việc cần xử lý

**Người dùng:** Brand, Ops, Tech, Inventory.

**Mục tiêu:** Danh sách công việc theo vai trò.

**Điều kiện/đầu vào:** Phiên người dùng và trạng thái nghiệp vụ.

**Thao tác:** Tải danh sách; mở liên kết; xử lý; làm mới.

**Tình huống thay thế:** Việc không còn đủ điều kiện biến mất sau refresh.

**Chấp nhận:** Không phải lịch sử notification đã đọc; polling mỗi phút.

### UC-17: Dashboard và báo cáo

**Người dùng:** Quản lý theo phạm vi quyền.

**Mục tiêu:** Số liệu tổng hợp và chi tiết.

**Điều kiện/đầu vào:** Khoảng ngày, tenant, máy, địa điểm theo API.

**Thao tác:** Chọn bộ lọc; truy vấn; xem số liệu; đối chiếu giao dịch.

**Tình huống thay thế:** Phạm vi sai hoặc bộ lọc không hợp lệ: từ chối/hiển thị phù hợp.

**Chấp nhận:** Phân biệt tiền mock, đơn hoàn tiền và doanh thu thật.
