# Hướng dẫn sử dụng

> Mốc tài liệu: source sau merge `85d0d67`, ngày 12/12/2026. Thanh toán hiện là mô phỏng; chưa xác nhận deploy ứng dụng cloud. Các kết quả kiểm thử là kết quả do nhóm cung cấp trước khi dọn source.

## 1. Khách kiosk
Mở `/kiosk/fragrances`, tìm/chọn hương, xem giá/lượng xịt. Mua ngay khi khả dụng; thực hiện thanh toán thử nghiệm. Chờ trạng thái thiết bị. Nếu chưa xác định, lưu mã hỗ trợ và kết thúc, không thanh toán lại đơn cũ. Đơn hết hạn thì tạo đơn mới nếu muốn.

## 2. Platform Super Admin
Đăng nhập vào `/admin`, quản lý thương hiệu, users, danh mục, máy và dữ liệu tổng quan theo quyền. Kiểm tra tenant đúng trước thao tác; không sửa trực tiếp trạng thái tài chính từ DB.

## 3. Brand Admin
`/tenant-admin/dashboard`: xem tổng quan, quản trị tài khoản/danh mục/khe, xem đơn, thanh toán, lệnh xịt, báo cáo, cảnh báo. Chuông hiển thị việc giám sát. Khi Ops chưa xử lý đơn REVIEW, mở chi tiết → Xử lý sự cố → Yêu cầu xác minh; không tạo phiếu bảo trì thường. Xem tiến độ, biên bản và lịch sử. Có thể nạp hàng qua Nạp hàng theo quyền.

## 4. Operations Manager
`/operations/dashboard`: theo dõi máy/cảnh báo/đơn. Chuông → mở đúng việc; tạo phiếu bảo trì thường hoặc yêu cầu xác minh từ đơn; phân công Tech. Sau Tech gửi bằng chứng, mở đơn/lệnh, xem biên bản, duyệt/từ chối đúng kết quả; nghiệm thu/đóng phiếu khi phù hợp. Khi phục hồi UNKNOWN, giữ máy online trong MAINTENANCE đến khi xử lý xong, không phát lại lệnh.

## 5. Technician
`/technician/dashboard`: nhận việc, mở phiếu được giao, bắt đầu, kiểm tra thiết bị. Với đối soát, copy UUID chính xác của lệnh từ chi tiết, tra SQLite bằng Lookup command evidence; kiểm tra máy/khe/lượng/thời gian. Ghi SUCCESS/FAILED/UNKNOWN hoặc outcome phù hợp với bằng chứng; không suy đoán chỉ vì timeout. Gửi biên bản và ghi log; Ops quyết định.

## 6. Inventory Staff
`/inventory/dashboard`: mở cảnh báo EMPTY/LOW_STOCK, chọn khe đúng. Khe còn nước khóa trước khi nạp; khe rỗng đã chặn mua. Nạp đúng lượng vào simulator/hardware; kiểm tra telemetry mới, xác nhận, ghi nhận và mở bán lại. Xem lịch sử; nếu request lỗi không nạp lần nữa ngay. Hủy khóa chỉ khi chưa thay đổi dung tích.

## 7. Đọc báo cáo
Lọc thời gian, địa điểm, máy; xem trạng thái đơn, lệnh và tồn kho. Tiền mô phỏng không phải doanh thu thật. Số liệu tổng quan có thể khác danh sách đã lọc; kiểm tra phạm vi ghi trên UI. Làm mới khi trạng thái mới chưa xuất hiện.


## 8. Ví dụ thao tác nạp Lavender
Máy demo SCENT-M001, khe hiển thị 4, Slot ID 23 (ID phụ thuộc DB). Nếu tồn ghi sổ và thiết bị đều 0 ml, khe EMPTY đã chặn bán. Nạp 0.5 ml trên simulator đúng ID; nhập 0.5 ml trên trang nạp; kiểm tra telemetry mới bằng 0.5 ml; xác nhận và ghi nhận. Kiểm tra lịch sử và Kiosk. Với khe còn 0.3 ml, khóa khe trước; bổ sung 0.2 ml để đạt 0.5 ml, không nhập 0.5 ml vào trường lượng bổ sung. Nếu telemetry không khớp, giữ khe không bán và kiểm tra thiết bị.

## 9. Ví dụ xử lý đơn #14
Đơn Velvet Rose 7.000 đ, command #9 từng không có bản ghi SQLite theo UUID. Biên bản UNKNOWN là lựa chọn phù hợp khi không đủ bằng chứng. Ops đưa máy bảo trì, kiểm tra phục hồi và duyệt hoàn mock nếu đủ điều kiện. Kết quả đã quan sát: order/payment REFUNDED, command UNCERTAIN. Không thao tác lại đơn #14 chỉ để demo; dùng đơn mới trong môi trường kiểm thử.

## 10. Khi giao diện báo lỗi kết nối
Không bấm lại liên tục khi thao tác đã gửi. Làm mới trang, kiểm tra lịch sử nghiệp vụ và trạng thái trên server. Nếu giao dịch đã được ghi nhận, không gửi lại hoặc bổ sung vật lý lần nữa. Nếu chưa rõ, giữ trạng thái khóa và báo người phụ trách.
