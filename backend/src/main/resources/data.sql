-- ZodiaxArena: seed di segni, pianeti e carte (Casa I, set di lancio)
-- Idempotente: si puo' rieseguire (o usare come data.sql) senza creare duplicati.
-- Richiede che le tabelle sign, planet e card_definition esistano gia'.

-- ---------------------------------------------------------------------------
-- 1) SEGNI (12)  -- valori base dal regolamento, budget 20 punti ATK+DEF
--    Segni d'Aria: ATK/DEF reali = 2d4 x 2, tirati dal motore all'ingresso in
--    gioco. 10/10 e' solo la media, usata come segnaposto (colonne NOT NULL).
-- ---------------------------------------------------------------------------
INSERT INTO sign (name, type, atk, def) VALUES
    ('Ariete',      'FIRE',  13,  7),
    ('Leone',       'FIRE',  12,  8),
    ('Sagittario',  'FIRE',  10, 10),
    ('Toro',        'EARTH',  8, 12),
    ('Vergine',     'EARTH', 10, 10),
    ('Capricorno',  'EARTH', 12,  8),
    ('Gemelli',     'AIR',   10, 10),
    ('Bilancia',    'AIR',   10, 10),
    ('Acquario',    'AIR',   10, 10),
    ('Cancro',      'WATER',  7, 13),
    ('Scorpione',   'WATER',  8, 12),
    ('Pesci',       'WATER', 10, 10)
AS new
ON DUPLICATE KEY UPDATE type = new.type, atk = new.atk, def = new.def;

-- ---------------------------------------------------------------------------
-- 2) PIANETI (7)  -- tier: LEGENDARY, EPIC, RARE, COMMON
-- ---------------------------------------------------------------------------
INSERT INTO planet (name, tier, atk, def) VALUES
    ('Sole',     'LEGENDARY', 9, 8),
    ('Luna',     'EPIC',      5, 6),
    ('Marte',    'EPIC',      7, 4),
    ('Giove',    'RARE',      4, 2),
    ('Saturno',  'RARE',      2, 4),
    ('Mercurio', 'COMMON',    2, 0),
    ('Venere',   'COMMON',    0, 2)
AS new
ON DUPLICATE KEY UPDATE tier = new.tier, atk = new.atk, def = new.def;

-- ---------------------------------------------------------------------------
-- 3) CARTE DEL CATALOGO (84 creature + 12 Ascendenti), Casa I
--    Ogni carta ha:
--    - code (contratto §1.3), stabile in tutti gli ambienti:
--        creatura   PIANETA-SEGNO-CASA   es. SOLE-LEONE-I
--        Ascendente ASCENDENTE-SEGNO     es. ASCENDENTE-LEONE
--      stessa regola di CardDefinition.codeOf;
--    - number, il numero editoriale stampato sulla carta:
--        creatura   NNN = base del pianeta + posizione del segno (Ariete=1 ... Pesci=12)
--                   Sole 0, Luna 12, Marte 24, Giove 36, Saturno 48, Mercurio 60, Venere 72
--        Ascendente ASC-NN, con NN = posizione del segno
--    - imgId: za-<NNN>-<pianeta>-<segno>.png / za-asc-<NN>-ascendente-<segno>.png
-- ---------------------------------------------------------------------------
DROP TEMPORARY TABLE IF EXISTS seed_sign_order;
CREATE TEMPORARY TABLE seed_sign_order (sign_name VARCHAR(40) PRIMARY KEY, idx INT NOT NULL);
INSERT INTO seed_sign_order (sign_name, idx) VALUES
    ('Ariete', 1), ('Toro', 2), ('Gemelli', 3), ('Cancro', 4), ('Leone', 5), ('Vergine', 6),
    ('Bilancia', 7), ('Scorpione', 8), ('Sagittario', 9), ('Capricorno', 10), ('Acquario', 11), ('Pesci', 12);

DROP TEMPORARY TABLE IF EXISTS seed_planet_order;
CREATE TEMPORARY TABLE seed_planet_order (planet_name VARCHAR(40) PRIMARY KEY, base INT NOT NULL);
INSERT INTO seed_planet_order (planet_name, base) VALUES
    ('Sole', 0), ('Luna', 12), ('Marte', 24), ('Giove', 36), ('Saturno', 48), ('Mercurio', 60), ('Venere', 72);

-- 3a) Migrazione delle carte gia' presenti (task 111): codice e numero dove mancano.
--     Le righe restano le stesse (id, immagine, attiva): si aggiungono solo i due campi.
UPDATE card_definition c
JOIN sign s   ON s.id = c.sign_id
JOIN planet p ON p.id = c.planet_id
SET c.code = CONCAT(UPPER(p.name), '-', UPPER(s.name), '-', c.house)
WHERE c.type = 'CREATURE' AND (c.code IS NULL OR c.code = '');

UPDATE card_definition c
JOIN sign s ON s.id = c.sign_id
SET c.code = CONCAT('ASCENDENTE-', UPPER(s.name))
WHERE c.type = 'ASCENDANT' AND (c.code IS NULL OR c.code = '');

UPDATE card_definition c
JOIN sign s                ON s.id = c.sign_id
JOIN planet p              ON p.id = c.planet_id
JOIN seed_sign_order so    ON so.sign_name = s.name
JOIN seed_planet_order po  ON po.planet_name = p.name
SET c.number = LPAD(po.base + so.idx, 3, '0')
WHERE c.type = 'CREATURE' AND (c.number IS NULL OR c.number = '');

UPDATE card_definition c
JOIN sign s             ON s.id = c.sign_id
JOIN seed_sign_order so ON so.sign_name = s.name
SET c.number = CONCAT('ASC-', LPAD(so.idx, 2, '0'))
WHERE c.type = 'ASCENDANT' AND (c.number IS NULL OR c.number = '');

-- 3b) Carte creatura mancanti (7 pianeti x 12 segni = 84).
--     Si confronta il codice, non l'immagine: il backoffice puo' cambiare l'immagine di una carta.
INSERT INTO card_definition (code, number, type, sign_id, planet_id, house, img_id, active)
SELECT CONCAT(UPPER(p.name), '-', UPPER(s.name), '-I'),
       LPAD(po.base + so.idx, 3, '0'),
       'CREATURE', s.id, p.id, 'I',
       CONCAT('za-', LPAD(po.base + so.idx, 3, '0'), '-', LOWER(p.name), '-', LOWER(s.name), '.png'),
       TRUE
FROM seed_planet_order po
CROSS JOIN seed_sign_order so
JOIN sign   s ON s.name = so.sign_name
JOIN planet p ON p.name = po.planet_name
WHERE NOT EXISTS (
    SELECT 1 FROM card_definition c WHERE c.code = CONCAT(UPPER(p.name), '-', UPPER(s.name), '-I')
);

-- 3c) Carte Ascendente mancanti (12, una per segno, nessun pianeta e nessuna Casa)
INSERT INTO card_definition (code, number, type, sign_id, planet_id, house, img_id, active)
SELECT CONCAT('ASCENDENTE-', UPPER(s.name)),
       CONCAT('ASC-', LPAD(so.idx, 2, '0')),
       'ASCENDANT', s.id, NULL, NULL,
       CONCAT('za-asc-', LPAD(so.idx, 2, '0'), '-ascendente-', LOWER(s.name), '.png'),
       TRUE
FROM seed_sign_order so
JOIN sign s ON s.name = so.sign_name
WHERE NOT EXISTS (
    SELECT 1 FROM card_definition c WHERE c.code = CONCAT('ASCENDENTE-', UPPER(s.name))
);

DROP TEMPORARY TABLE IF EXISTS seed_sign_order;
DROP TEMPORARY TABLE IF EXISTS seed_planet_order;

-- 3d) Vincoli, solo se mancano (ddl-auto=update non sa aggiungere NOT NULL a una tabella piena):
--     code NOT NULL e UNIQUE, number NOT NULL.
SET @ddl := IF((SELECT COUNT(*) FROM information_schema.columns
                WHERE table_schema = DATABASE() AND table_name = 'card_definition'
                  AND column_name = 'code' AND is_nullable = 'YES') > 0,
               'ALTER TABLE card_definition MODIFY code VARCHAR(40) NOT NULL', 'DO 0');
PREPARE ddl_stmt FROM @ddl;
EXECUTE ddl_stmt;
DEALLOCATE PREPARE ddl_stmt;

SET @ddl := IF((SELECT COUNT(*) FROM information_schema.columns
                WHERE table_schema = DATABASE() AND table_name = 'card_definition'
                  AND column_name = 'number' AND is_nullable = 'YES') > 0,
               'ALTER TABLE card_definition MODIFY number VARCHAR(10) NOT NULL', 'DO 0');
PREPARE ddl_stmt FROM @ddl;
EXECUTE ddl_stmt;
DEALLOCATE PREPARE ddl_stmt;

SET @ddl := IF((SELECT COUNT(*) FROM information_schema.statistics
                WHERE table_schema = DATABASE() AND table_name = 'card_definition'
                  AND column_name = 'code' AND non_unique = 0) = 0,
               'ALTER TABLE card_definition ADD CONSTRAINT uk_card_definition_code UNIQUE (code)', 'DO 0');
PREPARE ddl_stmt FROM @ddl;
EXECUTE ddl_stmt;
DEALLOCATE PREPARE ddl_stmt;

-- ---------------------------------------------------------------------------
-- 4) PACCHETTI DEL NEGOZIO (3 al lancio)
--    Solo inserimento: prezzi, slot e probabilita' si cambiano dal backoffice,
--    e un riavvio non deve riportarli ai valori di lancio.
--    Numero di carte e garanzie non si salvano: si ricavano dagli slot.
-- ---------------------------------------------------------------------------
INSERT INTO pack_definition (code, name, role, price, purchase_limit, released_at, active, sort_order)
SELECT x.code, x.name, x.role, x.price, x.purchase_limit, NULL, TRUE, x.sort_order
FROM (
    SELECT 'COSTELLAZIONE' AS code, 'Costellazione' AS name, 'Il pacchetto di tutti i giorni' AS role,
           100 AS price, 'NONE' AS purchase_limit, 1 AS sort_order UNION ALL
    SELECT 'ZENIT', 'Zenit', 'Quattro Stelle: aperture piu'' ricche',
           300, 'NONE', 2 UNION ALL
    SELECT 'LUNA_PIENA', 'Luna Piena', 'Un Ascendente garantito, una volta per ciclo lunare',
           600, 'ONCE_PER_LUNAR_CYCLE', 3
) x
WHERE NOT EXISTS (SELECT 1 FROM pack_definition p WHERE p.code = x.code);

-- Slot: intervalli di posizioni per tipo; le Stelle sono sempre in fondo
--   COSTELLAZIONE (5):  1-3 Comune, 4 Rara, 5 Stella
--   ZENIT (10):         1-3 Comune, 4-6 Rara, 7-10 Stella
--   LUNA_PIENA (12):    1-6 Comune, 7-9 Rara, 10 Epica, 11 Ascendente, 12 Stella
INSERT INTO pack_slot (pack_id, slot_number, slot_type)
SELECT p.id, n.n, r.slot_type
FROM (
    SELECT 'COSTELLAZIONE' AS code,  1 AS first_slot,  3 AS last_slot, 'COMMON' AS slot_type UNION ALL
    SELECT 'COSTELLAZIONE',          4,                4,              'RARE'                UNION ALL
    SELECT 'COSTELLAZIONE',          5,                5,              'STAR'                UNION ALL
    SELECT 'ZENIT',                  1,                3,              'COMMON'              UNION ALL
    SELECT 'ZENIT',                  4,                6,              'RARE'                UNION ALL
    SELECT 'ZENIT',                  7,               10,              'STAR'                UNION ALL
    SELECT 'LUNA_PIENA',             1,                6,              'COMMON'              UNION ALL
    SELECT 'LUNA_PIENA',             7,                9,              'RARE'                UNION ALL
    SELECT 'LUNA_PIENA',            10,               10,              'EPIC'                UNION ALL
    SELECT 'LUNA_PIENA',            11,               11,              'ASCENDANT'           UNION ALL
    SELECT 'LUNA_PIENA',            12,               12,              'STAR'
) r
JOIN pack_definition p ON p.code = r.code
JOIN (
    SELECT 1 AS n UNION ALL SELECT 2 UNION ALL SELECT 3 UNION ALL SELECT 4 UNION ALL
    SELECT 5 UNION ALL SELECT 6 UNION ALL SELECT 7 UNION ALL SELECT 8 UNION ALL
    SELECT 9 UNION ALL SELECT 10 UNION ALL SELECT 11 UNION ALL SELECT 12
) n ON n.n BETWEEN r.first_slot AND r.last_slot
WHERE NOT EXISTS (SELECT 1 FROM pack_slot s WHERE s.pack_id = p.id AND s.slot_number = n.n);

-- Probabilita' della Stella, uguali per i tre pacchetti al lancio (somma = 1)
INSERT INTO pack_star_odds (pack_id, rarity, probability)
SELECT p.id, o.rarity, o.probability
FROM pack_definition p
JOIN (
    SELECT 'RARE' AS rarity, 0.6000 AS probability UNION ALL
    SELECT 'EPIC',           0.3000                UNION ALL
    SELECT 'LEGENDARY',      0.0800                UNION ALL
    SELECT 'ASCENDANT',      0.0200
) o
WHERE p.code IN ('COSTELLAZIONE', 'ZENIT', 'LUNA_PIENA')
  AND NOT EXISTS (SELECT 1 FROM pack_star_odds s WHERE s.pack_id = p.id AND s.rarity = o.rarity);

-- ---------------------------------------------------------------------------
-- MISSIONI (task "Crediti di fine partita e Missioni")
--   Budget del regolamento: giornaliere 15 crediti al giorno, settimanali 75 a settimana,
--   speciale settimanale 30 (+ Ascendente della stagione una volta per stagione),
--   evento mensile 100.
--   Obiettivi da tarare con partite di prova: D_DEFEAT_10, W_FAST_WIN_2 (max_rounds),
--   W_PV_DAMAGE_30, M_WIN_20.
--   Se il codice esiste gia' la riga NON si aggiorna: obiettivo, ricompensa e tipo non si
--   modificano (si disattiva e se ne crea una nuova) e le modifiche del backoffice restano.
-- ---------------------------------------------------------------------------
INSERT INTO mission_definition
    (code, title, period, type, max_rounds, min_pv, element, target, reward, active, valid_from, valid_to, sort_order)
VALUES
    ('D_PLAY_3',           'Gioca 3 sfide',                         'DAILY',          'PLAY_CHALLENGES',         NULL, NULL, NULL,  3,   5, TRUE, NULL, NULL, 1),
    ('D_WIN_1',            'Vinci 1 sfida',                         'DAILY',          'WIN_CHALLENGES',          NULL, NULL, NULL,  1,   5, TRUE, NULL, NULL, 2),
    ('D_DEFEAT_10',        'Sconfiggi 10 creature',                 'DAILY',          'DEFEAT_CREATURES',        NULL, NULL, NULL, 10,   3, TRUE, NULL, NULL, 3),
    ('D_WATCH_1',          'Guarda 1 Rotolo',                       'DAILY',          'WATCH_REPLAYS',           NULL, NULL, NULL,  1,   2, TRUE, NULL, NULL, 4),
    ('W_WIN_10',           'Vinci 10 sfide',                        'WEEKLY',         'WIN_CHALLENGES',          NULL, NULL, NULL, 10,  20, TRUE, NULL, NULL, 1),
    ('W_OPPONENTS_5',      'Sfida 5 avversari diversi',             'WEEKLY',         'DISTINCT_OPPONENTS',      NULL, NULL, NULL,  5,  15, TRUE, NULL, NULL, 2),
    ('W_KO_3',             'Vinci 3 sfide per KO',                  'WEEKLY',         'WIN_BY_KO',               NULL, NULL, NULL,  3,  15, TRUE, NULL, NULL, 3),
    ('W_WIN_RECEIVED_3',   'Vinci 3 sfide ricevute',                'WEEKLY',         'WIN_AS_CHALLENGED',       NULL, NULL, NULL,  3,  10, TRUE, NULL, NULL, 4),
    ('W_FAST_WIN_2',       'Vinci 2 sfide in al massimo 10 round',  'WEEKLY',         'WIN_WITHIN_ROUNDS',         10, NULL, NULL,  2,  10, TRUE, NULL, NULL, 5),
    ('W_PV_DAMAGE_30',     'Infliggi 30 danni ai PV',               'WEEKLY',         'DEAL_PV_DAMAGE',          NULL, NULL, NULL, 30,   5, TRUE, NULL, NULL, 6),
    ('S_SEASON_ELEMENT_3', 'Vinci 3 sfide con una carta dell''elemento della stagione',
                                                                    'SPECIAL_WEEKLY', 'WIN_WITH_SEASON_ELEMENT', NULL, NULL, NULL,  3,  30, TRUE, NULL, NULL, 1),
    ('M_WIN_20',           'Vinci 20 sfide nel mese',               'MONTHLY',        'WIN_CHALLENGES',          NULL, NULL, NULL, 20, 100, TRUE, NULL, NULL, 1)
ON DUPLICATE KEY UPDATE code = mission_definition.code;
