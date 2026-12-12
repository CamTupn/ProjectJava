# ScentStation Database

21 bảng MySQL; thiết kế và DDL được mô tả trong [database-design](../docs/database-design.md).

- `schema.sql`: chạy cho DB local mới `scentstation`.
- `seed.sql`: dữ liệu demo, chỉ chạy khi đã xác nhận môi trường và backup.
- `migrations/`: nâng cấp bản cũ; xem nội dung trước khi áp dụng.
- Cloud dùng schema `main` theo URL được cấp, không chạy nguyên script có USE scentstation.
- Integration tự tạo MySQL 8.4 container tạm và nạp fixture; không cần DB test cố định.

Kiểm tra số bảng:
```sql
SELECT COUNT(*) FROM information_schema.tables
WHERE table_schema = 'scentstation' AND table_type = 'BASE TABLE';
```
Kết quả kỳ vọng: 21. Cleanup chỉ xóa DDL lặp nguyên văn trong file; không cần chạy ALTER/DROP trên DB hiện có. Xem [installation-guide](../docs/installation-guide.md).
