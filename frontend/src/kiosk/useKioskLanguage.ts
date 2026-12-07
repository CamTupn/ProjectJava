import { useState } from 'react'

export type KioskLanguage = 'vi' | 'en'
const KEY = 'scentstation-kiosk-language'

export function useKioskLanguage() {
  const [language, setLanguage] = useState<KioskLanguage>(() =>
    typeof window !== 'undefined' && localStorage.getItem(KEY) === 'en' ? 'en' : 'vi'
  )
  const changeLanguage = (next: KioskLanguage) => {
    localStorage.setItem(KEY, next)
    setLanguage(next)
  }
  return { language, changeLanguage, isEnglish: language === 'en' }
}

