/** Un evento ricevuto da uno stream di Server-Sent Events. */
export interface ServerEvent {
  /** Nome dell'evento (campo `event:`); `message` se il server non lo indica. */
  name: string
  /** Contenuto (campo `data:`, più righe unite da a capo). */
  data: string
}

/**
 * Legge il corpo di uno stream di Server-Sent Events (formato `text/event-stream`) e consegna
 * gli eventi uno alla volta, finché il server chiude la risposta o chi l'ha aperta la annulla.
 * Segue il formato standard: righe `campo:valore` (lo spazio dopo i due punti è facoltativo),
 * una riga vuota chiude l'evento, le righe che iniziano con `:` sono commenti (battito).
 *
 * @param response Risposta aperta con `openStream` (`lib/http`).
 * @param onEvent Chiamata per ogni evento completo.
 * @returns Quando lo stream è finito.
 */
export async function readEventStream(
  response: Response,
  onEvent: (event: ServerEvent) => void,
): Promise<void> {
  if (!response.body) return
  const reader = response.body.pipeThrough(new TextDecoderStream()).getReader()
  let buffer = ''
  let name = ''
  let data: string[] = []

  const handleLine = (line: string) => {
    if (line === '') {
      if (data.length > 0) onEvent({ name: name || 'message', data: data.join('\n') })
      name = ''
      data = []
      return
    }
    if (line.startsWith(':')) return
    const colon = line.indexOf(':')
    const field = colon === -1 ? line : line.slice(0, colon)
    let value = colon === -1 ? '' : line.slice(colon + 1)
    if (value.startsWith(' ')) value = value.slice(1)
    if (field === 'event') name = value
    else if (field === 'data') data.push(value)
  }

  for (;;) {
    const { done, value } = await reader.read()
    if (done) return
    buffer += value
    // Un "\r" in fondo può essere la prima metà di "\r\n": si aspetta il pezzo dopo
    const cut = buffer.endsWith('\r') ? buffer.length - 1 : buffer.length
    const lines = buffer.slice(0, cut).split(/\r\n|\r|\n/)
    // L'ultima riga può essere ancora a metà
    buffer = (lines.pop() ?? '') + buffer.slice(cut)
    lines.forEach(handleLine)
  }
}
