import { useState } from 'react'
import { useLoadMore } from '@/hooks/useLoadMore'

/**
 * Lista lunga già tutta in memoria (es. gli scambi, che il backend manda insieme): se ne disegnano
 * le prime righe e le successive man mano che si scorre, senza pulsanti. Con 200 righe la pagina
 * resta leggera e veloce sul telefono.
 *
 * @param total Quante righe ci sono.
 * @param step Quante righe aggiungere ogni volta.
 * @returns Quante righe mostrare e il riferimento per il segnaposto in fondo alla lista (un `li`
 *   vuoto da mettere solo se `count < total`).
 */
export function useProgressiveList(total: number, step = 20) {
  const [count, setCount] = useState(step)
  const more = count < total
  const sentinel = useLoadMore<HTMLLIElement>(more, () => setCount((c) => c + step), 600)
  return { count: Math.min(count, total), more, sentinel }
}
