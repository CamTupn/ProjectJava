import LanguageSwitcher from '../common/LanguageSwitcher'
import { useManagementLanguage } from '../../i18n/useManagementLanguage'
import { navigationText } from '../../i18n/navigation'
import {
  Sparkles,
} from 'lucide-react'

import AccountMenu from '../common/AccountMenu'

export default function Header() {
  const [language] = useManagementLanguage()
  return (
    <header className="sticky top-0 z-30 flex min-h-20 items-center justify-between gap-4 border-b border-slate-100 bg-white/95 px-4 py-3 shadow-sm backdrop-blur-md sm:px-6 lg:px-8">

      {/* Heading */}
      <div className="min-w-0">
        <div className="mb-1 flex items-center gap-2">
          <Sparkles size={15} className="text-indigo-500" />

          <span className="text-[11px] font-bold uppercase tracking-[0.18em] text-indigo-500">
            ScentStation Workspace
          </span>
        </div>

        <h2 className="text-lg font-bold tracking-tight text-slate-800 sm:text-xl">
          {navigationText('Quản trị hệ thống', language)}
        </h2>
      </div>

      {/* Right actions */}
      <div className="flex shrink-0 items-center gap-3 sm:gap-4">

        {/* Account menu */}
        <div className="border-l border-slate-100 pl-3 sm:pl-4">
          <div className="flex items-center gap-2"><LanguageSwitcher /><AccountMenu /></div>
        </div>

      </div>
    </header>
  )
}