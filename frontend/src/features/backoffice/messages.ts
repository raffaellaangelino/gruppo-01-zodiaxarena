import { ApiError } from '@/lib/http'

/** Testi del backoffice. */
export const BACKOFFICE_COPY = {
  pill: 'Backoffice',
  menuLabel: 'Menu del backoffice',
  groups: { catalog: 'Catalogo', shop: 'Negozio', game: 'Gioco', access: 'Accesso' },
  guard: {
    title: 'Uscire senza salvare?',
    text: 'Hai delle modifiche non salvate in questa pagina: se esci le perdi.',
    leave: 'Esci senza salvare',
    stay: 'Resta',
  },
  saveBar: {
    unsaved: 'Modifiche non salvate',
    newItem: 'Non ancora salvato',
    cancel: 'Annulla',
    save: 'Salva',
  },
  danger: 'Zona pericolosa',
  admin: 'admin',
  role: 'Amministratore',
  backToGame: 'Torna al gioco',
  tabs: {
    cards: 'Carte',
    ascendants: 'Ascendenti',
    packs: 'Pacchetti',
    missions: 'Missioni',
    admins: 'Amministratori',
    /** Barra in basso del telefono. */
    adminsShort: 'Admin',
  },
  menu: 'Backoffice',
  menuDetail: 'Carte, pacchetti e missioni',
  catalog: {
    title: 'Catalogo',
    ascendantsTitle: 'Ascendenti',
    /** @param creatures Creature. @param ascendants Ascendenti. @param off Tolte. */
    summary: (creatures: number, ascendants: number, off: number) =>
      `${creatures} carte e ${ascendants} Ascendenti` +
      (off > 0 ? ` · ${off} tolte dal catalogo` : ''),
    newCard: 'Nuova carta',
    newAscendant: 'Nuovo Ascendente',
    description:
      'Le 84 Creature del gioco. Una carta tolta dal catalogo resta a chi la possiede, ma non esce più dai pacchetti.',
    ascendantsDescription:
      'I 12 Ascendenti, uno per segno. Si ottengono dalla Stella dei pacchetti e dalla sfida speciale.',
    /** @param n Carte tolte. */
    offCount: (n: number) => (n === 1 ? '1 tolta dal catalogo' : `${n} tolte dal catalogo`),
    search: 'Cerca per nome o numero',
    planet: 'Pianeta',
    sign: 'Segno',
    element: 'Elemento',
    state: 'Stato',
    all: 'tutti',
    allStates: 'tutte',
    active: 'Nel catalogo',
    inactive: 'Tolta',
    /** @param shown Mostrate. @param total Totale. */
    count: (shown: number, total: number) => `${shown} di ${total}`,
    empty: 'Nessuna carta con questi filtri.',
    reset: 'Azzera i filtri',
    columns: {
      number: 'N°',
      card: 'Carta',
      tier: 'Rarità',
      element: 'Elemento',
      house: 'Casa',
      stats: 'Valori',
      state: 'Stato',
    },
    edit: 'Modifica',
    airDice: '2d4 × 2',
  },
  card: {
    catalog: 'Catalogo',
    ascendants: 'Ascendenti',
    newCreature: 'Nuova carta',
    newAscendant: 'Nuovo Ascendente',
    newCreatureText:
      'Una Creatura per ogni pianeta e segno: se c’è già (anche tolta), modifica quella.',
    newAscendantText: 'Un Ascendente per ogni segno: se c’è già (anche tolto), modifica quello.',
    create: 'Crea la carta',
    identity: 'Identità',
    identityText: 'Pianeta e segno decidono nome, rarità, elemento e valori.',
    print: 'Stampa',
    printText: 'Il numero sulla carta e l’illustrazione fra quelle del gioco.',
    missingIdentity: 'Scegli pianeta e segno per salvare.',
    missingSign: 'Scegli il segno per salvare.',
    missingPrint: 'Scrivi numero e file dell’illustrazione per salvare.',
    ascendantType: 'Ascendente',
    ascendantTypeHint: 'Senza pianeta e senza Casa',
    ascendantTierHint: 'Gli Ascendenti hanno una rarità propria',
    unsaved: 'Modifiche non salvate',
    cancel: 'Annulla',
    save: 'Salva',
    saved: 'Carta salvata',
    created: 'Carta creata',
    type: 'Tipo',
    planet: 'Pianeta',
    sign: 'Segno',
    house: 'Casa',
    houseOne: 'I · Il sé · +2 DEF all’ingresso',
    tier: 'Rarità',
    tierHint: 'Deriva dal pianeta',
    element: 'Elemento',
    elementHint: 'Deriva dal segno',
    number: 'Numero',
    numberHint: 'Il numero stampato sulla carta, es. 025',
    image: 'File dell’illustrazione',
    imageHint: 'Il nome del file fra le illustrazioni del gioco, es. za-025-marte-ariete.png',
    imageMissing:
      'Non c’è un’illustrazione con questo nome nel gioco: la carta si vedrà con il dorso finché il file non viene aggiunto.',
    stats: 'Valori',
    statsHint: 'Li calcola il server dal segno e dal pianeta (regolamento): qui non si scrivono.',
    preview: 'Anteprima',
    previewSmall: 'Come appare nell’album e nel Cielo',
    choose: 'Scegli',
    active: 'Nel catalogo',
    inactiveNote:
      'Tolta dal catalogo: non si trova nei pacchetti e non si vede nell’album di chi non ce l’ha. Chi la possiede la tiene.',
    deactivate: 'Togli dal catalogo',
    deactivateText:
      'Chi la possiede la tiene, e resta nei Cieli e nello storico. Non uscirà più dai pacchetti e non si vedrà nell’album di chi non ce l’ha.',
    deactivated: 'Carta tolta dal catalogo',
    restore: 'Rimetti nel catalogo',
    restored: 'Carta rimessa nel catalogo',
    notFound: 'Questa carta non c’è nel catalogo.',
    required: {
      missing: 'Scegli segno e pianeta e scrivi numero e file dell’illustrazione.',
    },
  },
  packs: {
    title: 'Pacchetti',
    description:
      'I pacchetti del Negozio, nell’ordine in cui si vedono. Un pacchetto ritirato non si compra più ma resta nello storico.',
    columns: {
      order: 'Pos.',
      pack: 'Pacchetto',
      structure: 'Struttura',
      price: 'Prezzo',
      limit: 'Limite',
      release: 'Uscita',
      state: 'Stato',
    },
    now: 'subito',
    search: 'Cerca per nome o codice',
    /** @param shown Mostrati. @param total Totale. */
    count: (shown: number, total: number) => `${shown} di ${total}`,
    empty: 'Nessun pacchetto con questi filtri.',
    notFound: 'Questo pacchetto non c’è.',
    newText: 'Compila le sezioni: l’anteprima a destra mostra come apparirà nel Negozio.',
    previewNote: 'Un pacchetto nuovo usa la busta di Costellazione finché non ne ha una sua.',
    general: 'Generale',
    generalText: 'Come si chiama e come si presenta nel Negozio.',
    codeLocked: 'Il codice non si cambia dopo la creazione.',
    sale: 'Prezzo e disponibilità',
    saleText: 'Quanto costa, quante volte si può comprare e da quando.',
    structureText: 'Le carte fisse per tipo. Le Stelle sono slot a probabilità.',
    starText: 'Cosa può uscire da ogni Stella. Le percentuali devono fare 100.',
    missingName: 'Scrivi il nome del pacchetto.',
    missingCode: 'Scrivi un codice: maiuscole, numeri e _.',
    missingPrice: 'Il prezzo deve essere un numero intero maggiore di zero.',
    missingOrder: 'La posizione deve essere un numero intero, da 0 in su.',
    missingCards: 'Il pacchetto deve avere almeno una carta.',
    create: 'Crea il pacchetto',
    /** @param total Pacchetti. @param onSale In vendita. @param scheduled Programmati. */
    summary: (total: number, onSale: number, scheduled: number) =>
      `${total} pacchetti · ${onSale} in vendita` +
      (scheduled > 0 ? `, ${scheduled} programmati` : ''),
    list: 'Pacchetti',
    newPack: 'Nuovo pacchetto',
    newName: 'Nuovo pacchetto',
    /** @param cards Carte. @param price Prezzo. */
    line: (cards: number, price: number) =>
      `${cards === 1 ? '1 carta' : `${cards} carte`} · ${price} crediti`,
    state: {
      onSale: 'In vendita',
      scheduled: 'Programmato',
      retired: 'Ritirato',
      draft: 'Da salvare',
    },
    unsaved: 'Modifiche non salvate',
    fixToSave: 'Correggi gli errori per salvare',
    cancel: 'Annulla',
    save: 'Salva',
    saved: 'Pacchetto salvato',
    created: 'Pacchetto creato',
    name: 'Nome',
    code: 'Codice',
    codeHint: 'Maiuscole, numeri e _, es. LUNA_PIENA. Non si cambia dopo la creazione.',
    role: 'Descrizione nel Negozio',
    roleHint: 'Una riga sotto il nome, es. «Un’Epica garantita».',
    price: 'Prezzo in crediti',
    limit: 'Limite d’acquisto',
    limits: { NONE: 'Nessuno', ONCE_PER_LUNAR_CYCLE: 'Uno per ciclo lunare' },
    release: 'In vendita dal',
    releaseHint: 'Vuoto: subito',
    order: 'Posizione nel Negozio',
    orderHint: '1 = il primo da sinistra',
    structure: 'Struttura fissa · carte per tipo',
    /** @param n Carte. */
    cards: (n: number) => (n === 1 ? '1 carta' : `${n} carte`),
    starNote: 'le Stelle sono slot a probabilità',
    star: 'La Stella · probabilità',
    sumOk: 'Somma 100%',
    /** @param sum Somma in punti. */
    sumWrong: (sum: number) =>
      sum < 100
        ? `Somma ${sum}%: mancano ${+(100 - sum).toFixed(2)} punti`
        : `Somma ${sum}%: ci sono ${+(sum - 100).toFixed(2)} punti in più`,
    noStar: 'Senza Stelle non servono probabilità.',
    preview: 'Anteprima nel Negozio',
    required: 'Scrivi nome e codice, un prezzo maggiore di zero e almeno una carta.',
    retire: 'Ritira dal Negozio',
    retireText:
      'Non si potrà più comprare. Le aperture già fatte restano nello storico; puoi rimetterlo in vendita quando vuoi.',
    retired: 'Pacchetto ritirato',
    restore: 'Rimetti in vendita',
    restored: 'Pacchetto di nuovo in vendita',
    remove: 'Elimina',
    removeText:
      'Si può eliminare solo un pacchetto che nessuno ha mai aperto. Non si torna indietro.',
    removed: 'Pacchetto eliminato',
    retiredNote: 'Ritirato: non è nel Negozio.',
  },
  missions: {
    title: 'Missioni',
    columns: {
      mission: 'Missione',
      period: 'Periodo',
      type: 'Tipo',
      target: 'Obiettivo',
      reward: 'Premio',
      validity: 'Validità',
      state: 'Stato',
    },
    inactive: 'Spenta',
    periodFilter: 'Periodo',
    allPeriods: 'Tutte',
    search: 'Cerca per titolo o codice',
    notFound: 'Questa missione non c’è.',
    preview: 'Come la vedono i giocatori',
    previewEmpty: 'Il titolo apparirà qui',
    previewNote:
      'Nella pagina Missioni del gioco, nel suo periodo, finché è attiva e nelle sue date.',
    availability: 'Disponibilità',
    activeOn: 'Attiva: i giocatori la vedono',
    activeOff: 'Spenta: i giocatori non la vedono',
    saved: 'Missione salvata',
    lockedText:
      'Di una missione si cambiano solo stato e date. Per cambiare il resto, spegnila e creane un’altra.',
    counts: 'Cosa la fa avanzare',
    countsText: 'Il periodo, che cosa conta e quante volte.',
    locked: 'Non si cambia dopo la creazione.',
    parameter: 'Parametro',
    rewardAndText: 'Premio e testo',
    rewardText: 'I crediti al completamento e il testo che vedono i giocatori.',
    missingKind: 'Scegli periodo e tipo.',
    missingNumbers: 'Scrivi l’obiettivo e il numero che il tipo richiede.',
    missingReward: 'Il premio deve essere un numero intero, da 0 in su.',
    missingTitle: 'Scrivi il titolo.',
    missingCode: 'Il codice può avere solo maiuscole, numeri e _.',
    /** @param total Missioni. @param active Attive. */
    summary: (total: number, active: number) => `${total} missioni · ${active} attive`,
    rule: 'Le missioni del giorno, della settimana e del mese. Non si cancellano: si spengono; tipo, obiettivo e premio non si cambiano dopo la creazione.',
    newMission: 'Nuova missione',
    empty: 'Nessuna missione in questo periodo.',
    active: 'Attiva',
    on: 'Missione accesa',
    off: 'Missione spenta',
    target: 'Obiettivo',
    always: 'sempre',
    /** @param from Dal. @param to Al. */
    range: (from: string | null, to: string | null) =>
      from && to ? `dal ${from} al ${to}` : from ? `dal ${from}` : to ? `fino al ${to}` : 'sempre',
    dates: 'Date',
    datesTitle: (title: string) => `Date: ${title}`,
    datesText: 'Fuori da queste date la missione non compare ai giocatori. Vuote: sempre.',
    from: 'Dal',
    to: 'Al',
    toBeforeFrom: 'La fine non può essere prima dell’inizio.',
    datesSaved: 'Date salvate',
    cancel: 'Annulla',
    save: 'Salva',
    create: 'Crea la missione',
    created: 'Missione creata',
    newTitle: 'Nuova missione',
    newText:
      'Tipo, obiettivo e premio non si cambiano dopo la creazione: controllali bene. L’anteprima a destra mostra come la vedranno i giocatori.',
    period: 'Periodo',
    type: 'Tipo',
    typeHint: 'Che cosa la fa avanzare',
    maxRounds: 'Round al massimo',
    minPv: 'PV rimasti almeno',
    element: 'Elemento nel Cielo',
    choose: 'Scegli',
    targetLabel: 'Obiettivo',
    targetHint: 'Quante volte',
    reward: 'Premio in crediti',
    missionTitle: 'Titolo',
    titleHint: 'Lo vedono i giocatori. Si compila da solo dal tipo e dai numeri; puoi cambiarlo.',
    code: 'Codice',
    codeHint: 'Maiuscole, numeri e _, unico. Si propone da solo.',
    order: 'Posizione nel periodo',
    startActive: 'Attiva subito',
    required: 'Scegli periodo e tipo, scrivi obiettivo, titolo e codice.',
  },
  admins: {
    title: 'Nuovo amministratore',
    listTitle: 'Amministratori',
    account: 'Account',
    accountText: 'Con queste credenziali entra nel gioco e nel backoffice.',
    playerSection: 'Giocatore',
    playerText: 'Ogni amministratore è anche un giocatore: la data dà il segno del suo Sole.',
    missing: 'Compila email, nickname, password e data di nascita.',
    text: 'Crea un account che può entrare nel backoffice. È anche un giocatore, con il suo segno e il suo Cielo: al primo accesso sceglie la Fazione.',
    note: 'Chi lo usa vede tutto il backoffice: carte, pacchetti, missioni e questa pagina. Gli amministratori non si tolgono da qui.',
    email: 'Email',
    nickname: 'Nickname',
    password: 'Password',
    passwordHint: 'Comunicala alla persona in modo sicuro: potrà cambiarla dalle Impostazioni.',
    create: 'Crea l’amministratore',
    created: 'Amministratore creato',
    /** @param nickname Nickname. @param email Email. */
    createdText: (nickname: string, email: string) => `${nickname} può entrare con ${email}.`,
    /** @param god Dio proposto. */
    faction: (god: string) => `Al primo accesso gli verrà proposta la Fazione di ${god}.`,
    another: 'Crea un altro amministratore',
    birthHint: 'Serve per il segno del suo giocatore. Si salva solo il segno, non la data.',
    network: 'Il server non risponde: riprova tra poco.',
    server: 'Qualcosa non ha funzionato. Riprova tra poco.',
    invalid: 'Controlla i campi: qualcosa non è valido.',
  },
} as const

/**
 * Il messaggio di un errore del backoffice sulle missioni, in italiano.
 *
 * @param error L'errore.
 * @returns Il testo.
 */
export function missionErrorMessage(error: unknown): string {
  if (!(error instanceof ApiError)) return 'Qualcosa non ha funzionato. Riprova tra poco.'
  if (error.isNetworkError) return 'Il server non risponde: riprova tra poco.'
  if (error.code === 'CONFLICT') return 'Esiste già una missione con questo codice.'
  if (error.status === 400) {
    const fields = Object.keys(error.fieldErrors)
    if (fields.includes('validTo')) return 'La fine non può essere prima dell’inizio.'
    if (fields.includes('code')) return 'Il codice può avere solo maiuscole, numeri e _.'
    return 'Controlla i campi: qualcosa non va bene per questo tipo di missione.'
  }
  return 'Qualcosa non ha funzionato. Riprova tra poco.'
}

/**
 * Il messaggio di un errore del backoffice sui pacchetti, in italiano.
 *
 * @param error L'errore.
 * @returns Il testo.
 */
export function packErrorMessage(error: unknown): string {
  if (!(error instanceof ApiError)) return 'Qualcosa non ha funzionato. Riprova tra poco.'
  if (error.isNetworkError) return 'Il server non risponde: riprova tra poco.'
  const message = error.message
  switch (error.code) {
    case 'PACK_CODE_TAKEN':
      return 'Esiste già un pacchetto con questo codice.'
    case 'INVALID_PACK_CONFIGURATION': {
      if (/sum to 1/i.test(message)) return 'Le probabilità della Stella devono fare 100%.'
      if (/require a STAR slot/i.test(message))
        return 'Le probabilità servono solo se il pacchetto ha almeno una Stella.'
      const missing = /No active cards for rarity (\w+)/i.exec(message)
      if (missing)
        return 'Per una delle rarità del pacchetto non c’è nessuna carta nel catalogo: rimettine una o cambia la struttura.'
      return 'La struttura del pacchetto non è valida.'
    }
    case 'CONFLICT':
      return 'Qualcuno ha già aperto questo pacchetto: non si può eliminare, si può solo ritirare.'
    default:
      return error.status === 400
        ? 'Controlla i campi: qualcosa non è valido.'
        : 'Qualcosa non ha funzionato. Riprova tra poco.'
  }
}

/**
 * Il messaggio per il giocatore di un errore del backoffice sulle carte. Il backend spiega in
 * inglese perché una carta serve al gioco: qui diventa italiano.
 *
 * @param error L'errore.
 * @returns Il testo.
 */
export function cardErrorMessage(error: unknown): string {
  if (!(error instanceof ApiError)) return 'Qualcosa non ha funzionato. Riprova tra poco.'
  if (error.isNetworkError) return 'Il server non risponde: riprova tra poco.'
  const message = error.message
  switch (error.code) {
    case 'CARD_DEFINITION_ALREADY_EXISTS':
      return 'Esiste già una carta con questo pianeta e questo segno (anche se tolta dal catalogo): modifica quella.'
    case 'INVALID_CARD_DEFINITION':
      return 'Una Creatura ha pianeta e Casa; un Ascendente non ha né pianeta né Casa.'
    case 'CARD_REQUIRED_BY_GAME': {
      if (/Sun cards/i.test(message))
        return 'Non si può togliere: i Soli si regalano a ogni nuovo giocatore.'
      if (/Ermes/i.test(message)) return 'Non si può togliere: è nel mazzo di allenamento di Ermes.'
      if (/ascendant is needed/i.test(message))
        return 'Non si può togliere: serve almeno un Ascendente nel catalogo per i nuovi giocatori.'
      const pack = /Last active (\w+) card of pack (\w+)/i.exec(message)
      if (pack)
        return `Non si può togliere: è l’ultima carta di questa rarità nel pacchetto ${pack[2]}.`
      return 'Non si può togliere: il gioco ne ha bisogno.'
    }
    default:
      return 'Qualcosa non ha funzionato. Riprova tra poco.'
  }
}
