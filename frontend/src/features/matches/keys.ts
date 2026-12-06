/**
 * Chiave dello storico delle partite nella cache: lo invalidano le azioni che creano o fanno
 * vedere una partita (`refreshChallenges`). In un file a parte perché le sfide non dipendano
 * dalle partite.
 */
export const MATCH_HISTORY_KEY = ['matches', 'history'] as const
