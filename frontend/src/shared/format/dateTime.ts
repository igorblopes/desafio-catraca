// Datas do produto: a API usa instantes ISO-8601 em UTC; a tela mostra e edita no fuso do navegador.

const DISPLAY = new Intl.DateTimeFormat('pt-BR', { dateStyle: 'short', timeStyle: 'short' })

/** "2026-12-29T23:00:00Z" -> "29/12/2026, 20:00" (no fuso do navegador). */
export function formatDateTime(iso: string): string {
  return DISPLAY.format(new Date(iso))
}

function pad(n: number): string {
  return n.toString().padStart(2, '0')
}

/** Instante ISO -> valor de <input type="datetime-local"> no fuso do navegador. */
export function isoToLocalInput(iso: string): string {
  const d = new Date(iso)
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(d.getHours())}:${pad(d.getMinutes())}`
}

/** Valor de <input type="datetime-local"> -> instante ISO em UTC; null se inválido. */
export function localInputToIso(value: string): string | null {
  if (!/^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}(:\d{2})?$/.test(value)) {
    return null
  }
  const d = new Date(value)
  return Number.isNaN(d.getTime()) ? null : d.toISOString()
}
