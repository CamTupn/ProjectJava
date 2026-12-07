import { useManagementLanguage } from '../../../i18n/useManagementLanguage'
import { useRef, useState } from 'react'
import type { ReactNode, ElementType } from 'react'
import {
  Store,
  Clock,
  Droplets,
  Bell,
  Save,
  Upload,
  CheckCircle2,
  RotateCcw,
  AlertCircle,
} from 'lucide-react'

interface BrandSettings {
  name: string
  description: string
  email: string
  phone: string
  address: string
  logo: string
  openingTime: string
  closingTime: string
  sprayDuration: number
  sprayVolume: number
  lowStockAlert: boolean
  offlineAlert: boolean
  orderAlert: boolean
  completedOrderAlert: boolean
}

const STORAGE_KEY = 'scentstation_brand_settings'

const initialSettings: BrandSettings = {
  name: 'ScentStation Demo',
  description: 'Thương hiệu nước hoa trải nghiệm thông minh',
  email: 'contact@scentstation.vn',
  phone: '0901234567',
  address: 'TP. Hồ Chí Minh, Việt Nam',
  logo: '',
  openingTime: '08:00',
  closingTime: '22:00',
  sprayDuration: 2,
  sprayVolume: 0.15,
  lowStockAlert: true,
  offlineAlert: true,
  orderAlert: true,
  completedOrderAlert: false,
}

function loadSettings(): BrandSettings {
  try {
    const saved = localStorage.getItem(STORAGE_KEY)
    return saved
      ? { ...initialSettings, ...JSON.parse(saved) }
      : initialSettings
  } catch {
    return initialSettings
  }
}

function InputField({
  label,
  value,
  onChange,
  placeholder,
  type = 'text',
  min,
  step,
}: {
  label: string
  value: string
  onChange: (value: string) => void
  placeholder?: string
  type?: string
  min?: number
  step?: number
}) {
  return (
    <div>
      <label className="mb-2 block text-sm font-medium text-[#514b60]">
        {label}
      </label>
      <input
        type={type}
        value={value}
        min={min}
        step={step}
        placeholder={placeholder}
        onChange={(e) => onChange(e.target.value)}
        className="w-full rounded-xl border border-[#e5e4f5] bg-white px-4 py-3 text-sm outline-none transition focus:border-[#5865f2] focus:ring-2 focus:ring-[#eef0ff]"
      />
    </div>
  )
}

function SettingSection({
  title,
  description,
  icon: Icon,
  children,
}: {
  title: string
  description: string
  icon: ElementType
  children: ReactNode
}) {
  return (
    <section className="rounded-2xl border border-[#e5e4f5] bg-white p-6 shadow-sm">
      <div className="mb-6 flex items-center gap-3">
        <div className="rounded-xl bg-[#eef0ff] p-3 text-[#5865f2]">
          <Icon size={21} />
        </div>
        <div>
          <h2 className="font-bold text-[#302720]">{title}</h2>
          <p className="mt-1 text-sm text-[#95877c]">{description}</p>
        </div>
      </div>
      {children}
    </section>
  )
}

function Toggle({
  checked,
  onChange,
}: {
  checked: boolean
  onChange: (value: boolean) => void
}) {
  return (
    <button
      type="button"
      role="switch"
      aria-checked={checked}
      onClick={() => onChange(!checked)}
      className={`relative h-6 w-11 shrink-0 rounded-full transition ${
        checked ? 'bg-[#5865f2]' : 'bg-gray-300'
      }`}
    >
      <span
        className={`absolute top-1 h-4 w-4 rounded-full bg-white transition ${
          checked ? 'left-6' : 'left-1'
        }`}
      />
    </button>
  )
}

export default function SettingsPage() {
  const [language] = useManagementLanguage()
  const vi = language === 'vi'

  const [settings, setSettings] = useState<BrandSettings>(loadSettings)
  const [saved, setSaved] = useState(false)
  const [error, setError] = useState('')
  const fileInputRef = useRef<HTMLInputElement>(null)

  const updateField = <K extends keyof BrandSettings>(
    key: K,
    value: BrandSettings[K],
  ) => {
    setSettings((prev) => ({ ...prev, [key]: value }))
    setSaved(false)
    setError('')
  }

  const handleLogoUpload = (file?: File) => {
    if (!file) return

    if (!['image/png', 'image/jpeg', 'image/svg+xml'].includes(file.type)) {
      setError((vi ? "Vui lòng chọn file PNG, JPG hoặc SVG." : "Please select a PNG, JPG or SVG file."))
      return
    }

    if (file.size > 2 * 1024 * 1024) {
      setError((vi ? "Logo không được vượt quá 2MB." : "Logo must not exceed 2 MB."))
      return
    }

    const reader = new FileReader()
    reader.onload = () => {
      updateField('logo', String(reader.result))
    }
    reader.readAsDataURL(file)
  }

  const handleSave = () => {
    if (!settings.name.trim()) {
      setError((vi ? "Vui lòng nhập tên thương hiệu." : "Please enter a brand name."))
      return
    }

    if (!settings.email.trim() || !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(settings.email)) {
      setError((vi ? "Email liên hệ không hợp lệ." : "Invalid contact email."))
      return
    }

    if (settings.sprayDuration <= 0 || settings.sprayVolume <= 0) {
      setError((vi ? "Thời gian xịt và lượng nước hoa phải lớn hơn 0." : "Spray duration and volume must be positive."))
      return
    }

    if (settings.openingTime >= settings.closingTime) {
      setError((vi ? "Giờ đóng cửa phải sau giờ mở cửa." : "Closing time must be after opening time."))
      return
    }

    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(settings))
      setSaved(true)
      setError('')
    } catch {
      setError((vi ? "Không thể lưu cấu hình. Có thể logo quá lớn." : "Unable to save settings. The logo may be too large."))
    }
  }

  const handleReset = () => {
    const confirmed = window.confirm(
      (vi ? "Bạn có chắc muốn khôi phục toàn bộ cài đặt thương hiệu mặc định?" : "Restore all default brand settings?"),
    )

    if (!confirmed) return

    setSettings(initialSettings)
    localStorage.removeItem(STORAGE_KEY)
    setSaved(false)
    setError('')
  }

  const notificationItems = [
    {
      key: 'orderAlert' as const,
      title: (vi ? "Đơn hàng mới" : "New order"),
      description: (vi ? "Thông báo khi có đơn hàng mới được tạo." : "Notify when a new order is created."),
    },
    {
      key: 'offlineAlert' as const,
      title: (vi ? "Máy nước hoa mất kết nối" : "Machine disconnected"),
      description: (vi ? "Thông báo khi thiết bị chuyển sang trạng thái Offline." : "Notify when a device goes offline."),
    },
    {
      key: 'lowStockAlert' as const,
      title: (vi ? "Cảnh báo tồn kho thấp" : "Low-stock alert"),
      description: (vi ? "Thông báo khi lượng nước hoa trong khe máy xuống dưới ngưỡng." : "Notify when fragrance volume falls below the threshold."),
    },
    {
      key: 'completedOrderAlert' as const,
      title: (vi ? "Đơn hàng hoàn thành" : "Order completed"),
      description: (vi ? "Thông báo khi đơn hàng được xử lý hoàn tất." : "Notify when an order is completed."),
    },
  ]

  return (
    <div className="space-y-7">
      <p role="note" className="rounded-xl bg-amber-50 p-3 text-sm text-amber-800">{vi ? "Cài đặt này chỉ lưu trên trình duyệt, chưa đồng bộ với Backend hoặc thiết bị." : "These settings are stored in this browser only, not synchronized with the backend or devices."}</p>
      {/* PAGE HEADER */}
      <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-center">
        <div>
          <h1 className="text-2xl font-bold text-[#302720]">{vi ? "Cài đặt thương hiệu" : "Brand settings"}</h1>
          <p className="mt-1 text-sm text-[#95877c]">{vi ? "Quản lý thông tin và cấu hình hoạt động của thương hiệu" : "Manage brand information and operating preferences"}</p>
        </div>

        <div className="flex flex-wrap gap-3">
          <button
            type="button"
            onClick={handleReset}
            className="flex items-center justify-center gap-2 rounded-xl border border-[#e5e4f5] bg-white px-5 py-3 text-sm font-semibold text-[#514b60] transition hover:bg-[#f7f7ff]"
          >
            <RotateCcw size={17} />{vi ? "Khôi phục mặc định" : "Restore defaults"}</button>

          <button
            type="button"
            onClick={handleSave}
            className="flex items-center justify-center gap-2 rounded-xl bg-[#5145e5] px-5 py-3 text-sm font-semibold text-white transition hover:bg-[#4338ca]"
          >
            <Save size={17} />{vi ? "Lưu cấu hình" : "Save settings"}</button>
        </div>
      </div>

      {/* NOTIFICATIONS */}
      {saved && (
        <div className="flex items-center gap-2 rounded-xl border border-green-200 bg-green-50 p-4 text-sm font-medium text-green-700">
          <CheckCircle2 size={18} />{vi ? "Cài đặt thương hiệu đã được lưu thành công!" : "Brand settings saved successfully!"}</div>
      )}

      {error && (
        <div className="flex items-center gap-2 rounded-xl border border-red-200 bg-red-50 p-4 text-sm font-medium text-red-600">
          <AlertCircle size={18} />
          {error}
        </div>
      )}

      {/* BRAND INFORMATION */}
      <SettingSection
        title={(vi ? "Thông tin thương hiệu" : "Brand information")}
        description={(vi ? "Thông tin nhận diện và liên hệ của thương hiệu" : "Brand identity and contact information")}
        icon={Store}
      >
        <div className="mb-6 flex flex-wrap items-center gap-5">
          <div className="flex h-20 w-20 items-center justify-center overflow-hidden rounded-2xl bg-[#eef0ff] text-2xl font-bold text-[#5865f2]">
            {settings.logo ? (
              <img
                src={settings.logo}
                alt={(vi ? "Logo thương hiệu" : "Brand logo")}
                className="h-full w-full object-contain"
              />
            ) : (
              'SS'
            )}
          </div>

          <div>
            <p className="font-semibold text-[#302720]">{vi ? "Logo thương hiệu" : "Brand logo"}</p>
            <p className="mt-1 text-xs text-[#95877c]">{vi ? "PNG, JPG hoặc SVG. Tối đa 2MB." : "PNG, JPG or SVG. Up to 2 MB."}</p>

            <input
              ref={fileInputRef}
              type="file"
              accept=".png,.jpg,.jpeg,.svg"
              className="hidden"
              onChange={(e) => handleLogoUpload(e.target.files?.[0])}
            />

            <button
              type="button"
              onClick={() => fileInputRef.current?.click()}
              className="mt-3 flex items-center gap-2 rounded-lg border border-[#e5e4f5] px-3 py-2 text-sm font-medium text-[#5865f2] hover:bg-[#f7f7ff]"
            >
              <Upload size={15} />{vi ? "Tải logo lên" : "Upload logo"}</button>
          </div>
        </div>

        <div className="grid grid-cols-1 gap-5 md:grid-cols-2">
          <InputField
            label={(vi ? "Tên thương hiệu" : "Brand name")}
            value={settings.name}
            onChange={(v) => updateField('name', v)}
            placeholder={(vi ? "Nhập tên thương hiệu" : "Enter brand name")}
          />

          <InputField
            label={(vi ? "Email liên hệ" : "Contact email")}
            value={settings.email}
            onChange={(v) => updateField('email', v)}
            type="email"
            placeholder="example@email.com"
          />

          <InputField
            label={(vi ? "Số điện thoại" : "Phone number")}
            value={settings.phone}
            onChange={(v) => updateField('phone', v)}
            placeholder={(vi ? "Nhập số điện thoại" : "Enter phone number")}
          />

          <InputField
            label={(vi ? "Địa chỉ" : "Address")}
            value={settings.address}
            onChange={(v) => updateField('address', v)}
            placeholder={(vi ? "Nhập địa chỉ thương hiệu" : "Enter brand address")}
          />

          <div className="md:col-span-2">
            <label className="mb-2 block text-sm font-medium text-[#514b60]">{vi ? "Mô tả thương hiệu" : "Brand description"}</label>
            <textarea
              value={settings.description}
              onChange={(e) => updateField('description', e.target.value)}
              rows={3}
              placeholder={(vi ? "Giới thiệu về thương hiệu..." : "About the brand...")}
              className="w-full rounded-xl border border-[#e5e4f5] px-4 py-3 text-sm outline-none transition focus:border-[#5865f2] focus:ring-2 focus:ring-[#eef0ff]"
            />
          </div>
        </div>
      </SettingSection>

      {/* OPERATING HOURS */}
      <SettingSection
        title={(vi ? "Giờ hoạt động" : "Operating hours")}
        description={(vi ? "Thiết lập khung giờ phục vụ của thương hiệu" : "Configure brand service hours")}
        icon={Clock}
      >
        <div className="grid grid-cols-1 gap-5 md:grid-cols-2">
          <InputField
            label={(vi ? "Giờ mở cửa" : "Opening time")}
            type="time"
            value={settings.openingTime}
            onChange={(v) => updateField('openingTime', v)}
          />

          <InputField
            label={(vi ? "Giờ đóng cửa" : "Closing time")}
            type="time"
            value={settings.closingTime}
            onChange={(v) => updateField('closingTime', v)}
          />
        </div>

        <p className="mt-4 rounded-xl bg-[#f4f3ff] p-4 text-sm text-[#5145a5]">{vi ? "Khung giờ hoạt động được áp dụng cho các điểm phục vụ thuộc thương hiệu." : "Preferred service hours for brand locations."}</p>
      </SettingSection>

      {/* MACHINE CONFIGURATION */}
      <SettingSection
        title={(vi ? "Cấu hình máy nước hoa" : "Fragrance machine settings")}
        description={(vi ? "Thiết lập thông số cho chức năng xịt thử nước hoa" : "Configure fragrance spray preferences")}
        icon={Droplets}
      >
        <div className="grid grid-cols-1 gap-5 md:grid-cols-2">
          <div>
            <InputField
              label={(vi ? "Thời gian xịt thử (giây)" : "Spray duration (seconds)")}
              type="number"
              min={1}
              step={1}
              value={String(settings.sprayDuration)}
              onChange={(v) =>
                updateField('sprayDuration', Number(v))
              }
            />
            <p className="mt-2 text-xs text-[#95877c]">{vi ? "Thời gian máy kích hoạt vòi xịt cho mỗi lần thử." : "Preferred nozzle activation duration per spray."}</p>
          </div>

          <div>
            <InputField
              label={(vi ? "Lượng nước hoa mỗi lần xịt (ml)" : "Fragrance per spray (ml)")}
              type="number"
              min={0.01}
              step={0.01}
              value={String(settings.sprayVolume)}
              onChange={(v) =>
                updateField('sprayVolume', Number(v))
              }
            />
            <p className="mt-2 text-xs text-[#95877c]">{vi ? "Lượng nước hoa tiêu thụ dự kiến cho mỗi lần xịt." : "Estimated fragrance consumed per spray."}</p>
          </div>
        </div>

        <div className="mt-5 rounded-xl bg-[#f4f3ff] p-4">
          <p className="text-sm font-semibold text-[#5145a5]">{vi ? "Ví dụ tính lượng nước hoa tiêu thụ" : "Fragrance consumption example"}</p>
          <p className="mt-2 text-sm text-[#514b60]">{vi ? "Nếu mỗi lần xịt sử dụng" : "If each spray uses"}{" "}{settings.sprayVolume || 0}{" "}{vi ? "ml, sau 100 lần xịt sẽ tiêu thụ khoảng:" : "ml, 100 sprays will consume approximately:"}</p>
          <p className="mt-2 text-xl font-bold text-[#5865f2]">
            {((settings.sprayVolume || 0) * 100).toLocaleString((vi ? 'vi-VN' : 'en-US'))} ml
          </p>
        </div>
      </SettingSection>

      {/* NOTIFICATION SETTINGS */}
      <SettingSection
        title={(vi ? "Cấu hình thông báo" : "Notification settings")}
        description={(vi ? "Chọn những sự kiện mà thương hiệu muốn nhận thông báo" : "Choose events for brand notifications")}
        icon={Bell}
      >
        <div className="space-y-5">
          {notificationItems.map((item) => (
            <div
              key={item.key}
              className="flex items-center justify-between gap-4 border-b border-[#eeeef7] pb-5 last:border-0 last:pb-0"
            >
              <div>
                <p className="font-medium text-[#302720]">
                  {item.title}
                </p>
                <p className="mt-1 text-sm text-[#95877c]">
                  {item.description}
                </p>
              </div>

              <Toggle
                checked={settings[item.key]}
                onChange={(value) => updateField(item.key, value)}
              />
            </div>
          ))}
        </div>
      </SettingSection>

      {/* BOTTOM SAVE */}
      <div className="flex flex-col items-center justify-between gap-4 rounded-2xl border border-[#e5e4f5] bg-white p-5 shadow-sm sm:flex-row">
        <p className="text-sm text-[#95877c]">{vi ? "Hãy lưu thay đổi sau khi hoàn tất cấu hình." : "Save changes when you finish configuring settings."}</p>

        <div className="flex gap-3">
          <button
            type="button"
            onClick={handleReset}
            className="rounded-xl border border-[#e5e4f5] px-5 py-3 text-sm font-semibold text-[#514b60] transition hover:bg-[#f7f7ff]"
          >{vi ? "Khôi phục mặc định" : "Restore defaults"}</button>

          <button
            type="button"
            onClick={handleSave}
            className="flex items-center gap-2 rounded-xl bg-[#5145e5] px-6 py-3 text-sm font-semibold text-white transition hover:bg-[#4338ca]"
          >
            <Save size={17} />{vi ? "Lưu tất cả cài đặt" : "Save all settings"}</button>
        </div>
      </div>
    </div>
  )
}
