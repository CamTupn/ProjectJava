import { useManagementLanguage } from '../../i18n/useManagementLanguage'
export default function LanguageSwitcher() {
  const [language, setLanguage] = useManagementLanguage()
  return <div className="flex shrink-0 rounded-lg border border-slate-200 bg-white p-1" role="group" aria-label="Language / Ngôn ngữ">{(['vi','en'] as const).map(value => <button type="button" key={value} aria-pressed={language === value} onClick={() => setLanguage(value)} className={`rounded-md px-2 py-1 text-xs font-semibold ${language === value ? 'bg-indigo-600 text-white' : 'text-slate-600'}`}>{value.toUpperCase()}</button>)}</div>
}
