import type { ProviderTotal } from '../types/analyticsApiTypes'

// Cohort by original paid_at; REFUNDED is the current state, not refund-date cash flow.
export function mockPaymentSummary(rows: ProviderTotal[]) {
  const totals = new Map<string, { currency: string; retained: number; refunded: number; retainedCount: number; refundedCount: number }>()
  for (const row of rows) {
    if (row.classification !== 'SIMULATED' || !['MOCK', 'DEMO_GATEWAY'].includes(row.provider) || !['SUCCESS', 'REFUNDED'].includes(row.status)) continue
    const currency = row.currency ?? 'UNKNOWN'
    const total = totals.get(currency) ?? { currency, retained: 0, refunded: 0, retainedCount: 0, refundedCount: 0 }
    if (row.status === 'SUCCESS') { total.retained += row.amount; total.retainedCount += row.count }
    else { total.refunded += row.amount; total.refundedCount += row.count }
    totals.set(currency, total)
  }
  return [...totals.values()].sort((a, b) => a.currency.localeCompare(b.currency))
}
