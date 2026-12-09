/** Aggiunge o toglie un valore da un filtro a scelta multipla. */
export const toggle = <T>(list: T[], value: T): T[] =>
  list.includes(value) ? list.filter((x) => x !== value) : [...list, value]
