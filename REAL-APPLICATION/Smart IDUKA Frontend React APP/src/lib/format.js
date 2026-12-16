export function formatMoney(value, language = 'en') {
  const amount = Number(value)
  return new Intl.NumberFormat(language === 'rw' ? 'rw-RW' : 'en-RW', {
    style: 'currency',
    currency: 'RWF',
    maximumFractionDigits: 0,
  }).format(amount)
}

export function formatDate(value, language = 'en') {
  const date = value instanceof Date ? value : new Date(value)
  if (Number.isNaN(date.getTime())) return '—'
  return new Intl.DateTimeFormat(language === 'rw' ? 'rw-RW' : 'en-RW', {
    day: 'numeric',
    month: 'short',
    year: 'numeric',
    timeZone: 'Africa/Kigali',
  }).format(date)
}
