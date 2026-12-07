/**
 * Un identificativo casuale (UUID v4), per la chiave di idempotenza degli acquisti.
 * `crypto.randomUUID()` esiste solo nei contesti sicuri (https o localhost): aperto da un altro
 * indirizzo in http, per esempio un telefono nella rete di casa, mancava e «Apri» non faceva
 * niente. `crypto.getRandomValues` c'è sempre: con quello si compone lo stesso formato.
 */
export function randomId(): string {
  if (typeof crypto.randomUUID === 'function') return crypto.randomUUID()
  const bytes = crypto.getRandomValues(new Uint8Array(16))
  bytes[6] = (bytes[6] & 0x0f) | 0x40
  bytes[8] = (bytes[8] & 0x3f) | 0x80
  const hex = [...bytes].map((b) => b.toString(16).padStart(2, '0')).join('')
  return `${hex.slice(0, 8)}-${hex.slice(8, 12)}-${hex.slice(12, 16)}-${hex.slice(16, 20)}-${hex.slice(20)}`
}
