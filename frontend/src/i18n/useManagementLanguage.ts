import { useSyncExternalStore } from 'react'
export type ManagementLanguage = 'vi' | 'en'
const key = 'scentstation.management.language'
let language: ManagementLanguage = 'vi'
try { if (localStorage.getItem(key) === 'en') language = 'en' } catch { /* storage unavailable */ }
const listeners = new Set<() => void>()
function subscribe(listener: () => void) { listeners.add(listener); return () => { listeners.delete(listener) } }
function getSnapshot() { return language }
function setLanguage(next: ManagementLanguage) {
  language = next
  try { localStorage.setItem(key, next) } catch { /* storage unavailable */ }
  listeners.forEach(listener => listener())
}
export function useManagementLanguage() {
  return [useSyncExternalStore(subscribe, getSnapshot), setLanguage] as const
}
