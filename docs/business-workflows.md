# Luồng nghiệp vụ và xử lý sự cố

> Mốc tài liệu: source sau merge `85d0d67`, ngày 12/12/2026. Thanh toán hiện là mô phỏng; chưa xác nhận deploy ứng dụng cloud. Các kết quả kiểm thử là kết quả do nhóm cung cấp trước khi dọn source.

## 1. Mua lượt xịt
Catalog → chọn khe khả dụng → tạo đơn → mock payment → command MQTT → ACK/RESULT → poll kết quả. Hết hạn trước thanh toán thì không xịt; nếu kết quả chưa rõ hiển thị mã hỗ trợ, không yêu cầu khách thanh toán/xịt lại.

## 2. Điều phối đối soát
```mermaid
flowchart TD
 A[Đơn REVIEW] --> B[Ops nhận việc / Brand giám sát]
 B --> C[Yêu cầu xác minh nếu cần]
 C --> D[Ops phân công Tech]
 D --> E[Tech tra UUID và gửi biên bản]
 E --> F[Ops xem xét quyết định]
 F --> G[Chốt kết quả có bằng chứng]
 F --> H[UNKNOWN: phục hồi an toàn và xem xét hoàn mock]
 G --> I[Ops nghiệm thu / đóng phiếu]
 H --> I
```
Brand chỉ yêu cầu phiếu xác minh từ đơn/lệnh, không tạo phiếu bảo trì thường. Ops có thể tạo yêu cầu trực tiếp, tạo phiếu định kỳ, phân công, nghiệm thu. Tech làm phiếu được giao; không quyết định hoàn tiền. Work inbox lấy trạng thái thực, Brand giám sát, Ops bỏ mục đang chờ kỹ thuật, Tech nhận việc, Inventory nhận cảnh báo kho. Sau gửi biên bản cần kiểm tra lại phiếu/biên bản và thông báo; đóng phiếu là bước riêng nếu UI còn yêu cầu.

## 3. Ma trận sự cố
| Tình huống | Bằng chứng | Xử lý |
|---|---|---|
| NORMAL | RESULT SUCCESS | DISPENSED, giảm đúng lượng một lần |
| DEVICE_ERROR | FAILED, actual 0 | Xử lý payment mock theo điều kiện, không giảm tồn |
| TIMEOUT_BEFORE_DISPENSE | Local FAILED, actual 0 | REVIEW trước; xác minh, xử lý thất bại/hoàn mock nếu hợp lệ |
| TIMEOUT_AFTER_DISPENSE | Local SUCCESS, actual đủ | REVIEW trước; xác minh rồi hoàn thành, không xịt lại |
| OFFLINE | Có thể không có local record | Không dùng Last Result cũ; UNKNOWN nếu chưa đủ bằng chứng |
| EXPIRED | Chưa thanh toán | Không xịt, tạo đơn mới nếu muốn |
| EMPTY | Backend/simulator 0 | Chặn mua, cảnh báo kho, refill |

## 4. UNKNOWN và phục hồi khe
Đặt máy MAINTENANCE, đảm bảo ONLINE, đúng UUID, không có command chạy/chờ có thể thực thi lại, kiểm tra dedup và tồn kho thực tế. Đối chiếu telemetry mới với ledger. Ghi phục hồi theo lệnh; nếu không đủ an toàn thì giữ khóa. Sau ghi phục hồi, order vẫn REVIEW. Ops/Platform có thể duyệt biên bản UNKNOWN và hoàn toàn bộ mock nếu thỏa guard (một payment SUCCESS, đúng amount/currency/thời điểm, không có terminal evidence, máy vẫn ONLINE/MAINTENANCE). Order/payment REFUNDED, command UNCERTAIN, tồn kho giữ nguyên. Sau kiểm tra mới đưa máy ACTIVE. Đây không phải khẳng định đã/không xịt.

## 5. Nạp hàng
Khe rỗng đã chặn bán; khe còn nước khóa riêng bằng nút khóa nạp (DISABLED + audit). Không khóa cả máy chỉ vì nạp. Backend kiểm tra máy online, product, active order, unreconciled command, trạng thái khe. Tại thiết bị nạp đúng khe; simulator nhập **Slot ID** từ database, không nhập nhầm số khe hiển thị. Chờ telemetry mới ≤60 giây và khớp chính xác tổng dự kiến; xác nhận, ghi nhận và mở bán lại. Hủy khóa chỉ khi chưa nạp và telemetry mới khớp ledger. Nếu POST timeout, xem lịch sử trước khi gửi lại. Không dùng Refill All gây lệch các khe khác.


## 6. Sequence — xác minh và hoàn tiền UNKNOWN
```mermaid
sequenceDiagram
 actor O as Ops
 actor T as Technician
 participant B as Backend
 participant D as MySQL
 participant S as Simulator
 O->>B: Yêu cầu xác minh và phân công
 T->>S: Lookup command UUID (read-only)
 S-->>T: Local evidence hoặc không có bản ghi
 T->>B: Gửi biên bản UNKNOWN
 O->>B: Chuyển máy MAINTENANCE
 O->>B: Kiểm tra điều kiện phục hồi
 B->>D: Đối chiếu ledger, telemetry, command
 O->>B: Ghi nhận phục hồi nếu an toàn
 O->>B: Duyệt hoàn tiền hỗ trợ
 B->>D: Ghi REFUNDED và audit; giữ UNCERTAIN
 B-->>O: Kết quả
```
## 7. Sequence — nạp khe còn nước
```mermaid
sequenceDiagram
 actor N as Inventory / Brand / Ops
 participant B as Backend
 participant D as MySQL
 participant I as Thiết bị
 N->>B: Khóa khe nạp
 B->>D: Kiểm tra giao dịch; DISABLED + audit
 N->>I: Bổ sung đúng lượng thực tế
 I-->>B: Telemetry mới
 N->>B: Đọc evidence
 N->>B: Ghi nhận nạp
 B->>D: Xác minh và cập nhật tồn, refill, mở bán
 B-->>N: Kết quả ghi nhận
```
## 8. State machine — các nhánh chính đã quan sát
```mermaid
stateDiagram-v2
 state "Chờ thanh toán" as Waiting
 [*] --> Waiting
 Waiting --> EXPIRED: Hết hạn
 Waiting --> Paid: Thanh toán thành công
 Paid --> DISPENSED: Kết quả xịt thành công
 Paid --> REVIEW: Kết quả chưa rõ
 REVIEW --> DISPENSED: Bằng chứng đủ xác nhận thành công
 REVIEW --> REFUNDED: Hoàn mock theo guard
```
Sơ đồ trên mô tả nghiệp vụ rút gọn, không phải toàn bộ enum hay bảng transition code. REFUNDED không xác nhận lượng xịt thực tế. Khi kết quả vật lý UNKNOWN, command có thể vẫn UNCERTAIN.
