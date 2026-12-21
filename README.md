# SpesaSmart — Planner Pasti & Spesa Android con AI (Compilazione GitHub Actions)

App Android nativa (Kotlin + Jetpack Compose + Material 3 + Room SQLite) progettata per l'uso familiare in italiano:
- **Nucleo offline completo:** menu settimanale, sostituzione pasti, 36 ricette italiane/internazionali con modalità cucina passo-passo e **timer con vibrazione**, lista della spesa raggruppata per reparto con condivisione WhatsApp, confronto tra supermercati e dispensa.
- **5 catene italiane preimpostate (modificabili/aggiungibili):** `Esselunga`, `Coop`, `Conad`, `Lidl`, `Eurospin`.
- **Nucleo familiare & restrizioni:** profili Adulto/Bambino con fattore porzione personalizzabile (`1.0x`, `0.6x`...), regime alimentare (`Onnivoro`, `Vegetariano`, `Vegano`, `Pescetariano`, `Senza glutine`, `Senza lattosio`), 12 allergeni principali ed elenco cibi da evitare.
- **3 Scanner AI integrati (BYOK — chiave cifrata con Android Keystore):**
  1. **Scansione Frigo / Dispensa** (fotocamera o galleria) -> salva ingredienti + ricette compatibili.
  2. **Scansione Scontrino** -> salva lo storico e **aggiorna i prezzi reali** di quel supermercato nel listino locale.
  3. **Analisi Volantino (PDF multi-pagina o foto)** — *se sul telefono il selettore file PDF di sistema (`DocumentsUI`) fosse disattivato, puoi sempre usare Foto/Galleria dello schermo o del volantino* -> estrae le offerte alimentari e aggiunge automaticamente i badge `IN OFFERTA` nella Lista della spesa e nei pasti della settimana!
- **Valori nutrizionali gratuiti** via API pubblica di **Open Food Facts** (nessuna chiave richiesta).

## 1. Compilare l'APK su GitHub (senza Android Studio)
1. Crea un nuovo repository **privato** su GitHub (es. `SpesaSmart`).
2. Estrai questo archivio `.zip` e carica **tutti i file e cartelle** (inclusa `.github`) nella radice del repository (branch `main`).
   - *Nota browser:* se l'upload web salta la cartella nascosta `.github`, crea manualmente `.github/workflows/build-apk.yml` incollando il contenuto del file corrispondente.
3. Vai nella scheda **Actions**: al primo avvio, senza Secrets, GitHub compilerà automaticamente **SpesaSmart-Debug-APK** (`app-debug.apk`).

### Firma Release permanente (consigliata per futuri aggiornamenti)
Così potrai installare i futuri aggiornamenti direttamente sopra l'app esistente senza perdere menu, dispensa o prezzi imparati dagli scontrini:
1. In **Actions** -> **Genera Chiave SpesaSmart** -> **Run workflow** (imposta e annota una password).
2. Scarica l'artefatto `Chiave-Fissa-SpesaSmart` e copia il contenuto di `spesasmart_base64.txt`.
3. In **Settings -> Secrets and variables -> Actions -> New repository secret**, crea:
   - `KEYSTORE_BASE64`: il testo Base64 di `spesasmart_base64.txt`
   - `KEYSTORE_PASSWORD`: la password scelta
   - `KEY_ALIAS`: `spesasmart`
   - `KEY_PASSWORD`: la stessa password scelta
4. Rimuovi `.github/workflows/keygen.yml` e lancia **Build SpesaSmart APK**: otterrai **SpesaSmart-Release-APK** (`app-release.apk`).

## 2. Configurare il Motore AI nell'app
1. Apri l'app -> scheda **Profilo** -> sezione **Motore AI (BYOK)**.
2. **Opzione consigliata (anche con tier gratuito limitato):** **Google Gemini** (`gemini-3.5-flash-lite`), ottieni la chiave su `https://aistudio.google.com`.
3. **Alternativa:** **Anthropic Claude** (`claude-sonnet-5-5` o `claude-haiku-5-5`), API a consumo su `https://console.anthropic.com`.
4. Incolla la chiave, premi **Salva AI** e poi **Test API**. La chiave viene cifrata in locale tramite `AndroidKeyStore` (AES-256-GCM) e inviata solo al provider scelto.

## 3. Sicurezza alimentare e prezzi
- Le stime iniziali dei prezzi sono **indicative** e diventano realistiche mano a mano che scansioni i tuoi scontrini reali o modifichi il listino in **Profilo -> Listino prezzi personale**.
- Le analisi AI di foto, scontrini e volantini e i filtri allergeni possono commettere errori: **controlla sempre le etichette reali dei prodotti** in caso di allergie o intolleranze.
- Nessuna telemetria, nessuna pubblicità e nessun server proprietario intermedio.
