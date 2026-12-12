# ScentStation Frontend

React + TypeScript + Vite + Tailwind, các dashboard theo vai trò và Kiosk. API service dùng backend, không dùng danh mục mock để thay kết quả thiết bị.

## Run
```powershell
npm ci
npm run dev
```
Tạo `.env` từ `.env.example` nếu chưa có; đặt machine ID/code đúng DB, API base `/api/v1`. Backend cần chạy 8080, Vite 5173; proxy chỉ dùng dev.

## Routes
`/admin`, `/tenant-admin/dashboard`, `/operations/dashboard`, `/technician/dashboard`, `/inventory/dashboard`, `/kiosk/fragrances`. Chi tiết role xem [user-manual](../docs/user-manual.md). Work inbox cập nhật mỗi phút; kiosk poll trạng thái đơn. Không coi ẩn nút là bảo mật.

## Check
```powershell
npm run lint
npm run build
```
Build sinh `dist/`; SPA hosting cần fallback và reverse proxy API. Cảnh báo chunk lớn/dynamic import chưa được xử lý trong cleanup. Xem [deployment-guide](../docs/deployment-guide.md).
