/** Testi della scena della Home (D-021): il titolo e il racconto sopra la key art. */
export const SCENE_COPY = {
  eyebrow: 'Il Trono vuoto · Prossima mossa',
  /** Il titolo va su due righe, come nelle tavole. */
  title: ['Sfida un', 'astromante'],
  lore: "Regnerà chi saprà ordinare il cielo. Scegli l'avversario: la partita si gioca da sola, il Rotolo ti racconta com'è andata.",
  /** Su mobile il racconto si accorcia a una riga (FOUNDATIONS §6b-ter). */
  loreShort: 'Regnerà chi saprà ordinare il cielo.',
  newChallenge: 'Nuova sfida',
} as const

/** Testi della prossima mossa (il pannello a destra della scena). */
export const NEXT_MOVE_COPY = {
  title: 'Tocca a te',
  challenge: 'Sfida ricevuta',
  challenged: 'ti ha sfidato',
  trade: 'Scambio ricevuto',
  tradeOffer: 'ti propone uno scambio',
  accept: 'Accetta e gioca',
  fixSky: 'Correggi il Cielo',
  answer: 'Rispondi',
  moreChallenges: (n: number) =>
    n === 1 ? 'Un’altra sfida da giocare' : `Altre ${n} sfide da giocare`,
  /** `others`: in evidenza c'è già uno scambio, questi sono gli altri. */
  moreTrades: (n: number, others: boolean) => {
    if (others)
      return n === 1 ? 'Un altro scambio a cui rispondere' : `Altri ${n} scambi a cui rispondere`
    return n === 1 ? 'Uno scambio a cui rispondere' : `${n} scambi a cui rispondere`
  },
  /** Collegamenti alle sezioni, in fondo al pannello. */
  toChallenges: 'Sfide',
  toTrades: 'Scambi',
} as const
