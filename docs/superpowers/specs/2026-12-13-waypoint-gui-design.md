# Waypoint GUI e barra sottile — design

Data: 2026-12-13 · Stato: approvato dall'utente

## Perché
Il giocatore vuole gestire i waypoint da una schermata invece che con tasti separati,
scegliere un'icona per ogni punto e condividere le coordinate in chat. La barra deve
essere più sottile, con icone della stessa grandezza di ora.

## Obiettivi
- Barra: sfondo a fascia di 5 px (nine-slice), lettere e icone 9×9 invariate che sporgono.
- Set di 12 icone 9×9 nella palette della texture spawn dell'utente
  (contorno #1b1b1b, #ffffff / #c6c6c6 / #8e8e8e, luce in alto a sinistra), colorabili:
  rombo (default), stella, teschio, bandiera, letto, piccone, albero, portale, forziere,
  spada, montagna, cuore. La casetta resta solo per lo spawn del mondo.
- Tasto B apre la lista dei waypoint della dimensione attuale: icona, nome, coordinate,
  distanza; pulsanti Modifica, Chat, Elimina (secondo click di conferma "Sicuro?"); Nuovo,
  Chiudi; scorrimento con la rotellina.
- Schermata nuovo/modifica: nome (default "Waypoint N"), X/Y/Z (default posizione del
  giocatore, modificabili), pulsante "Posizione attuale", scelta icona (12), scelta colore
  (DB32, 2 × 16), Salva / Annulla.
- Chat: invia `Nome: x | y | z` come normale messaggio del giocatore.
- Rimossi i tasti N e G.

## Non obiettivi
- Waypoint condivisi via server, waypoint di altre dimensioni nella lista, import/export.

## Vincoli
- Solo client, Fabric 26.4, GUI retained-mode (`GuiGraphicsExtractor`), API verificate col jar.
- Compatibilità con i file JSON già salvati: un waypoint senza icona usa il rombo.

## Approcci
1. **Screen vanilla con widget vanilla** (EditBox, Button) e disegno personalizzato per
   pannelli, righe e griglie — scelto: stabile, gestisce focus/tastiera/narrazione.
2. Tutto disegnato a mano senza widget — scartato: andrebbero riscritti input testo e focus.
3. Libreria GUI esterna (owo-lib ecc.) — scartato: dipendenza in più per una mod piccola.

## Lasciato al costruttore
Dimensioni esatte dei pannelli, aspetto dei pulsanti (sprite nella palette dell'utente o
widget vanilla), gestione di coordinate non valide (campo rosso, Salva disattivato).
