export type CsvCell = string | number

// Protect spreadsheet users from formula injection in untrusted text cells.
export function buildReportCsv(rows: CsvCell[][]): string {
  const width = Math.max(1, ...rows.map(row => row.length))
  const encode = (value: CsvCell): string => {
    let text = String(value)
    if (typeof value === 'string' && (/^[\s\uFEFF]*[=+@-]/u.test(text) || /^[\t\r\n]/u.test(text))) text = `'${text}`
    return `"${text.replaceAll('"', '""')}"`
  }
  return '\uFEFF' + rows.map(row => Array.from({ length: width }, (_, i) => encode(row[i] ?? '')).join(',')).join('\r\n') + '\r\n'
}

export function downloadReportCsv(filename: string, rows: CsvCell[][]): void {
  const url = URL.createObjectURL(new Blob([buildReportCsv(rows)], { type: 'text/csv;charset=utf-8' }))
  const link = document.createElement('a')
  link.href = url
  link.download = filename
  document.body.appendChild(link)
  try { link.click() } finally {
    link.remove()
    window.setTimeout(() => URL.revokeObjectURL(url), 1000)
  }
}
