import WorkInbox from '../components/common/WorkInbox'
import LanguageSwitcher from '../components/common/LanguageSwitcher'
import { useManagementLanguage } from '../i18n/useManagementLanguage'
import { navigationText } from '../i18n/navigation'
import { useState } from 'react'
import AccountMenu from '../components/common/AccountMenu'
import {
  NavLink,
  Outlet,
  useNavigate,
} from 'react-router-dom'
import {
  Boxes,
  ClipboardList,
  Cpu,
  LayoutDashboard,
  LogOut,
  Menu,
  Package,
  Wrench,
  X,
  Wind,
  Wallet,
  Droplets,
  BellRing,
} from 'lucide-react'

import { useAuth } from '../auth/useAuth'
import { type UserRole } from '../auth/authTypes'

const staffConfigs = {
  OPERATIONS_MANAGER: {
    title: 'Operations Manager',
    subtitle: 'Quản lý vận hành',
    links: [
      {
        label: 'Tổng quan',
        path: '/operations/dashboard',
        icon: LayoutDashboard,
      },
      {
        label: 'Theo dõi máy',
        path: '/operations/machines',
        icon: Cpu,
      },
      {
        label: 'Đơn hàng',
        path: '/operations/orders',
        icon: ClipboardList,
      },
      {
        label: 'Thanh toán',
        path: '/operations/payments',
        icon: Wallet,
      },
      { label: 'Lệnh xịt', path: '/operations/dispenses', icon: Droplets },
      { label: 'Báo cáo & Thống kê', path: '/operations/reports', icon: ClipboardList },
      { label: 'Nạp hàng', path: '/operations/refills', icon: Package },
      { label: 'Cảnh báo', path: '/operations/alerts', icon: BellRing },
      { label: 'Bảo trì', path: '/operations/maintenance', icon: Wrench },
    ],
  },
  TECHNICIAN: {
    title: 'Technician',
    subtitle: 'Kỹ thuật viên',
    links: [
      {
        label: 'Tổng quan',
        path: '/technician/dashboard',
        icon: LayoutDashboard,
      },
      {
        label: 'Thiết bị',
        path: '/technician/machines',
        icon: Cpu,
      },
      { label: 'Lệnh xịt', path: '/technician/dispenses', icon: Droplets },
      { label: 'Cảnh báo', path: '/technician/alerts', icon: BellRing },
      {
        label: 'Bảo trì',
        path: '/technician/maintenance',
        icon: Wrench,
      },
    ],
  },
  INVENTORY_STAFF: {
    title: 'Inventory Staff',
    subtitle: 'Nhân viên kho',
    links: [
      {
        label: 'Tổng quan',
        path: '/inventory/dashboard',
        icon: LayoutDashboard,
      },
      {
        label: 'Tồn kho',
        path: '/inventory/stock',
        icon: Boxes,
      },
      {
        label: 'Nạp hàng',
        path: '/inventory/refills',
        icon: Package,
      },
      { label: 'Cảnh báo', path: '/inventory/alerts', icon: BellRing },
    ],
  },
}

type StaffRole = Extract<
  UserRole,
  'OPERATIONS_MANAGER' | 'TECHNICIAN' | 'INVENTORY_STAFF'
>

interface StaffLayoutProps {
  role: StaffRole
}

export default function StaffLayout({
  role,
}: StaffLayoutProps) {
  const [language] = useManagementLanguage()
  const { user, logout } = useAuth()
  const navigate = useNavigate()
  const [mobileOpen, setMobileOpen] = useState(false)

  const config = staffConfigs[role]

  const tenantName = user?.tenantName || user?.tenantCode || 'Thương hiệu'

  const handleLogout = () => {
    logout()
    navigate('/login', { replace: true })
  }

  const sidebar = (
    <div className="flex h-full flex-col bg-[#211B38] text-white">
      <div className="flex h-20 items-center gap-3 border-b border-white/10 px-5">
        <div className="rounded-xl bg-violet-500 p-2.5">
          <Wind size={23} />
        </div>
        <div>
          <h1 className="font-bold">ScentStation</h1>
          <p className="text-xs text-violet-200/60">
            Staff Workspace
          </p>
        </div>
      </div>

      <div className="mx-4 mt-5 rounded-2xl border border-white/10 bg-white/5 p-4">
        <p className="text-xs text-violet-200/60">
          {navigationText('Vai trò', language)}
        </p>
        <p className="mt-1 font-semibold">
          {config.title}
        </p>
        <p className="mt-1 text-xs text-violet-200/70">
          {user?.name}
        </p>

        <div className="mt-3 border-t border-white/10 pt-3">
          <p className="text-xs text-violet-200/60">
            {navigationText('Thương hiệu / Brand', language)}
          </p>

          <p className="mt-1 break-words text-sm font-semibold text-white">
            {tenantName}
          </p>

          <p className="mt-1 text-xs text-violet-200/60">
            {user?.tenantCode}
          </p>
        </div>
      </div>

      <nav className="mt-7 flex-1 space-y-1 px-3">
        <p className="mb-3 px-3 text-xs font-semibold uppercase tracking-widest text-violet-200/50">
          {navigationText('Chức năng', language)}
        </p>

        {config.links.map((link) => {
          const Icon = link.icon

          return (
            <NavLink
              key={link.path}
              to={link.path}
              onClick={() => setMobileOpen(false)}
              className={({ isActive }) =>
                `flex items-center gap-3 rounded-xl px-4 py-3 text-sm transition ${
                  isActive
                    ? 'bg-violet-500/30 font-semibold text-white'
                    : 'text-violet-100/70 hover:bg-white/10 hover:text-white'
                }`
              }
            >
              <Icon size={19} />
              {navigationText(link.label, language)}
            </NavLink>
          )
        })}
      </nav>

      <div className="border-t border-white/10 p-4">
        <button
          onClick={handleLogout}
          className="flex w-full items-center gap-3 rounded-xl px-4 py-3 text-sm text-rose-200 hover:bg-rose-500/10"
        >
          <LogOut size={19} />
          {navigationText('Đăng xuất', language)}
        </button>
      </div>
    </div>
  )

  return (
    <div className="min-h-screen bg-[#F8F7FC]">
      <aside className="fixed inset-y-0 left-0 hidden w-64 lg:block">
        {sidebar}
      </aside>

      {mobileOpen && (
        <>
          <button
            type="button"
            aria-label={navigationText('Đóng menu', language)}
            onClick={() => setMobileOpen(false)}
            className="fixed inset-0 z-40 bg-black/50 lg:hidden"
          />
          <aside className="fixed inset-y-0 left-0 z-50 w-64 lg:hidden">
            {sidebar}
            <button
              type="button"
              aria-label={navigationText('Đóng menu', language)}
              onClick={() => setMobileOpen(false)}
              className="absolute right-3 top-5 rounded-lg p-2 text-white"
            >
              <X size={20} />
            </button>
          </aside>
        </>
      )}

      <div className="lg:ml-64">
        <header className="sticky top-0 z-30 flex h-20 items-center justify-between border-b border-slate-200 bg-white px-5 sm:px-8">
          <div className="flex items-center gap-3">
            <button
              type="button"
              aria-label={navigationText('Mở menu', language)}
              onClick={() => setMobileOpen(true)}
              className="rounded-xl border border-slate-200 p-2 lg:hidden"
            >
              <Menu size={22} />
            </button>

            <div>
              <h2 className="font-bold text-slate-900">
                {navigationText(config.subtitle, language)}
              </h2>
              <p className="text-xs text-slate-500">
                {tenantName} · {config.title}
              </p>
            </div>
          </div>

          <div className="flex items-center gap-2"><WorkInbox /><LanguageSwitcher /><AccountMenu /></div>
        </header>

        <main className="mx-auto max-w-7xl p-5 sm:p-8">
          <Outlet />
        </main>
      </div>
    </div>
  )
}
