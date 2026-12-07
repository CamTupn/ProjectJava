import { useManagementLanguage } from '../../../i18n/useManagementLanguage'
import { useState } from 'react'

interface SystemSettings {
  platformName: string
  supportEmail: string
  supportPhone: string
  timezone: string
  currency: string
  language: string

  notifications: {
    newOrder: boolean
    machineOffline: boolean
    lowStock: boolean
    orderCompleted: boolean
  }

  payments: {
    cash: boolean
    bankTransfer: boolean
    eWallet: boolean
    card: boolean
  }

  inventory: {
    lowStockThresholdMl: number
    criticalStockThresholdMl: number
  }
}

const defaultSettings: SystemSettings = {
  platformName: 'ScentStation',
  supportEmail: 'support@scentstation.vn',
  supportPhone: '1900 1234',
  timezone: 'Asia/Ho_Chi_Minh',
  currency: 'VND',
  language: 'vi',

  notifications: {
    newOrder: true,
    machineOffline: true,
    lowStock: true,
    orderCompleted: false,
  },

  payments: {
    cash: true,
    bankTransfer: true,
    eWallet: true,
    card: false,
  },

  inventory: {
    lowStockThresholdMl: 20,
    criticalStockThresholdMl: 5,
  },
}

const STORAGE_KEY = 'scentstation_system_settings'

function SectionTitle({
  title,
  description,
}: {
  title: string
  description: string
}) {
  return (
    <div className="mb-5">
      <h2 className="text-lg font-bold text-[#302720]">{title}</h2>
      <p className="mt-1 text-sm text-[#95877c]">{description}</p>
    </div>
  )
}

function SettingCard({
  children,
}: {
  children: React.ReactNode
}) {
  return (
    <section className="rounded-2xl border border-[#e8e6f5] bg-white p-6 shadow-sm">
      {children}
    </section>
  )
}

function Field({
  label,
  value,
  onChange,
  placeholder,
  type = 'text',
}: {
  label: string
  value: string | number
  onChange: (value: string) => void
  placeholder?: string
  type?: string
}) {
  return (
    <div>
      <label className="mb-2 block text-sm font-medium text-gray-700">
        {label}
      </label>

      <input
        type={type}
        value={value}
        placeholder={placeholder}
        onChange={(e) => onChange(e.target.value)}
        className="w-full rounded-xl border border-[#e8e6f5] bg-white px-4 py-3 text-sm outline-none transition focus:border-[#5865f2] focus:ring-2 focus:ring-[#5865f2]/10"
      />
    </div>
  )
}

function Toggle({
  label,
  description,
  checked,
  onChange,
}: {
  label: string
  description: string
  checked: boolean
  onChange: (checked: boolean) => void
}) {
  return (
    <div className="flex items-center justify-between gap-4 border-b border-gray-100 py-4 last:border-0 last:pb-0">
      <div>
        <p className="text-sm font-medium text-gray-800">{label}</p>
        <p className="mt-1 text-xs text-gray-500">{description}</p>
      </div>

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
          className={`absolute top-1 h-4 w-4 rounded-full bg-white shadow transition ${
            checked ? 'left-6' : 'left-1'
          }`}
        />
      </button>
    </div>
  )
}

export default function SettingsPage() {
  const [language, setLanguage] = useManagementLanguage()
  const vi = language === 'vi'

  const [settings, setSettings] = useState<SystemSettings>(() => {
    try {
      const stored = localStorage.getItem(STORAGE_KEY)
      if (stored) {
        const parsed = JSON.parse(stored)
        return {
          ...defaultSettings,
          ...parsed,
          notifications: {
            ...defaultSettings.notifications,
            ...parsed.notifications,
          },
          payments: {
            ...defaultSettings.payments,
            ...parsed.payments,
          },
          inventory: {
            ...defaultSettings.inventory,
            ...parsed.inventory,
          },
        }
      }
    } catch {
      console.error('Không thể đọc cấu hình hệ thống.')
    }
    return defaultSettings
  })
  const [saved, setSaved] = useState(false)

  const updateGeneral = (
    field: keyof Pick<
      SystemSettings,
      'platformName' | 'supportEmail' | 'supportPhone' | 'timezone' | 'currency' | 'language'
    >,
    value: string,
  ) => {
    setSettings((current) => ({
      ...current,
      [field]: value,
    }))
    setSaved(false)
  }

  const updateNotification = (
    field: keyof SystemSettings['notifications'],
    value: boolean,
  ) => {
    setSettings((current) => ({
      ...current,
      notifications: {
        ...current.notifications,
        [field]: value,
      },
    }))
    setSaved(false)
  }

  const updatePayment = (
    field: keyof SystemSettings['payments'],
    value: boolean,
  ) => {
    setSettings((current) => ({
      ...current,
      payments: {
        ...current.payments,
        [field]: value,
      },
    }))
    setSaved(false)
  }

  const updateInventory = (
    field: keyof SystemSettings['inventory'],
    value: number,
  ) => {
    setSettings((current) => ({
      ...current,
      inventory: {
        ...current.inventory,
        [field]: value,
      },
    }))
    setSaved(false)
  }

  const handleSave = () => {
    if (!settings.platformName.trim()) {
      alert((vi ? "Tên nền tảng không được để trống." : "Platform name is required."))
      return
    }

    if (
      settings.inventory.lowStockThresholdMl < 0 ||
      settings.inventory.criticalStockThresholdMl < 0
    ) {
      alert((vi ? "Ngưỡng cảnh báo không được nhỏ hơn 0." : "Warning thresholds cannot be negative."))
      return
    }

    if (
      settings.inventory.criticalStockThresholdMl >=
      settings.inventory.lowStockThresholdMl
    ) {
      alert((vi ? "Ngưỡng cảnh báo nghiêm trọng phải nhỏ hơn ngưỡng sắp hết." : "The critical threshold must be lower than the low-stock threshold."))
      return
    }

    try {
      localStorage.setItem(
        STORAGE_KEY,
        JSON.stringify({...settings, language}),
      )

      setSaved(true)
      alert((vi ? "Đã lưu cấu hình hệ thống thành công!" : "System settings saved successfully!"))
    } catch {
      alert((vi ? "Không thể lưu cấu hình. Vui lòng thử lại." : "Unable to save settings. Please try again."))
    }
  }

  const handleReset = () => {
    const confirmed = window.confirm(
      (vi ? "Bạn có chắc muốn khôi phục toàn bộ cấu hình mặc định?" : "Restore all default settings?"),
    )

    if (!confirmed) return

    setSettings(defaultSettings)
    setLanguage('vi')
    localStorage.removeItem(STORAGE_KEY)
    setSaved(false)
  }

  return (
    <div className="min-h-screen bg-[#f0efff] p-6">
      <p role="note" className="mb-4 rounded-xl bg-amber-50 p-3 text-sm text-amber-800">{vi ? "Các cài đặt này chỉ lưu trên trình duyệt; chưa áp dụng vào Backend, thanh toán hoặc thiết bị." : "These settings are saved in this browser only and do not configure the backend, payments or devices."}</p>
      {/* Page header */}
      <div className="mb-7 flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-[#302720]">{vi ? "Cài đặt hệ thống" : "System settings"}</h1>

          <p className="mt-1 text-sm text-[#95877c]">{vi ? "Quản lý cấu hình chung của nền tảng ScentStation" : "Manage ScentStation platform preferences"}</p>
        </div>

        <div className="flex gap-3">
          <button
            onClick={handleReset}
            className="rounded-xl border border-[#e1def3] bg-white px-5 py-3 text-sm font-semibold text-gray-600 transition hover:bg-gray-50"
          >{vi ? "Khôi phục mặc định" : "Restore defaults"}</button>

          <button
            onClick={handleSave}
            className="rounded-xl bg-[#4935df] px-6 py-3 text-sm font-semibold text-white shadow-sm transition hover:bg-[#3f2bc7]"
          >{vi ? "Lưu cấu hình" : "Save settings"}</button>
        </div>
      </div>

      {saved && (
        <div className="mb-5 rounded-xl border border-green-200 bg-green-50 px-4 py-3 text-sm text-green-700">{vi ? "Cấu hình đã được lưu trên trình duyệt này." : "Settings have been saved in this browser."}</div>
      )}

      <div className="space-y-6">
        {/* Platform information */}
        <SettingCard>
          <SectionTitle
            title={(vi ? "Thông tin nền tảng" : "Platform information")}
            description={(vi ? "Thông tin nhận diện và liên hệ hỗ trợ của ScentStation." : "ScentStation identity and support contacts.")}
          />

          <div className="grid grid-cols-1 gap-5 md:grid-cols-2">
            <Field
              label={(vi ? "Tên nền tảng" : "Platform name")}
              value={settings.platformName}
              onChange={(value) =>
                updateGeneral('platformName', value)
              }
              placeholder={(vi ? "Nhập tên nền tảng" : "Enter platform name")}
            />

            <Field
              label={(vi ? "Email hỗ trợ" : "Support email")}
              value={settings.supportEmail}
              onChange={(value) =>
                updateGeneral('supportEmail', value)
              }
              type="email"
              placeholder="support@example.com"
            />

            <Field
              label={(vi ? "Số điện thoại hỗ trợ" : "Support phone")}
              value={settings.supportPhone}
              onChange={(value) =>
                updateGeneral('supportPhone', value)
              }
              placeholder={(vi ? "Nhập số điện thoại" : "Enter phone number")}
            />
          </div>
        </SettingCard>

        {/* General configuration */}
        <SettingCard>
          <SectionTitle
            title={(vi ? "Cấu hình chung" : "General settings")}
            description={(vi ? "Thiết lập ngôn ngữ, múi giờ và đơn vị tiền tệ của nền tảng." : "Configure language, time zone and currency preferences.")}
          />

          <div className="grid grid-cols-1 gap-5 md:grid-cols-2">
            <div>
              <label className="mb-2 block text-sm font-medium text-gray-700">{vi ? "Múi giờ" : "Time zone"}</label>

              <select
                value={settings.timezone}
                onChange={(e) =>
                  updateGeneral('timezone', e.target.value)
                }
                className="w-full rounded-xl border border-[#e8e6f5] bg-white px-4 py-3 text-sm outline-none focus:border-[#5865f2]"
              >
                <option value="Asia/Ho_Chi_Minh">{vi ? "Việt Nam (GMT+7)" : "Vietnam (GMT+7)"}</option>
                <option value="Asia/Singapore">
                  Singapore (GMT+8)
                </option>
                <option value="Asia/Tokyo">
                  Tokyo (GMT+9)
                </option>
                <option value="UTC">
                  UTC (GMT+0)
                </option>
              </select>
            </div>

            <div>
              <label className="mb-2 block text-sm font-medium text-gray-700">{vi ? "Đơn vị tiền tệ" : "Currency"}</label>

              <select
                value={settings.currency}
                onChange={(e) =>
                  updateGeneral('currency', e.target.value)
                }
                className="w-full rounded-xl border border-[#e8e6f5] bg-white px-4 py-3 text-sm outline-none focus:border-[#5865f2]"
              >
                <option value="VND">{vi ? "VND - Việt Nam đồng" : "VND - Vietnamese dong"}</option>
                <option value="USD">USD - US Dollar</option>
              </select>
            </div>

            <div>
              <label className="mb-2 block text-sm font-medium text-gray-700">{vi ? "Ngôn ngữ mặc định" : "Interface language"}</label>

              <select
                value={language}
                onChange={(e) =>
                  setLanguage(e.target.value === 'en' ? 'en' : 'vi')
                }
                className="w-full rounded-xl border border-[#e8e6f5] bg-white px-4 py-3 text-sm outline-none focus:border-[#5865f2]"
              >
                <option value="vi">{vi ? "Tiếng Việt" : "Vietnamese"}</option>
                <option value="en">English</option>
              </select>
            </div>
          </div>
        </SettingCard>

        {/* Notifications */}
        <SettingCard>
          <SectionTitle
            title={(vi ? "Cấu hình thông báo" : "Notification settings")}
            description={(vi ? "Chọn những sự kiện mà hệ thống cần gửi thông báo cho quản trị viên." : "Choose events for administrator notifications.")}
          />

          <Toggle
            label={(vi ? "Đơn hàng mới" : "New order")}
            description={(vi ? "Thông báo khi có đơn hàng mới được tạo." : "Notify when a new order is created.")}
            checked={settings.notifications.newOrder}
            onChange={(value) =>
              updateNotification('newOrder', value)
            }
          />

          <Toggle
            label={(vi ? "Máy nước hoa mất kết nối" : "Machine disconnected")}
            description={(vi ? "Thông báo khi thiết bị chuyển sang trạng thái Offline." : "Notify when a device goes offline.")}
            checked={settings.notifications.machineOffline}
            onChange={(value) =>
              updateNotification('machineOffline', value)
            }
          />

          <Toggle
            label={(vi ? "Cảnh báo tồn kho thấp" : "Low-stock alert")}
            description={(vi ? "Thông báo khi lượng nước hoa trong khe xuống dưới ngưỡng." : "Notify when fragrance volume falls below the threshold.")}
            checked={settings.notifications.lowStock}
            onChange={(value) =>
              updateNotification('lowStock', value)
            }
          />

          <Toggle
            label={(vi ? "Đơn hàng hoàn thành" : "Order completed")}
            description={(vi ? "Thông báo khi đơn hàng được xử lý hoàn tất." : "Notify when an order is completed.")}
            checked={settings.notifications.orderCompleted}
            onChange={(value) =>
              updateNotification('orderCompleted', value)
            }
          />
        </SettingCard>

        {/* Payment methods */}
        <SettingCard>
          <SectionTitle
            title={(vi ? "Phương thức thanh toán" : "Payment methods")}
            description={(vi ? "Thiết lập các phương thức thanh toán được nền tảng cho phép." : "Configure preferred payment methods.")}
          />

          <Toggle
            label={(vi ? "Tiền mặt" : "Cash")}
            description={(vi ? "Cho phép thanh toán bằng tiền mặt tại điểm phục vụ." : "Cash payment at service locations.")}
            checked={settings.payments.cash}
            onChange={(value) =>
              updatePayment('cash', value)
            }
          />

          <Toggle
            label={(vi ? "Chuyển khoản ngân hàng" : "Bank transfer")}
            description={(vi ? "Cho phép thanh toán qua tài khoản ngân hàng." : "Payment via bank account.")}
            checked={settings.payments.bankTransfer}
            onChange={(value) =>
              updatePayment('bankTransfer', value)
            }
          />

          <Toggle
            label={(vi ? "Ví điện tử" : "E-wallet")}
            description={(vi ? "Cho phép thanh toán qua các ví điện tử được tích hợp." : "Payment via integrated e-wallets.")}
            checked={settings.payments.eWallet}
            onChange={(value) =>
              updatePayment('eWallet', value)
            }
          />

          <Toggle
            label={(vi ? "Thẻ ngân hàng" : "Bank card")}
            description={(vi ? "Cho phép thanh toán bằng thẻ ngân hàng." : "Payment by bank card.")}
            checked={settings.payments.card}
            onChange={(value) =>
              updatePayment('card', value)
            }
          />
        </SettingCard>

        {/* Inventory configuration */}
        <SettingCard>
          <SectionTitle
            title={(vi ? "Cấu hình cảnh báo tồn kho" : "Inventory alert settings")}
            description={(vi ? "Thiết lập ngưỡng cảnh báo lượng nước hoa còn lại trong mỗi khe máy." : "Configure remaining fragrance warning thresholds.")}
          />

          <div className="grid grid-cols-1 gap-5 md:grid-cols-2">
            <div>
              <Field
                label={(vi ? "Ngưỡng sắp hết nước hoa (ml)" : "Low-stock threshold (ml)")}
                type="number"
                value={settings.inventory.lowStockThresholdMl}
                onChange={(value) =>
                  updateInventory(
                    'lowStockThresholdMl',
                    Number(value),
                  )
                }
              />

              <p className="mt-2 text-xs text-gray-500">{vi ? "Cảnh báo khi lượng nước hoa còn lại bằng hoặc thấp hơn giá trị này." : "Warn when remaining fragrance reaches or falls below this value."}</p>
            </div>

            <div>
              <Field
                label={(vi ? "Ngưỡng tồn kho nghiêm trọng (ml)" : "Critical stock threshold (ml)")}
                type="number"
                value={settings.inventory.criticalStockThresholdMl}
                onChange={(value) =>
                  updateInventory(
                    'criticalStockThresholdMl',
                    Number(value),
                  )
                }
              />

              <p className="mt-2 text-xs text-gray-500">{vi ? "Cảnh báo mức nghiêm trọng khi lượng nước hoa xuống thấp hơn ngưỡng này." : "Critical warning when fragrance falls below this threshold."}</p>
            </div>
          </div>

          <div className="mt-5 rounded-xl bg-[#f7f6ff] p-4">
            <p className="text-sm font-semibold text-gray-800">{vi ? "Ví dụ cấu hình hiện tại" : "Current settings example"}</p>

            <div className="mt-3 flex flex-wrap gap-3 text-sm">
              <span className="rounded-lg bg-yellow-100 px-3 py-2 text-yellow-800">{vi ? "Sắp hết: ≤" : "Low stock: ≤"}{" "}{settings.inventory.lowStockThresholdMl} ml
              </span>

              <span className="rounded-lg bg-red-100 px-3 py-2 text-red-700">{vi ? "Nghiêm trọng: dưới" : "Critical: below"}{" "}{settings.inventory.criticalStockThresholdMl} ml
              </span>
            </div>
          </div>
        </SettingCard>

        {/* Bottom actions */}
        <div className="flex flex-wrap items-center justify-between gap-3 rounded-2xl border border-[#e8e6f5] bg-white p-5 shadow-sm">
          <p className="text-sm text-gray-500">{vi ? "Hãy lưu thay đổi sau khi hoàn tất cấu hình." : "Save changes when you finish configuring settings."}</p>

          <div className="flex gap-3">
            <button
              onClick={handleReset}
              className="rounded-xl border border-[#e1def3] px-5 py-3 text-sm font-semibold text-gray-600 hover:bg-gray-50"
            >{vi ? "Khôi phục mặc định" : "Restore defaults"}</button>

            <button
              onClick={handleSave}
              className="rounded-xl bg-[#4935df] px-6 py-3 text-sm font-semibold text-white hover:bg-[#3f2bc7]"
            >{vi ? "Lưu cấu hình" : "Save settings"}</button>
          </div>
        </div>
      </div>
    </div>
  )
}
