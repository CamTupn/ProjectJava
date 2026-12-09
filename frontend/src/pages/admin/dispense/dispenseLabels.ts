import type { DispenseStatus } from '../../../types/dispenseApiTypes'
export const dispenseLabels: Record<DispenseStatus, { vi: string; en: string; style: string }> = {
  PENDING: { vi: 'Chờ gửi', en: 'Pending', style: 'bg-amber-50 text-amber-700' },
  SENT: { vi: 'Đã gửi', en: 'Sent', style: 'bg-blue-50 text-blue-700' },
  ACKNOWLEDGED: { vi: 'Đã tiếp nhận', en: 'Acknowledged', style: 'bg-indigo-50 text-indigo-700' },
  SUCCESS: { vi: 'Thành công', en: 'Success', style: 'bg-green-50 text-green-700' },
  FAILED: { vi: 'Thất bại', en: 'Failed', style: 'bg-red-50 text-red-700' },
  UNCERTAIN: { vi: 'Cần đối soát', en: 'Requires review', style: 'bg-orange-50 text-orange-700' },
  CANCELLED: { vi: 'Đã hủy', en: 'Cancelled', style: 'bg-gray-100 text-gray-600' },
}

export const statusDescriptions: Record<DispenseStatus, {vi: string; en: string}> = {
 PENDING: {vi:'Lệnh đã tạo, đang chờ gửi đến thiết bị.',en:'Command created, awaiting dispatch.'},
 SENT: {vi:'Lệnh đã gửi, đang chờ thiết bị xác nhận.',en:'Command sent, awaiting device acknowledgement.'},
 ACKNOWLEDGED: {vi:'Thiết bị đã nhận lệnh, chưa có kết quả xịt.',en:'Device acknowledged the command; execution result pending.'},
 SUCCESS: {vi:'Thiết bị xác nhận xịt thành công.',en:'Device confirmed successful dispensing.'},
 FAILED: {vi:'Thiết bị xác nhận thực thi thất bại.',en:'Device confirmed execution failure.'},
 UNCERTAIN: {vi:'Chưa xác định kết quả xịt. Không tự gửi lại lệnh.',en:'Outcome uncertain. Do not resend automatically.'},
 CANCELLED: {vi:'Lệnh đã bị hủy.',en:'Command cancelled.'},
}
export const errorDescriptions: Record<string, {vi:string; en:string}> = {
 EMPTY_SLOT: {vi:'Khe chứa đã hết nước hoa.',en:'The cartridge is empty.'},
 DEVICE_ERROR: {vi:'Thiết bị gặp lỗi khi thực thi.',en:'Device execution error.'},
 TIMEOUT: {vi:'Quá thời gian chờ phản hồi.',en:'Response timeout.'},
 PUBLISH_UNCERTAIN: {vi:'Chưa xác nhận được việc gửi lệnh.',en:'Command delivery uncertain.'},
 PENDING_CANCELLED: {vi:'Lệnh chờ gửi đã bị hủy.',en:'Pending command cancelled.'},
}
export const statusGroups = [
 {id:'processing',vi:'Đang xử lý',en:'Processing',statuses:['PENDING','SENT','ACKNOWLEDGED']},
 {id:'success',vi:'Thành công',en:'Successful',statuses:['SUCCESS']},
 {id:'attention',vi:'Cần xử lý',en:'Needs attention',statuses:['FAILED','UNCERTAIN']},
 {id:'cancelled',vi:'Đã hủy',en:'Cancelled',statuses:['CANCELLED']},
]
