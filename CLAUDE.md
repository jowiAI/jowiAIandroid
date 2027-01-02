# jowiAIandroid — Jowi (Workis) Android app

Native Android port of the SwiftUI app at `~/Documents/swiftUIProjects/jowiAIs`,
talking to the same Django API (`~/Documents/pythonProjects/jowiAI`).
Read those repos' docs before changing API or brand code:
`jowiAIs/docs/API_CONTRACT.md`, `jowiAI/docs/WORKIS_BRAND_TOKENS.md`, `WORKIS_ARCHITECTURE.md`.

**Parity ledger: `jowiAIs/docs/ANDROID_PARITY.md`.** Every iOS change Android must
mirror lands there as a dated entry (iOS commit · what · OPEN/DONE/SKIP). Closing an
entry = write the Android commit hash next to it. Section 1 carries the standing rules
(markdown keys are rendered, navigation/selection grammar, cell-exit autosave + green
tick, status never color-only). API shapes are never repeated there — API_CONTRACT.md.

## Stack

- Kotlin (built-in via AGP 9.3.x — no `org.jetbrains.kotlin.android` plugin), Jetpack Compose (BOM), Material 3
- Gradle 9.7.1 wrapper; build from CLI with:
  `JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew assembleDebug`
- Package / applicationId: `ai.workis.jowi`. minSdk 26, compileSdk 37, targetSdk 36.
- Tester builds go through **Firebase App Distribution** (project `workis-app`, group `ekip`):
  `JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew assembleRelease appDistributionUploadRelease`
  signs with `keystore/jowi-release.jks` (keystore.properties, both gitignored), uploads the APK and mails the group.
  Before every upload: bump `versionCode` (the same code is refused as a duplicate) and rewrite `app/release-notes.txt`.
  Auth = the Firebase CLI login on this Mac (`firebase login`, interactive — the owner runs it). Testers / groups:
  `firebase appdistribution:testers:add --group-alias ekip a@b.c --project workis-app`, groups `appdistribution:group:create`.
  The Play Console (internal testing, AAB) is the store road later; nothing here depends on it.
  DEBUG builds are signed with the same upload key whenever `keystore.properties` is here (the one fingerprint Django's
  `assetlinks.json` names — the debug key is not on that list): App Link and passkeys work against prod, and a debug build
  installs over a tester build. Without the file the default debug key signs and neither is verified.
- In place: Retrofit + OkHttp + kotlinx.serialization, EncryptedSharedPreferences (token),
  BiometricPrompt gate on launch (ui/BiometricGate.kt — skips when no lock/biometric enrolled),
  per-app locale via AppCompat, prefs in SharedPreferences (`workis_lang`, `workis_appearance`).
- Chrome Custom Tabs via `openInApp()` (ui/components/Markdown.kt) — every `workis.ai` link
  in consent texts opens in-app; catalog markdown (`**bold**`, `[label](url)`) renders
  through `MarkdownText`.
- Push (ledger 45, `data/PushService.kt` + `WorkisMessagingService`): the FCM carrier — Django's `push/register|unregister/`
  with `platform: "fcm"` (explicit; token as it comes, never hex), `{success, ready}` (`ready: false` = stored, carrier not
  switched on → `notificationsServerOff`). The build is DORMANT without the owner's `app/google-services.json` (gitignored):
  the google-services plugin is applied only when the file exists, FirebaseApp never initialises, `tokenSource` stays null and
  the Hesap footer reads `notificationsBuildOff`. Messages carry `data.scopes` as a JSON-array STRING (comma list also read;
  `thread-id` the fallback) — foreground = no banner, the `ChangesWatch` screens re-read; a tap on the system banner (channel
  "workis", the slash glyph, kiremit) lands in `MainActivity` (singleTop) → `PushService.tapped` → `openScope` picks the
  Pazar tab and `MarketRoot` opens the first scope's page. The push never carries the record. Hesap › Bildirimler is the
  person's choice, off by default; POST_NOTIFICATIONS asked only there.
- Agreement paper (`ui/components/AgreementPaper.kt`) is shared by wizard step 04 and the
  expert screen; its text comes from `GET /workis/agreement/?role=|key=` and the PDF renders
  natively (android.graphics.pdf.PdfRenderer, `PdfPages`). Never hard-code a PDF path.
- Jowi tab (`ui/screens/JowiScreen.kt`) is the SERVER's thread (`GET ask/history/`, shared with the
  web drawer; no device storage): `ask/preview/` before every send (10 s, fallback = typed text),
  policy-B stamp + 👍/👎 via `ask/like/`, match card, "Aç" links in-app. OkHttp read timeout is 60 s
  (deliberate: raised to 90 s on 2026-09-09, back to 60 s on 2026-09-11 — the same as iOS's URLSession default on `/workis/ask/`). `handedOff` (ledger 70) on the live reply and on history rows (`source == "handoff"` reads
  the same) draws `WorkisIcons.People` + "Ekibe iletildi" in the stamp's slot — icon + words, never colour alone. Answers are
  md_lite blocks through `AnswerText`, never plain text.
- Server Markdown (expert guide) renders through `MarkdownDocument` (ui/components/) — the dialect in
  API_CONTRACT (##/###, > quote box, GFM tables, lists, `code` chips). Never re-author guide text.
- Partner seat (role 1) lives in `ui/screens/partner/` (Django `docs/WORKIS_PARTNER_API.md`): `PartnerStore`
  (Graph.partner) holds the `company/` verdict — 2xx = Pazar tab (Listeler / Teklifler by seat), 403
  `seat:"none"` = Başvuru tab (SeatlessScreen), `"operator"` = no partner tab. Hesap shows `CompanySections`
  whenever a firm answered. MONEY ON THIS SURFACE IS A JSON NUMBER → `WorkisMoney.text()` (2 fraction digits,
  app locale), never a decimal string. `text/polish/` only suggests — applied on the user's tap, never automatically.
- Login's Jowi tab (ledger 60): `GET workis/public/home/?lang=` (data/PublicHome.kt, cached per language in prefs, drawn
  offline) gives the intro, five cards and the 12-page story; `how` opens `StorySheet` (ui/screens/), the other four POST
  `apply/ask/ {card, lang, vk}`; a free question there carries `surface: "home"`; a story-page question `story: <id>`.
  `vk` = `Graph.visitorKey` (one UUID per install, never tied to an account). Content is the server's, never in strings.
- Film button (ledger 170): `apply/ask/` › `film` is taken only when it starts with `https://youtu.be/` (`filmAddress`, StorySheet.kt) →
  ONE `FilmWatchRow` (`film_watch`, `WorkisIcons.PlayCircle`, the story offer's look, under it when both stand) on the login's thread and
  under a story-page answer; a plain ACTION_VIEW opens the address as sent (YouTube app or browser), never `openInApp()`. The app builds
  and stores no address; the threads are in memory only. `stores` is not read.
- Social marks (ledger 186, `ui/components/SocialMarks.kt`): `public/home/` › `social` is kept RAW (`JsonElement`, cached with the
  rest) and read by `PublicSocial.drawn` — known id (linkedin · youtube · x · instagram · facebook, the web's `_social.html` Remix paths
  as `ImageVector`s) and an `https://` url, server's order, anything else skipped silently. 19dp glyph / 36dp target / 6dp apart,
  `faint`, centred; label "Workis · name"; a tap = plain ACTION_VIEW (never `openInApp()`). Login: above the footer line; Hesap: under
  the version line. Fed by `PublicHomeStore.social` (kept copy first, one fresh read per process unless the Jowi tab brought one).
  Nothing to draw = no row, no gap.
- Lists (ledger 63): the title renames in the bar only while `draft`/`quoting` (`POST lists/{id}/rename/ {title}`; 400/409 sentence =
  the screen note, title falls back). Seller labels are drawn AS THE SERVER SENDS them — a virtual seller already carries "/ NAME",
  never prepend anything for `verified == false`; `virtualInvites[].name` is raw, draw "/ " + name. A row with no `candidates` shows
  "/ Workis" (`sourcedSeller`) — the app's own word, the API row has no seller. Need card (Jowi tab): question first, components folded
  to `core` while open, the main composer answers the open card (placeholder = the question); no field on the card.
- Jowi's stage on a draft list (ledger 66): `ui/screens/partner/JowiStage.kt`, a SECTION above the rows (never a sheet), one row
  at a time (tapped badge → first `askUse` → first `better` not yet bound). A chip only fills the line; `POST lists/items/{id}/use/
  {use}|{skip:true}` → `{card|null}`; "Buna geç" = bind `{cpid, sellerId}`; "+ Ekle" = add door with `fromItem` (the stage stays on
  the source row). Add replies carry `askUse` (camelCase only — `ask_use` is the web door's) → the stage opens on the new row. No price
  on the stage; its buttons are bordered — "Teklif iste" stays the page's one fill. `use` on a row decodes tolerantly (`PLUseTolerant`).
  Ledger 67: `bind/` answers `card | null` — the row's card after the bind; it stands for the row at once (`stageCards`, a null drops
  the stale one) until the re-read. The app NEVER derives a switch: after "Buna geç" the server says `fits` + `switched {from,to}` and
  the stage draws "Bu ürüne geçildi · <to>" where the alternative stood. Ledger 68: an empty variant price reads `priceWorkisAsks`;
  `priceOnRequest` is only the seller's own price-field placeholder.
- Console Panel (ledger 61, `ConsoleRoot.kt` `ConsoleHome`): the web's order tile for tile — two big tiles (Yeni başvurular with
  "N onay bekliyor" only above zero · Bekleyen soru with "en eski N gün"), count rows (Partnerler · Yazışmalar · Uzmanlar half-row,
  coordinator only), two activity tiles (Aktif koltuklar · Aktif firmalar carrying "N liste · N teklif · N sipariş"), the sidebar's
  doors (Bilgi · Ürünler · Gruplar), "Jowi yanıtladı" with ALL sources (>3 → two a row) and up to eight topics, then "/ Soru
  konuları" as its own section. Yazışmalar counts OPEN threads (`openConversations`, else open rows of the list), never the raw size.
  Ledger 133: the two activity figures are ONE plain card split by a hairline (read, not doors), and the doors are one content card
  per group (`DoorGroup`: Ağ = Partnerler · Uzmanlar · Yazışmalar with counts · Tedarik · Katalog · Finans, then Sistem alone, no
  heading) — three abreast, icon over name, count top-right, hairlines between; only held pages, an empty group not drawn, a lone
  door a full-width row. Ledger 285: with both `panel` and `system` held, `console/system/` › `faultCount` is read whenever the Panel loads and the
  Sistem row prints it (mono, before the chevron) only above zero. The headings are stored in capitals — never upper-cased in code. A console without the Panel keeps its door list.
- Yazışma seat hues (ledgers 150 / 152, `ThreadScreen.kt` `seatHue`), keyed on the message's `seat` as sent: another seat's card = the
  common card + a 3dp LEADING edge and the "NAME · ROLE" line in the seat's ink (buyer `accentText` · seller `beige`, edge at 50% in light ·
  carrier `success`); the reader's own bubble = no outline, a 3dp TRAILING edge — buyer on `border` grey (never `accentSoft`), seller on
  `beigeBg`, carrier on the common card with its message text green (green is a result on this screen, never a ground). An unknown seat
  (`coordinator`): no edge, name `faint`, own bubble as the buyer's. System lines, Jowi's card, the withdrawn trace and "kargo" carry no hue.
- Alım hafızası (ledger 54): the order thread's `kind: "private"` reply keeps the sent words → "Tabloya ilet" re-posts them with
  `audience: "table"` (ORDER door only). The satisfaction tick (`SatisfactionCard.kt`, `SatisfactionTicks`) is drawn from the confirm
  reply's `satisfaction` right under the confirmation (Onaylar + the order stage) and as Onaylar's last section — words as sent,
  `counts.satisfaction` never in total, `reasons[]` → `reason`. Ledger 232: the three answers are full-width radio rows (40dp, empty circle |
  ticked circle in accent text, chosen label semibold), the reasons square-mark rows; the mark moves at the tap and goes back on a refusal. Buyer Panel: `GET memory/nudges/` rows between "Sizde" and the
  doors (`NudgeRows`), the button = `link.text`, a failed read draws nothing. The need/match cards carry `destination` (the "→ …" line
  above the button, "değiştir" sheet, `needsChoice` chips; build sends `{into}`|`{newTitle}`, collect `listId`|`title`) and `memory`
  (the line above the reading; chips tick rows LOCALLY by `partnerId`, never sent) — `JowiCardMemory.kt`; history rows carry neither,
  the session keeps its values (`destPicks`/`keptMatch`/`KeptNeed`).
- Console gate (ledger 113): the console opens on `auth/workspaces/` → `workis.console` (`{seat, pages, jowi}` | null), NOT on role
  3/4 — the role decides only while that answer is pending or when the key is absent (`WorkisSide.consoleSent`; `ConsoleKey` keeps a
  sent null apart from an absent key). Doors come from `pages` (`ConsoleScreens` in `ConsoleRoot.kt`); without `panel` no
  `console/summary/` call, the root is a door list and the first page opens once per launch; `jowi: false` takes the Jowi tab off.
  `seat` is read for no permission. Kargo (ledger 114, page `cargo`) = `ConsoleCargoScreen.kt`.
- Console pages of ledger 128 (`ConsoleSourcingScreen.kt` + `ConsoleSourcingSheet.kt`, `ConsoleRegionPnlScreen.kt`, `ConsoleCoverageScreen.kt`,
  `ConsoleMarketScreen.kt`, `ConsoleSubscriptionsScreen.kt`, `ConsoleSystemScreen.kt`): page keys `sourcing · coverage · market · pnl · subs ·
  system`, drawn ONLY from `workis.console.pages` (never by the role fallback — a seat without them gets 403), on the Panel as doors under the
  older tiles two to a row. Each screen takes `onBack` and draws its own `ConsoleSub` bar and inner pages. Tedarik: the board draws the server's
  `chips` (fallback `counts`), a request is ONE `…/sheet/` answer drawn by row or by firm, re-read after every act and every 20 s while a
  research runs; never drawn: "TRY iste", `relay`, `rows.pickable`, `funnel.firms`; the inbox connection form is web-only. Bölge K/Z:
  `totals` / `params` are snake_case, `why.words` / `why.legs` printed whole. Kapsama is the web's snake_case JSON; research firms stay raw
  `JsonObject`s and go back to `batch/` untouched; the two research calls use `CoverageNet.slow` (150 s read) — the shared client stays 60 s.
  Sistem: a pilot's page ticks are saved as the FULL list. Money on these pages is a JSON number.
  Ledger 129: these pages print the SERVER's labels — Tedarik chips `label`, K/Z `kindLabel` → `kindLabels[kind]`, Kapsama `statusWords` /
  `stateWords` / `noteWords` (a sent-but-empty `noteWords` prints nothing), `message` after `cost/` and `paid/`; the app's own tables are only the
  fallback for an older server, icons and colours stay keyed on the codes. The sheet's sentences are icon + words with no capsule.
  The sheet's grounds (ledger 135, replacing 129/134): NO tinted ground — every head on `surface`, a 3dp kiremit-500 edge down the leading
  side of a row's head whose `tone` is `k`, and what a head opens on the table ground (ledger 139: dark `tableGround`, light `beigeBg` at 16% over `surface`) with
  `tableBorder` separators and `tableFaint` for every faint word there; a band token
  (`accentSoft` · `beigeBg` · `successBg`) is the ground of a short note, never of a block. Blue there (ledgers 140/141): the head's
  "N firma sizi bekliyor" chip is a door — firm face, scrolled to the first firm with `needs` — and on the firm face and the firm's own
  page that firm's `words` are blue with the hand up to and including the first ": " and kiremit after it (ledger 143; no colon = blue
  throughout; no edge on its head); by row the sentence stays kiremit. On the board (ledger 144) a row whose `stand.code` is `"you"` draws
  its tag blue with the hand and the `you` chip's dot is blue — the key is the server's code, nothing derived. `tableBorder` /
  `tableFaint` (ledger 138) are the hairline and faint ink ON a table ground; in light they equal `border` / `faint`.
- Buyer's request process + own rate (ledger 128, `ui/screens/partner/ListProcess.kt`): `process` under the stage strip of the request page
  (stages as sent, done green tick + word · now kiremit dot + word · next hollow; non-member firms as counts only). `proposal.ownRate
  {base, currencies}` → `OwnRateBox` above the comparison; the rate lives in prefs `workis_ownrate_<listId>`, is sent to NO door, only adds
  "≈ …" beside a price and one approximate total — the lowest mark, the shortcuts and the award body never read it.
- Secured payment off (ledger 163): `company/` › `securedPaymentOff` → `securedPaymentOff()` / `payWords(on, off)` (`PartnerShared.kt`).
  Ledger 165: a seat without `company/` takes it from `auth/workspaces/` › `workis.securedPaymentOff` (`WorkspacesStore.securedPaymentOff`,
  the last SENT value — an absent key changes nothing; never sent = the old wording). While true: Otonomi hides the auto-fund switch and `autoReleaseDays` reads `auto_accept_delivery`;
  payment term 0 reads `vade_on_delivery` (Quotes, the order letter's facts); confirms take `ap_overdue_cancel_confirm_open`,
  `ap_confirm_delivery_open_account`, `line_mark_delivered_confirm_open`. The terms card's `choices.payment.secured == false` names the
  escrow segment `term_pay_on_delivery` + `term_pay_on_delivery_hint` under it — the value sent stays `escrow`. Console market figures untouched.
- Open account (ledger 164): a firm without `sellerSetup` gets "Banka hesabı" (`CompanySections` `BankSection`, `company.bankAccount`,
  the same `company/seller-setup/ {iban, holder}` door). Cari (`LedgerScreen.kt`): an open invoice prints `officialNumber` / `payee`
  (selectable) and borderless doors from `canCollect` · `canDeclarePaid` · `canBindOfficial` → `POST invoices/{id}/collected|paid-declared/
  {ref?}` · `official/ {number}` via a one-field dialog; the sentence is the beige note on top, then a re-read. an account line's side is `roleLabel` as sent (ledger 224; the app's two words only when absent, never from `role`). `workisFees` = "Workis
  faturaları" on top (blocked line, accrued per currency, invoices with paid tick | due + overdue, `payInto` while one is unpaid). No files.
- Asking with a photo (ledger 119, `ui/screens/JowiPhoto.kt`): the "+" inside the ask field (system camera via `TakePicture` into
  `cache/photo`, system picker — no permission of the app's own), drawn only on a buying seat (`workis.canAskPhoto`, else not console
  and not expert). The photo waits in the view model (`staged`), leaves as multipart `image` (JPEG, long edge ≤ 2000) with `q` or
  alone, never through `ask/preview/`; a photo-alone row's text is `PhotoMark` and is never printed. The second call (ticks, chip,
  "Listeye ekle") is JSON with `item` + `photoKey` — the photo is never re-uploaded.
- A product's small picture opens large (ledger 153, `ui/components/ImageZoom.kt`): every product thumbnail on the Jowi tab (match
  rows, photo suggestions, the asker's own photo) and on the list page (candidates, search lines — 44dp when `img` is not empty) is
  a `ZoomThumb`, its OWN clickable: the tap ONLY enlarges, never picks, adds or ticks. `ImageZoomDialog` shows `r=card` at once, the
  name under it, "Tamam" / back closes; pinch + double tap zoom, past 1.5× the original (`r=master`) is fetched ONCE and swapped in.
  No key → nothing to tap. Images go through `ImageCache` (the shared client) — no image library.
- A finished move is not the home page's (ledger 222, `PanelDesk.kt`): `ask/history/` rows carry `settled`; Jowi's row on the Panel
  reads NOTHING when the LAST row's `settled` is true (`lastTurnSettled`) — no earlier turn is looked for. The Jowi tab's own history is
  unchanged; "finished" is never derived from `listId` / `handedOff`. Ledgers 255 / 256: the empty day's "Son hareket" line is the
  SERVER's business move — `GET badges/` › `lastMove {at, text}` → "`panel_last_move` · when — text" (mono 11, faint, two lines); no
  `lastMove` = no line, never built from a Jowi answer. `BadgesViewModel.lastMove` is kept apart from the circles: `badges/seen/`
  answers without it.
- A carrier's owed transport quote is a "Sizde" row (ledger 256, `transportOwed`): a `cargo/transport/` request with `status == "open"`
  and no `quote` → "`transport_quote_action` · route", the number under it, door = Kargo (`MineRow.Transport`, after the invitations).
- Jowi's two feedback buttons (ledger 257, `Thumbs` / `ThreadThumbs`): a `FlowRow` — side by side when both fit, else one under the
  other; a label is one line, never wrapped inside its capsule.
- "Tahsil ettim" on an order's page (ledger 255, `OrderStageScreen.kt`): job `collect` with an `invoiceId` and not `suspended` → the door
  under the invoice's facts; Cari's own dialog (invoice number, optional receipt no) → `invoices/{id}/collected/ {ref?}`, the sentence is
  the page note, the stage is read again.
- Tab sets: role 3/4 and 5 → Panel · Hesap · Jowi; others → Pazar|Başvuru · Hesap · Jowi. Talepler (`cases/`) is retired.
  A DRIVER seat (`workis.scope == "driver"`, ledger 187, `WorkspacesStore.isDriver`) → Rotam · Hesap only (no Pazar, Başvuru, Jowi;
  `company/` not asked); the scope is kept in prefs `workis_seat_scope` (no Pazar flash on launch) and wiped on sign-out.
  `GET auth/workspaces/` (`Graph.workspaces`, read once per session) adds Kararlar when a HOSPITALITY room exists, takes Başvuru
  off, and takes the Jowi tab off when the account is Jowi-only (a room and `workis.hasSeat != true`).
- Kararlar (ledgers 20–33, `ui/screens/decisions/`, `data/DecisionModels.kt`): the Jowi HOSPITALITY surface — a hotel manager's
  own decisions and whether the staff were told; NOT behind the seat wall. ONE door: `POST jowi/entry/` says instruction |
  question | unsure — the app never classifies; `kind` may only ever be `"question"`. No confirmation step (the Jowi tab's send
  rule); a MATERIAL rewrite is the one two-reading card. `restated` IS the record's sentence; `subject` is never drawn. The
  questions card draws no `restated` until the re-preview with `answers{}` comes back without questions (`settled`); a follow-up
  question JOINS the card; changing an answer drops the ones after it; `duplicate` = two plain buttons, "" closes without a POST.
  Delivery is three states with icon + words (`deliveredAt` / `deliveryError` verbatim / still going). The record is whole: no
  delete, no edit; "Geri çek" only on `canRetract`, the row stays with its trace. The live turn is two bubbles (hers = the
  yazışma's "mine" style); answered turns stay as an in-memory conversation (`history`, last 6, record items too, the quoted turn
  LAST), long-press = Kopyala · Yanıtla (`replyTo` on every door of that sentence), `trail` = "Dayanak". A refusal sentence is
  shown only when the server sent a `code`. Nothing is stored on the device.
  Başvuru (ledger 55, `SeatlessScreen`): on `seat:"none"` with `application: null`, `emailConflict: false` and the invitations
  answer in and EMPTY, the native wizard opens itself ONCE per tab life (`applyAutoOpened` in `MainScreen`, never a flag on the
  screen — it leaves the composition while the wizard is up); back from the intro = the plain page. `emailConflict: true` appends
  `seatlessConflict` under the text and never auto-opens. `applyUrl` is only the signal; the wizard prefills the signed-in address.
- Gruplar (ledger 62, roles 3|4): `ui/screens/console/GroupsScreen.kt` + `data/GroupsModels.kt`. ONE page: `GET console/groups/?sector=`
  is the whole screen and every POST answers the page re-read with `message` spread at the top level — the state IS the last
  answer; every body carries `sector` (the slug on screen). Actions never on Genel, never without `canWrite`; each behind its
  own flag (`renamable/movable/deletable`). The × on an alias chip and "+ başlık bağla" are their own clickables.
  Ledger 65: two tabs when `canWrite` (tree · headings); the headings tab is `GET console/groups/headings/` then
  `headings/suggestions/` ONCE after the list renders (slow, cached an hour) — a bind re-GETs `headings/` only and keeps the
  picks. The ONE group card is `ui/screens/console/GroupCardSheet.kt` (Jowi's picks · New group over `targets` · search over
  `groups`); it only chooses, the caller posts (`headings/bind/ {key, groupId} | {key, name, toSectorId, parentId?}`; on Ürünler the
  review cell `{field:"category", value: groupId}`, a new group via `console/groups/add/` found by name in the page, then the cell).
  Ürünler reads `seller/catalog/group-suggestions/` once per screen; "New group" rights come from the headings door, console mode only.
- Ürünler review list (ledgers 18/19, `CatalogScreen.kt` `ReviewSections`): grouped by `families[].category` AS SENT (the server
  normalises it; `categoryHint` is never the key). Two filter CHIPS that combine — Belge from `ingestionId` named by
  `ingestions[].label` (never assembled from filename/kind/brandHint), Marka from `brand` — drawn only with two+ choices, counts under
  the OTHER filter, selected = kiremit border, 0 = disabled, tap again clears. The family hero is `heroKey` (primary `media[]` row,
  `imageKey` fallback). The upload footer carries `uploadOneDocNote`.
- Canlı katalog (ledgers 159 / 160, `CatalogScreen.kt` `LiveSections`): "Görünenlere iskonto" under the search box (accent text, never
  a fill; hidden on a `near` or empty search; while slices arrive a tap only says `discount_shown_wait`) — the rate is sent AS TYPED,
  `POST seller/catalog/discount/` first with `dry: true`, the confirm dialog asks with the SERVER's `n` / `pct` / `was`, then the same
  body without `dry`; search closed → `productIds`, search open → `productIds: []` + `q` + `qProductIds`. Brand chips (`brandChips`,
  folded by `catalogBrandKey` = the web's `brandKey`) are built from the BANDS, counted in `nFamilies`, Turkish order, two or more
  only; the choice (`liveBrand`) is the live tab's own and narrows bands, search rows and the discount's ids. A live row carries
  `discountPct`: the small line ends with it, the edit sheet starts with it and sends it only when changed (empty never sent).
- Brand clash (ledger 154, `FamilyScreen.kt` `BrandClashSection`): `brandClash` on a PROPOSED family = the same codes are live under another
  brand; the server asks, the app answers through the cell door (`{field: "brandClash", value: "same" | "separate"}`) and reads the family
  again. Two plain rows, never tinted; approve is NOT blocked — the server's 409 sentence is printed as sent.
- Hesabımı sil (ledgers 162 / 166, `ui/screens/AccountDeletionScreen.kt`): the LAST group of Hesap › Güvenlik (person-minus icon,
  ink label, not red — never a row on Hesap itself, whose last action is "Çıkış yap" alone) opens the page of `workis/account/deletion/`
  (GET · POST `{confirm: e-mail}` · DELETE). It prints `removes` / `keeps` / `waits[].text` AS SENT, one sentence a row — no sentence of the
  app's own; the field's placeholder is `email`; the trash row (danger ink, never a kiremit fill) says `delete_account` with no waits,
  `delete_account_request` otherwise. `request` not null (or a POST's `done: false`) = the waiting form: beige hourglass line + "Talebi geri
  al" (DELETE) instead of the field. `done: true` + `scope: "full"` → every key is dead: `Graph.auth.signOutLocally()` + `ImageCache.clear()`,
  NO server call (no logout, no push unregister); `scope: "workis"` → `company/` and `auth/workspaces/` re-read, the page closes.
- The driver seat (ledger 187, `ui/screens/partner/DriverScreens.kt` + `data/DriverModels.kt`; Django `2026-12-19_surucu_koltugu.md`):
  a driver walks only its route's doors — every other answers 403 `code: "driver_seat"` (reads, `changes/`, `push/`, `company/` too).
  `company/` answering that code → `WorkspacesStore.markDriver()` + `auth/workspaces/` re-read (an invitation just accepted crosses
  over this way; the seat verdict is left as it was). Hesap: role reads `driver_word`, no Bildirimler. Rotam (`GET|POST cargo/driver/`):
  name, "carrier · Sürücü", ONE switch whose label is the state word + icon (Müsait ✓ / Meşgul ⏸), `checked` = the server's last
  answer (moves only with `{driver}`; a refusal is the note), `driver_switch_note` under it; runs "plate · Bugün|Yarın … done/total
  durak"; a stop = seq, Alış|Teslim, "district · place", street, "number · n koli · deadline" (late = triangle + word); open pickup →
  the existing `PickupSheet` → `cargo/runs/{id}/stops/`, open delivery → the shared `DeliverOtpSheet` → `shipments/{id}/deliver/`,
  done = ✓ + hour; every stop "Firmaya yaz" (+ " · talk"). No runs → `driver_no_work`, 404 → the server's sentence; pull to refresh,
  `ChangesWatch("cargo")` (ledger 296). İç yazışma (`CrewTalkScreen`, `cargo/shipments/{id}/crew/`): title = number, `note` with a lock as sent, rows
  "name · Sürücü · stamp" + text, `crew_empty`, the typed text stays until the POST answers (the answer is the whole room); no delete,
  no edit. Doors: the driver's stop and a bordered steering-wheel circle on each Kargo shipment row (`MarketDest.Crew`). Sürücüler
  (Rotalar → `CarrierDriversScreen`, `cargo/drivers/`): name · `phoneMasked` · state icon + word (unknown = as sent), `consent`
  under the list, "Sürücü sayfam" (a `me` row → `DriverView` with a back); `canManage` → "+" (`DriverAddSheet`: name, phone, e-mail;
  "Kendim sürüyorum" = `{self: true, phone}`, hidden once a `me` row exists) and swipe "Çıkar" behind a confirmation (409 = the
  sentence). Araçlar: a tap corrects (the same sheet with `id`, body `DriverBodies.vehicle`), "Araç kimin" Özmal | Sözleşmeli (Save
  waits for `ownerName`), "Sürücüler" ticks — a driver not `ready && available` shows its state and cannot be ticked, `driverUserIds`
  sends only tickable ones; the row adds "Sözleşmeli · owner" / "Özmal" and the drivers' names. Order card: `shipment.driver.plate`
  → "plate · vehicle · name" (truck), `phone` → "Sürücüyü ara · number" = ACTION_DIAL (no permission).
- A vehicle's type (ledgers 193 / 194, `VehicleKind` in `LogisticsModels.kt`, `CarrierRunsScreen.kt` `VehicleSheet`): the picker
  (`KindPickerRow`, a dropdown) is `cargo/vehicles/` › `kinds[{key, label, measures, door}]` in the server's order, labels as sent,
  the `key` sent as `kind`; the four old words only for a reply without `kinds`. A new vehicle starts with NO type
  (`cargo_vehicle_kind_choose`, Save waits; the fallback list keeps `panelvan`); a record whose `kind` is not on the list gets its own
  row FIRST with its `kindLabel` — saving never changes its type. The chosen type's non-empty `measures` / `door` are read-only rows
  (`cargo_vehicle_load_space`, `cargo_vehicle_door` under it) as sent, `cargo_vehicle_load_space_note` when either stands. A refused
  `kind` (400) is the server's sentence in the sheet. The console's type table (`console/cargo/vehicle-types/`) stays web-only.
- Vehicle type table (ledger 195, `ui/screens/console/ConsoleVehicleTypesScreen.kt` + `data/VehicleTypeModels.kt`, `GET|POST
  console/cargo/vehicle-types/`): Kargo's "Tarife" face ends with ONE bare row `console_vt_title` (Truck) → the table as Kargo's inner
  page (`ConsoleCargoScreen(onBack)` draws its own `ConsoleSub`; back returns to the same face). Rows in the server's order: `label`,
  under it `measures` · `console_vt_door_word` + `door` (non-empty) as sent, trailing `volume` "%.2f m³"; `on: false` = faint +
  MinusCircle + `console_vt_closed`. Footer `console_vt_hint` (+ `console_vt_read_only`). `canWrite` alone draws the "+" and makes rows
  open the sheet — never the role. Sheet: TR / EN names, `console_vt_class` dropdown over `classes` (the `cargo_kind_*` words, an
  unknown class as sent), `console_vt_place` stepper 1 … count (count + 1, preset there, for a new type), load space / door measures
  seeded "%.2f" (a point, as iOS) and sent AS TYPED as strings ("" = none); no `key` on a new type. Confirm `console_vt_add` |
  `cargo_vehicle_save`, waits for the TR name, busy-guarded, the sheet does not dismiss mid-call; an existing type's last row
  `console_vt_close` | `console_vt_reopen` → `{key, on}`. No delete. A 2xx's `types` is the list (it carries no `classes` / `canWrite`
  — the page keeps the ones it read); a 400's `error` stays in the sheet (`code` unread).
- The seller says the load (ledger 196, `data/QuoteLoad.kt`, `QuotesScreen.kt`, `TransportModels.kt` `TransportLoad` / `TransportLoadHint`):
  the quote form's section `quote_load_title` under the terms — the largest piece as three centred decimal fields with "×"
  (`quote_load_w/l/h` placeholders), `quote_load_weight`, `quote_load_packages`, footer `quote_load_hint`; never in the Send guard.
  `QuoteLoad.terms()` puts only the filled ones, trimmed and AS TYPED, into `terms` (`pieceW` · `pieceL` · `pieceH` · `weightKg` ·
  `packages`); they ride the draft, and `fromDraft` reads `piece_w…` | `pieceW…`, number or text. The server judges; its 400 sentence
  is the form's error. Kargo's request and the quote sheet (`TransportPlaces`) and the driver's `DriverAskCard` draw `LoadSaidLine`
  under a pickup ("`transport_load_said`: words · packaging", only what was said) and `LoadHintLine` after the last place
  (`WorkisIcons.Lightbulb` + "`transport_vehicle_hint`: hint — `transport_vehicle_hint_note`"). `load` / `loadHint` decode tolerantly;
  anything but an object reads null. `TransportAnswer.suggest` runs AFTER `take`: the hint's vehicle fills only an EMPTY form and only
  when `vehicles` offers it; an earlier quote and "Bunu al" win, nothing locks. The driver's vehicle picker is never pre-filled. The
  buyer's comparison draws the server's `load` term row as sent.
  Ledger 197: under the seller's own SENT quote, `quote.termsWords[{key, label, text}]` (`TermsWordsTolerant`: the non-empty `text`s,
  server's order, no labels) is ONE flowing line joined with " · ", up to four lines — the stated load shows here; absent, empty or
  another shape → the older line built from `quote.terms` stands. The load sentence is never built from the raw `terms` numbers.
- The preparing seat (ledger 188, `data/SeatApprovalModels.kt`): `request-quotes/`, `seller/invitations/{id}/quote/` and `lists/{id}/award/`
  may answer 202 `code: "sent_for_approval"` (`SeatApproval.SENT`, no `held` / `invitation` / `orderIds`) — NOTHING moved: the sheet closes,
  `message` is the page note, the screen is re-read; an award keeps its picks and opens no order. Onaylar's FIRST section is `GET
  approvals/seat/` (`ApprovalsViewModel.seat`, read beside the inbox, a failed read draws nothing): title `ap_seat_title` (`canApprove`) |
  `ap_seat_mine`; row `actLabel` · `label` · "`ap_seat_by` name · stamp", `changed` = triangle + words; plain text actions, one POST each
  (`approvals/seat/{id}/approve|decline|withdraw/`, decline's dialog sends `{note}` only when written) — a changed row offers "Aç" first
  and accented and no approve; "Aç" = the list (`list_rfq` / `list_award`, `objectId`) or the seller's requests (`quote_send`). The answer's
  `message` (a refusal's `error`) is the note, a 2xx's `waiting` replaces the board. The Panel's door count is `doorCount` (`counts.total`,
  else the board's rows). Ekip: `Team.seatSentence` = `seatNote`, else `viewSeatNote` under `canTrade == false`; the icon (ledger 189, `Team.readsOnly`)
  is the eye while `viewSeatNote` is filled (a view seat only), the pencil otherwise — never by `canTrade`, false for a preparing seat too.
- The invitation by its link (ledger 188, `data/InviteLinkModels.kt`, `SeatlessScreen.kt` `InviteLinkFlow`): the token is the UUID after
  `/davet/` (`InviteLink.token`: inside a whole pasted message, or bare; lower-cased; none → `invite_link_bad`, no request) →
  `GET team/invitations/link/{token}/` → the SAME `AcceptSheet` (`ownAddress` not blank → `invite_link_own_address` + the address above the
  consent), the yes to `…/link/{token}/accept/`, then `company/` + `auth/workspaces/` re-read; refusals are the server's sentences
  (`linkCall`). Doors: the link icon on the seatless screen, a third dashed door on the wizard's intro (signed in only). App Link: the
  manifest takes ONLY `https://workis.ai/workis/panel/davet/<36 chars>[/]` (`pathPattern`, never a prefix — the quote correspondence under
  it stays in the browser), `MainActivity.takeInviteLink` checks the path (`tokenFromLink`; not ours → handed back to the browser) and
  keeps the token in `InviteLinkInbox` (memory only); `MainScreen` opens the flow once a session stands. Verified only when Django serves
  `/.well-known/assetlinks.json` for `ai.workis.jowi`.
- The driver's invitation (ledger 188, `CarrierRunsScreen.kt`, `DriverModels.kt`): the add form needs name + phone (`email` sent only
  when written, `driver_invite_note` under it); a row's `invite` → `driver_invite_whats_app` (ACTION_VIEW `waUrl` as sent, hidden when
  empty) and `driver_invite_share` (ACTION_SEND `text`); `inviteGone` → `driver_invite_gone` + `driver_invite_again` (`{id, invite:
  true, name, phone}`, `canManage` only). The INNER PRICE ROUND of that ledger is gone (ledger 198): no `crew` / `asks` read, no
  "Bunu al", no cost row — the two old doors answer 410 and are not in `WorkisApi`; the `crew_round_*` / `driver_ask_*` keys stay
  unused (only `driver_ask_decline` is drawn).
- A vehicle and its drivers show each other (ledger 199, `VehicleCrew` in `DriverModels.kt`; no server change — `vehicles[].driverUserIds`
  = `drivers[].userId`): an Araçlar row draws one line per written driver in the vehicle's own order, "name · state word" (an account
  not in `drivers[]` is skipped, no name made up), and `vehicle_no_driver` (Warning, beige) when `driverUserIds` is empty AND the
  drivers were read (`driversRead`). The vehicle sheet's picker lists EVERY driver with its state under it (`inviteGone` → its word);
  only `assignable` ones tick; its last row `driver_add` opens `DriverAddSheet` over the sheet, then the drivers are read again and
  the typed values stay. A Sürücüler row with a `userId`, once `cargo/vehicles/` was read: its plates joined " · " (Truck, mono) or
  `driver_no_vehicle`; neither for an unaccepted driver or after a failed vehicle read.
- The job offered to a driver (ledger 198, `data/CrewOfferModels.kt` + `ui/screens/partner/CrewOfferViews.kt`; Django
  `2026-12-21_surucuye_is_teklifi.md`, rule `crew_offer.py` — the app computes none of it). Kargo reads `GET cargo/offers/` with its
  other reads (a failed read changes nothing) and draws `crew_offer_title` after the transport requests, before the open jobs, footer
  `crew_offer_hint`: per shipment `route`, "number · day · `crew_offer_parcels`". `given` → tick + `crew_offer_given`, "driver ·
  plate", `priceWords`, bordered `crew_offer_withdraw` behind a confirmation — nothing else. Otherwise `crew_offer_own_plate` when
  `plate` stands, the offers (driver, `priceWords`, state icon + word — an unknown state reads waiting —, `replyNote` in quotes,
  `crew_offer_give` on `accepted`), then `CrewOfferShipment.door`: the `crew_offer_action` door | `crew_offer_no_crew` | the `early`
  sentence as sent. "İşi ver": more than one `vehicles` → the `crew_offer_which_plate` chooser first and `vehicleId` in the body,
  else `{action: "assign", id}` at once and a 409 carrying `vehicles` opens the same chooser. `CrewOfferSheet`: crew ticks (sent in
  the server's order), `crew_offer_price` as `WorkisMoney.wire` text with its read-back (no VAT word), currency from `currencies`
  (first preset), `crew_offer_note` only when written, footer = the board's `note`; the confirm is that sheet's one fill. Every POST
  (`cargo/shipments/{id}/offer/`) answers the board, which replaces the section (jobs and requests re-read); a refusal is the
  server's sentence on the card / in the sheet. Rotam: one `DriverOfferCard` per `offers[]` row above the runs (`driver_offer_title`)
  — `note`, number · day, pickup / drop-off "district / city", lines, `packageNote`, ledger 196's two lines from `facts.load`,
  `priceWords` large, `driver_offer_firm_note`, `driver_offer_accepted` on `accepted`; note field, bordered `driver_offer_accept`
  (only while `offered`) and `driver_ask_decline` → `cargo/driver/offers/{id}/ {accept|decline: true, note?}`, the answer is the home
  again. Together is a group: `mate.n > 1` (`TransportMate.isGroup`) → `transport_together_ask_many` (n, `number`, `aloneWords`);
  `members` not drawn.
- The transport-quote switch (ledger 200, `ConsoleCargoScreen.kt`, `TransportSwitch` in `ConsoleModels.kt`): `console/cargo/` ›
  `transportQuotes {position, positions[], trialCarriers[], canSwitch}` is kept RAW and read by `TransportSwitch.from` (not an object
  = nothing drawn). "Tarife" face, its own section ABOVE the tariff (`cargo_quote_switch`, `WorkisIcons.Swap`, footer
  `cargo_quote_switch_hint`): `canSwitch` → one row per `choices` (the server's order; an unknown current position first, printed as
  sent), the whole sentence + a tick on the chosen one, a tap → `POST console/cargo/transport-quotes/ {position}`; otherwise only the
  chosen sentence. The carriers section is headed `cargo_net_carriers`: name, then `cargo_net_fleet` (gate `canWrite`) and
  `cargo_trial_carrier` (gate `canSwitch`, `{carrier, trial}`) as labelled switches; a tick the seat cannot turn is "✓ word", only
  when set. Both POSTs answer the object, which replaces the shown one; a refusal puts the row back and its sentence is the page note.
  `canWrite` NEVER stands in for `canSwitch`. Ledger 273: the chosen position's sentence is semibold in ink, the others regular in `muted`; the tick stays, no ground, no accent. Ledger 244: each switch is a row of its own height (`TickRow`, 48dp at least, full width).
  Ledger 289: "Rota planla" answers under the pressed vehicle (`planNote`, a beige row), never in the page-top note; a new press clears it.
- The delivery code (ledger 225, `OrdersScreen.kt` `DeliveryCodeRow`): `shipment.deliveryCode` is drawn wherever it arrives — the
  orders card (mono 15, letter-spacing 2) and the order page under the `cargo` step (mono 20, letter-spacing 4) — key icon, `order_delivery_code`,
  Plex Mono MEDIUM (ledger 230), selectable; never derived.
- A firm is known by its short name (ledgers 227 / 228, `ConsolePartners.kt` `ConsoleFirmName`, rule `firmNameLines` in
  `ConsoleModels.kt`): on the console's Ortaklar and Başvurular rows the heading is `shortName` (17 semibold, two lines at most) and the
  official `name` stands under it (12, muted, ONE line cut at the end) — not drawn when the two are equal with Turkish case folded; an
  empty `shortName` → the official name is the heading. Official places (the application's page, contract, invoice) keep the full name.
- The desk's selling switch (ledger 321, `ConsolePartners.kt`, `ConsoleSelling` in `ConsoleModels.kt`; Django
  `2027-01-01_firmanin_taraflari_surgu.md`): an Ortaklar row whose `selling` is an object (kept RAW) and that has an `id` draws, above
  the "Firma" door, `selling.text` as sent with a switch at `selling.sells`. Turning it writes NOTHING: `SellingAskDialog` asks once
  more (title and button = the act's word, the firm's name under it) — on `console_selling_on`; off `console_selling_off` in danger
  ink with the field `console_selling_reason` → `POST console/partners/{id}/selling/ {on: true}` | `{on: false, reason}` (the reason
  always sent, no length checked here). `selling.objection {text, at}` with a text → "`console_objection_head` · day — text" and the
  plain `console_objection_keep` → the same dialog with `console_objection_answer` → `POST …/selling/objection/ {answer}`. After
  either the server's `message` (a refusal's sentence) is the beige `NoteBand` on top and the list is read again.
  Ledger 331: the switch is a two-value segmented row `console_selling_buyer_only` | `console_selling_both`, selected = `selling.sells`;
  pressing the OTHER value only opens the dialog, the control stays where the server has it (closed while a write is on its way).
  `selling.text` is the note under it (12 muted), not printed when empty or equal to `console_selling_buyer_only`.
  Ledger 333 (`ApplicationDetailScreen.kt` `Header`): `console/applications/{id}/` › `selling` (the same object, raw) → the first chip is
  the sides word (`capitals()`), `selling.text` under the chip row by the same rule; no `selling` → `roleLabel`, the raw `role` only
  without it; the status chip `statusLabel`, raw `status` only without it. No role chip from the list row before the detail arrives.
  Ledger 335: no status chip while `review.state == "active"` (the pre-check card says it).
- "Kargo N" on the Panel (ledger 233, `CargoBoard.panelCount`): `cargo/` › `openCount` as sent — the door's number and the summary
  word; absent → `jobs.size`. Never derived from `jobs` / `shipments`; transport requests awaiting a quote are `badges.pages.kargo`'s.
- A seller-delivered order's ready step (ledger 234, `OrdersScreen.kt` `ReadySheet(sellerDelivers)`): stage `job.sellerDelivers == true`,
  orders card `deliveryMode == "satici_teslim"` → the row reads `order_ready_seller`; the sheet's title `order_ready_seller_title`, confirm
  `order_ready_seller_confirm`, the order number and one `delivery_seller` row — no date picker, no hand-over rows, no carrier hint — and
  `orders/{id}/ready/` goes with an EMPTY body (`readyDate` null is not encoded). Workis Kargo orders unchanged.
- Capitals follow the app's language (ledger 235, `ui/theme/Capitals.kt`): every label the app sets in capitals goes through
  `String.capitals()` (`Graph.language`; Turkish rules for `tr`) — NEVER a bare `uppercase()` on a word. A bare `uppercase()` is only for
  codes: a language code, an IBAN, a typed pickup code, a server key shown raw (application role / status / tag, `surface`, `toWho`).
- The order's word on a seller's request (ledger 235, `QuotesScreen.kt` `wonWord`): `seller/invitations/` rows carry `wonLabel` — the
  third step's label and the order block's heading print it, `order_won` only while it is absent or empty; `caseTitle` as sent;
  `phoneOrder` is read and draws no section of its own.
- Entering a page reads its notices (ledger 223, `MarketRoot.kt` `BadgesViewModel.seen`): `POST badges/seen/ {page}` (`panel` after
  every `badges/` read on the Panel; `quotes` · `lists` · `kargo` · `products` when that door's page opens), ONLY while `pages[page] > 0`
  (`PartnerBadges.unreadPage`); the answer is `badges/`'s shape and replaces the circles. `ordersUnread` / `invUnread` are not this door's.
- The Panel's head and the carrier's shipment card (ledger 229): `IdentityRow` = the short name (`shortLabel`, 22 semibold, one line) with
  the official name under it (12 muted, one line, `firmNameLines`). `CarrierScreen.kt`: section titles 17 semibold ink as written (no
  eyebrow); `Party` (now the detail page's block) = short name 16 semibold · "district / city" 15 semibold · street 13 · official `company`
  12 muted one line; the shipment card itself was redrawn by ledger 270. `StatusPill` capitalises in the APP's language
  (`Graph.language`), never the root locale, and never wraps.
- The carrier's board (ledger 270, `CarrierScreen.kt`, rules in `CargoPiles` — `LogisticsModels.kt`; all from `GET cargo/`): three
  piles in a segmented row — "Sizde (n)" = shipments not `teslim | iade | iptal`, the driver job offers above them · "Açık işler (n)" =
  transport requests + open jobs · "Biten"; not chosen = Sizde, or Açık işler when nothing is in hand and something is open
  (`CargoViewModel.pile` / `detailId` live in the view model, so the way back from a yazışma lands where it left; a label scan brings
  the parcel's pile forward). Sizde is grouped by status, most urgent first (`teslim_edilemedi`, `dagitimda`, `kuryede`, `hazirlaniyor`,
  unknown last), headed by the server's `statusLabel` (first letter raised in the app's language) + " · n". The card: number + pill +
  chevron, pickup (hollow dot) / dropoff (filled dot) as short name + "street, district", "Söz verilen dd.MM HH:mm · n koli" and the
  carrier's own `fee`; that part opens the detail. Under it ONE accent ROW with a chevron = `primaryAction` (never a fill) and NOTHING else
  (ledger 278: the row of bare round icons is gone) — the order's yazışma (`MarketDest.Thread(Order, back = Cargo)`), the inner yazışma,
  directions (ACTION_VIEW of a maps driving link to the address AS WRITTEN), the documents (`dispatchPdfUrl` as "Sevk listesi" while
  sent, the label; "(PDF)" is never written twice) and `moreActions` without `label` live on the detail page, each with its name. The screen's ONE fill
  is the bar's "Tara". The detail page (`ShipmentDetail`, read from the board as it stands): four stations (a failed delivery stands
  at Dağıtımda with its word + warning icon in danger ink), Alış / Teslim blocks (phone, directions), the facts, the doors as rows, the
  primary step as that page's fill, `moreActions` in the bar. "Teslim edilemedi" and the return ask for a note (`WhyNoteDialog`, `note`
  sent only when written); the other hops keep the plain confirmation. The older-server doors (no `primaryAction`) are gone.
- "Bölge ve filo" (ledgers 277 / 280, `CarrierRunsScreen.kt` `CarrierFleetScreen`, `MarketDest.CargoFleet`; inner pages
  `CarrierAreaScreens.kt`, shapes `data/CarrierAreaModels.kt`; Django `docs/ios_notes/2026-12-30_kargocu_bolge_ve_filo.md`): a second
  icon on the Kargo bar (`WorkisIcons.Truck`, `cargo_area_fleet`) beside Rotalar. Doors top to bottom: Hizmet bölgesi · Takvim, Sürücüler
  · Araçlar (Rotalar carries neither any more), Puanlar, then the tariff. `cargo_area_on_web` is not drawn.
  Hizmet bölgesi (`GET|POST cargo/area/`): the name field with `cargo_area_rule` under it, a section per province (`shownCities`: the
  server's `cities` + any province holding a picked district) headed "İl · n ilçe" | `cargo_area_none`, its `choices` as tick rows, the
  heading's menu `cargo_area_all` / `cargo_area_remove_city`, `cargo_area_add_city` over the other provinces (Turkish order). NOTHING is
  written until the bar's "Kaydet" (that page's one fill, enabled once something changed): `serviceArea`, `cities`, `districts` whole,
  the districts in the server's order. The app keeps no list of districts.
  Takvim (`GET cargo/calendar/`, ledgers 284 / 286–288, rules in `CargoCalDays`): two piles in a segmented row, counts in the labels,
  split by `deliveredAt` ONLY (never the status word). `cargo_cal_planned` = the events without it on their promised day (`at`; its hour
  is never printed), today first and onward, then `cargo_cal_past`; `cargo_cal_capacity` ("—" + `cargo_cal_no_capacity` when null) stands
  here; a day's figure is the jobs SHOWN ("n/capacity" | "n gönderi"), not the server's `load`; within a day by pickup district, delivery
  district, number (Turkish order). `cargo_cal_delivered` = the events with it by the DAY OF DELIVERY on the device's clock, newest day
  and job first, "n gönderi", the row's bottom-left the delivery HOUR alone; empty `cargo_cal_delivered_empty`. A row = number + status
  pill, "district → district" (15 medium ink), "firm → firm" (13 muted; a missing word drops its line), the fee.
  Puanlar (`GET cargo/reviews/`): average "4.5 / 5", count, the drops (ledger 282: label "Bırakılan iş · 30 gün", the value the count alone), the objection window; a row = "4/5" in digits beside
  the stars, date, who · shipment, comment, the state in words (`objected` / `removed`), bordered `cargo_review_object` ONLY on
  `canObject` → a dialog with a field → `POST cargo/reviews/{id}/object/ {text}`; the answer's `reviews` replace the page, a refusal's
  sentence is the note in danger ink. Workis tarifesi (`GET cargo/tariff/`): read-only rows (label, fee in the tariff's currency) +
  `cargo_tariff_hint` on the page itself; no answer or no level = no section.
- Tedarik › Ayarlar, a card per setting (ledger 279, `ConsoleSourcingScreen.kt` `SettingCard`): the two switches are two cards whose
  HEADING says `src_on` / `src_off` in words (the switch itself only for `canSet`); the reply box unchanged; "Deneme alıcıları · n" =
  `SourcingSettings.buyerRows` (`trialRows[{id, name, account}]`, the id a NUMBER → `FlexString`; an older server: `trialBuyers` beside
  `trialAccounts`) — a row per buyer with a bordered `src_trial_remove` → `{remove: id}` (no `trialRows`: the set saved without that
  account, `{buyers, emails}`), `src_trial_no_buyer` when empty, then the field + bordered `src_add` → `{add}` (waits for an "@");
  "Deneme adresleri" its own card → `{emails}` (the page's one fill, `src_trial_addresses_hint`); "Deneme halkası" read-only rows only
  when `trialRing` is not empty. Every act's `message` is the note and a 2xx re-reads the page. Card 1's sentence is the server's
  `outreachWords` (ledger 280); `src_set_outreach_off` only when it is absent and the switch is off.
- The delivery code as a QR (ledger 271): `DeliveryCodeRow` ends with a round `WorkisIcons.Qr` door → `DeliveryCodeSheet` — the QR of
  the BARE six digits (`qrBitmap`, nothing else in it, the same on iOS) on white paper in both themes, "000 000" in mono 40, full window
  brightness while it stands. The carrier's `DeliverOtpSheet` has a round scan door beside the field (Google's code scanner, no camera
  permission): `DeliveryCode.fromScan` takes exactly six digits and sends at once; anything else prints `cargo_otp_not_acode`.
- The orders card's links and doors are ONE group of identical rows (ledgers 274–276, `OrdersScreen.kt` `CardDoorRow`): under the
  card's own content (lines, the walk, the server's hint sentences) first the seat's links — "Kargoya teslim" / "Ürünler hazır", the
  cargo level, the order form and label PDFs, "Kargocuyu puanla" — then Yazışma (its unread badge before the chevron), Sözleşme, Cari:
  accent icon 16dp, Plex Sans 14 medium in ink, a chevron, 6dp above and below, a `border` hairline between two rows from the text's
  leading edge (24dp); a door's state line (`DoorStateLine`) stands under its row. "Ödemeyi bloke et" stays the card's one fill under
  the group; the per-line "Teslim aldım" stays a small link. `OrderDoorRow` (the small accent link) is for sheets and the order's page.
- The orders card's "Sizde / Alıcıda …" band is a door (2026-12-30, `OrderNextLine(onOpen)`): on the CARD it is clickable and ends with
  a chevron in its own tint → the order's page, where the step's doors live ("Bu teklifi kabul et", "Teslimatı onayla", "İtiraz et").
  On the order's page itself the band is plain. The card draws no job of its own — the web's list does, the apps' list does not.
- A waiting row leads where the server says (ledger 299, `data/WorkisTarget.kt`; Django `2026-12-31_hedef_alani_target.md`): `target
  {kind, id, step, job, lineId}` (`WorkisTargetTolerant`: anything but an object = none, a numeric id reads as text) and `turn`
  (`TurnTolerant`) on an order's `next`, on every `approvals/` row (`outward` carries it as `goto`; its `target` stays a word) and on
  `approvals/seat/` `waiting[]`. Whose move = `OrderNext.mine` (`turn`, else `who == "me"`) — the band's blue and the Panel's "Sizde"
  order rows. `order` → `MarketDest.Stage(step)`: the page scrolls ONCE to that step's heading (`focusStep`); `list` →
  `MarketDest.ListDetail(step)`: the page opens on the named stage (list · request · quotes · orders) when the list has reached it;
  `request` → Teklif istekleri on that invitation's pile, scrolled to its card (`quotesFocus`, cleared once used). The doors of those
  pages come back with NO step (`copy(step = "")`). Onaylar: a card whose target `opens` has its head as the door (faint chevron,
  `ApCard(onDoor)`), the forms stay on the row; the award row's and a seat row's "Aç" follow the target, the older fields only without
  one. Not done (as iOS): a `jowi` target has no door, `lineId` marks no line, `signs` / `validUntil` / the award answer's `target`.
- Does choosing sign? (ledger 300, `awardSigns` in `PartnerModels.kt`): `proposal.quotes[]` carry `validUntil` ("" = none), `signs`
  (absent = not said) and `signWhy`. Teklifler's seller block prints under the name `valid_until_label` + the day and, on `signs ==
  false`, one muted line (`sign_why_expired` · `sign_why_off_panel` · else `sign_why_unbound`). The award button reads `award_plain` /
  `award_plain_one` only when one CHOSEN seller's quote says false; all true or not said = the old `award_action*`; the letters sheet's
  question follows the same rule (`award_confirm_plain`). The award answer's `target` (this list, a step) is stood on at the next read
  when that stage exists (`afterStep`). `signedIds`, `notAsked`, `mailed` are not read; every row is named in the award already
  (`selectionsBody`: a pick or `{skip: true}`).
- What waits on an order is answered on the order's page (ledger 301, `data/OrderWaiting.kt`, `ApprovalsScreen.kt`
  `OrderWaitingRows`): the page reads `GET approvals/` beside the stage through the SAME `ApprovalsViewModel` and keeps this order's
  rows — `overdue` by `orderId`; `objection` · `returnDecision` · `warranty` by `target.kind == "order"` + `target.id`; `returnOffer`
  (no target) by its `orderId` (ledger 303; `po` only while the field is absent). A row stands inside the step `target.step` names, under its movements and job (a step with only a waiting row
  still gets its card); no step, or one the page does not draw → its own card after the steps, before Yazışma / Sözleşme / Cari. A row
  = muted caption (the Onaylar section's name), the line's name, the other side's words in quotes, the money sentence, the door —
  Onaylar's own forms and questions (`ApFormSheet`, `ApConfirm`); "İade talep et" is quiet. After an answer the server's sentence is
  the page's note and the stage reads again. `MarketDest.Stage(line)` = `target.lineId`: the page scrolls once to that line's waiting
  row when the inbox has it. `inspection` and `fund` are not repeated; Onaylar keeps its copies.
- Onaylar's order-bound rows are plain doors (ledger 317, `ApprovalsScreen.kt` `ApDoorCard`, rule `ApDoor.place` in `WorkisTarget.kt`):
  Ödeme bekleyen · Gecikme · Teslim incelemesi · İtiraz · İade kararı · Garanti · İade hakkı keep their titles and rows and carry NO
  button, form, question or payment page — those stand only on the order's page (ledger 301 and the stage's own doors). A row = the
  PO (mono) on its own line, the name under it, what the row already said (the amount and the two money sentences · the proposed
  date · the reason in quotes · the status line and `moneyWords` · "N gün kaldı"), a chevron; `turn == false` adds the faint
  `phone_card_right_note`. It opens `target` when that opens, else the order from the row's `orderId`; neither = no chevron, not
  pressable. Unchanged: the seat section, the award rows, "Jowi dışarıya yazsın mı?" (its two actions stay), the satisfaction tick.
  Ledger 319 (`ApDoorRow` in `WorkisTarget.kt`): those rows carry `text` and `stepLabel`. When EVERY one of them has a `text`
  (`ApDoorRow.sentences`) the seven sections are ONE section `ap_doors_head`, rows in the old sections' order: `text` (medium;
  regular on `turn == false`), the PO in mono muted, the name on one line, then `stepLabel` in faint — `phone_card_right_note` in its
  place on `turn == false` — and the chevron; the amounts, reasons and dates are not drawn there. Any row without `text` = 317 as it is.
- The list page's head line (ledger 320, `ListDetailScreen.kt` `Header`): `list.headText` ("taslak · 2 ürün · 3 firma") printed as sent,
  13 muted, under the name and above the tags / date line; absent or blank = nothing. The app counts nothing.
- Firms per product (ledger 302, `data/AskFromModels.kt`; Django `2026-12-31_urun_basina_firma_api_bicimi.md` — the server side was
  NOT live when this was written): `items[].askFrom {own, firms[…]}` (`AskFromTolerant`: a firm without a key is dropped, absent
  `carries` / `canAsk` read true), `sendSummary` → its `text` alone, `matrix.sellers[].state / stateText`, `matrix.rows[].asked[]`.
  Draft row (ledger 305, `AskFromFirms` — replaces 302's "Kimden … Değiştir" line and its sheet): ONE LINE PER FIRM under the
  product — ticked circle in the accent | hollow circle, the name, under it `note`, `ask_from_as_written` (`carries == false`),
  `ask_from_by_mail` (`channel == "email"`); `canAsk == false` = not a control + `why`. A tap writes AT ONCE the row's FULL list,
  keys in the server's order, to `lists/items/{id}/ask-from/ {firms}`: the tick moves immediately, the list re-reads; a refusal is
  the page's note and the tick returns. Headings `ask_from_mine` / `ask_from_found` only when BOTH kinds stand on the row; nobody
  ticked → `ask_from_none` in beige with the triangle. No reset control (`askFromLabel` / `askFromReset` are withdrawn). Sent list:
  each asked firm "name · stateText". Table (ledger 303): an empty cell prints `matrix.rows[].emptyText[]`
  as sent (the sellers' order, "" where a price stands), not sent = the dash — never derived from `asked` / `state`; a column not `quoted` prints its `stateText` under the name in its block.
  Not read: `quoteFrom.limits`, `sendSummary.blockers`, the `nobody` refusal's `itemId`.
- Origin is a field (ledger 306, `data/OriginModels.kt`; Django `2026-12-31_koken_ve_kaynak_siparis.md`): `origin {kind, text,
  sourceOrder{id, po}, parentListId, asked, waitsText}` on `lists/` rows, `list.origin` and every order card (`OriginTolerant`);
  NEVER read out of a list's name. Listeler: one muted line under the name — `Origin.line` = `text`, then `waitsText` while
  `asked`; "" = no line. A list's head: `origin.text` takes `sourceLabel`'s place in the meta line. Order card and page
  (`OrderOriginLine`, above the notes): the muted `text`; on the page, with a `sourceOrder`, it is a door to that order
  (`onOpenOrder`). Order page: `reorders[]` (`ReordersTolerant`, buyer only) as the group `reorders_title` after the steps and the
  waiting rows — the server's `text`, under it the day and the born orders' numbers, each row a door to that list. "Tekrar al":
  a large button prints `direct.actionText` only when `direct.mode` is ITS state (`BuyAgainDirect.actionWord`: `standing` → order
  now, `ask_last` → send to the seller, `ask_new` → ask a price), else the catalogue's words. "Aday ürünler": one line per `cpid`.
- A draft list as drawn (ledger 307, `ListDetailScreen.kt` `DraftCards` / `DraftCard` / `VariantChip` / `SendFoot`; boards "Liste,
  seçim bekliyor" / "Liste, hazır"). DRAFTS ONLY — a sent list keeps `ItemRow`. The open-rows notes are a card of their own, then ONE
  card per product (no number, no dot, no kiremit frame): name 16 semibold (the bound product's name, till then the row's own words)
  with the amount door on its right; "`row_you_wrote`: “typed”" + requirements (`asked_label` instead when `list.origin.kind` is not
  `request`); the variant chip — bordered, neutral: "`variant_label` <chosen> ⌄" when `complete`, else `variant_pick` (a product
  bound) / `product_pick`, with `order_who_me` in blue before it on the FIRST waiting row only; a dropdown that writes `bind` with the
  `sku` when the row's FULL variant list holds more than one (ledger 308: `ListDetailViewModel.variantLists`, `GET
  lists/items/{id}/variants/?cpid=` read once per bound row with `canChooseVariant` and `nVariants > 1` — `candidates[].variants` are
  only the ones fitting the asked size and are never the menu), else the candidates sheet; the compliance chip at the line's end; Jowi's line; a
  hairline and the firms (305: name left, its words right on the same line, a firm that cannot be asked at half strength; the ticked
  circle is FILLED kiremit-400 with the tick inside), then "+ `supplier_add`" (the add sheet; the list re-reads). No "Sil" on the
  card (ledger 309): the leading swipe is "acele", the trailing one deletes — asked first (`ConfirmDialog`), never a dismiss.
  Beside the amount's words (still the door to the amount form, where the unit changes) `QtyStepper` on a row that has an amount:
  ±1 in 1 … 99 999, shown at once (`qtySteps`), ONE `edit/ {qty}` after 0.7 s of rest, then the list re-reads. NOT drawn on a draft row any more: the tick + price / "fiyat teklifle gelir", the SKU, the candidate's seller, "+n".
  The page's one fill left the bar: `SendFoot` under the scroll — `SendSummary.lines` (the `blockers` while `ready == false` and any
  are named, else `text`) above `request_quotes` ("Teklif topla"), closed while `ready` is false (absent = open). Not built: the
  head's "taslak · n ürün · n firma" line, a folded card.
- The quote count on a draft (ledger 318, `QuoteCount` in `QuoteFromChoices.kt`, `ListDetailScreen.kt` `QuoteFromRow`): under the
  "Kimden teklif" summary a card `quote_count_label` · N · − / + (`QtyStepper` with the server's bounds), drawn only while
  `quoteFrom.canChange` and `quoteFrom.n` and `limits {nMin, nMax}` (nMin < nMax) all stand — no bound is a constant. A step shows at
  once (`ListDetailViewModel.quoteN`); after 0.7 s of rest the record goes back WHOLE (`POST lists/{id}/quote-from/ {n, firms[{key,
  name}], only}`, keys as text), then the list re-reads; a refusal is the page's note and the number returns. `n` / `only` / `firms` /
  `limits` are kept RAW on `PLQuoteFrom`.
- "Tedarikçilerim" (ledgers 308 / 309, `ui/screens/partner/SuppliersScreen.kt` + `data/SupplierModels.kt`; Django
  `2026-12-31_tedarikcilerim_api_bicimi.md`): the buyer's own firms — the record is shared, the BOND (list, e-mail, phone, note) is
  the buyer's; nothing deletes a record. Every `suppliers/…` door answers a raw `JsonObject` read by hand (`supplierCall`: a 2xx with
  `success: false` is a refusal). Panel door `suppliers_title` (`WorkisIcons.Building`) for a buyer after Listeler →
  `MarketDest.Suppliers`. The page: `suppliers_intro`, one row per firm in the server's order — name, under it ONE line
  (`Supplier.under`: `orders.text`, else `last.text`, else `doc.text`; + `why` when `canAsk` is false), at the right the short label
  (`doc.short`, else `last.short`) — a door to the firm's page; last row and the bar's "+" = `supplier_add`. "Teklifler kimden
  toplansın": two radio rows on `default.only`, a tap writes `suppliers/default/ {only}` at once; a refusal puts the choice back and
  prints the sentence. Membership is never a label (`doc.state` only decides what is drawn). The firm's page: legal name, tax number,
  tax office, every sentence; e-mail (not for `member`), phone, note + "Kaydet" (that page's fill, `suppliers/{key}/`); `invoice` /
  `missing` → `supplier_plate_add` (multipart `plate`); `message.whatsapp` → ACTION_VIEW as sent; `supplier_remove` behind a
  confirmation. `SupplierAddSheet` (also opened from a draft card): the search field (from 3 characters, 450 ms rest, `lookup/` with
  `{taxNumber}` for 10 / 11 digits else `{name}`; a hit joins by `add/ {key}` only when `canAdd` and not `listed`), then Vergi levhası
  | Fatura. Plate: the picked file (PDF / JPG / PNG ≤ 5 MB) goes at once to `read-plate/`; "Belgeden okunan" prints what the server
  read and one of `supplier_read_new` / `_held` / `_listed`; the save sends `{reading, email?, phone?, note?}` — never the file again;
  `listed` closes the save; no reading in the answer = the older multipart save with the file. Invoice: four required fields, JSON.
  A refusal's sentence stays in the sheet; success closes it and `notice` is the page's note. Not read: `limits`, `not_in_list` /
  `action: addSupplier` in Jowi's answer and in `quote-from`.
- A phone order on its card (ledger 310, `ui/screens/partner/PhoneCardBlock.kt` + `data/PhoneCardModels.kt`; Django
  `2026-12-31_telefon_siparisi_karti.md`): `order.phone` (`PhoneCardTolerant`; anything but an object = no block) → ONE block under
  the origin line on the orders card and in the head of the order's page. `phone.text` in ink with a faint tag at its right — the
  seller `phone_card_record`, a buyer holding a `can…` `phone_card_right` (card) / `phone_card_right_note` (page); a RIGHT, never a
  turn: no blue, no count (`turn` is not read). Buyer, page only: `phone_card_mine` and up to three neutral bordered buttons
  (Onayla · Düzelt · Bizim değil), each asked first in a dialog (the last two with a note field; Düzelt waits for its words) → `POST
  orders/{id}/phone/{accept|dispute|deny}/ {note?}`, the screen re-reads, a refusal's sentence stands under the block. Opening the
  page while `state == "told"` posts `…/phone/seen/` once. Seller: `readyWarning` (triangle + words, beige), bordered
  `phone_card_whats_app` (ACTION_VIEW `message.whatsapp` as sent) and `phone_card_share` (ACTION_SEND `message.text`), the message in
  quotes (two lines on the card, whole on the page). `phone.url` is not opened.
- A named firm not on the list (ledger 312, `NotInList.names` in `SupplierModels.kt`): `notInList[{name, …}]` on the LIVE `ask/`
  answer (`JowiLine.notInList`) → under the last answer one accent line per name, "+ `supplier_add`: name", which opens
  `SupplierAddSheet(prefill = name)` (the name stands in its search field); the line goes once that firm was added and at the next
  question. The list's "kimden" dialog draws the same doors from `reading.notInList` under the reading and reads the sentence again
  after an add. History rows carry none.
- Alımlar / Satışlar (ledger 314, `ui/screens/partner/WorksScreen.kt` + `data/WorksModels.kt`; Django
  `2027-01-01_alimlar_satislar_api_bicimi.md`, rule `works.py`): `GET works/?side=buy|sell&segment=&offset=&limit=` read by hand
  (an odd card is skipped, never the page). `MarketDest.Works(side)`; Panel doors `works_buy_title` (buyer, `WorkisIcons.Bag`) and
  `works_sell_title` (seller, `WorkisIcons.Tag`) ahead of the older doors, which STAY for now. The first read sends NO `segment`;
  the answer's `segment` is the chosen one (`WorksViewModel`, keyed by side, so the way back lands where it left). Segments: the
  app's segmented row, `segments[].label` + " · N" above zero. A card prints the envelope and derives nothing: `title` (mono for an
  order, sans otherwise) + muted `label` + chevron, an order's `origin.text`, `subtitle` — that head opens the job's own page
  (`Work.door`: order stage · list · Teklif istekleri at that request, back to this page); ledger 310's phone block when
  `order.phone` stands; `steps` through `OrderWalk`; `next` through `OrderNextLine(whoWord = whoLabel)` — blue only on `turn`, a
  door to `next.target` (`Work.nextDoor`, the card's page when the target opens none), no band for an empty `text`. `works_more`
  while `nextOffset` stands (rows joined by `kind:id`); Satışlar ends with "+ `works_phone_order`" while the phone form says `can`
  (after an order the page shows `ordered`); empty = `works_empty`. Pull to refresh, `RereadOnReturn`, `ChangesWatch("orders")`; a
  re-read asks for as many rows as stand (20 … 50). No Jowi screen labels yet.
  Ledger 315: the two pages TOOK OVER — the Panel draws no "Siparişler" / "Listeler" / "Teklif istekleri" door for a buyer or a seller
  (a CARRIER keeps Siparişler; "Telefon siparişi" stays; the old pages still stand behind targets and pushes). The door's words are
  `WorksPage.doorLine` — the two open segments, server's label + count, a 0 left out (`PanelDeskViewModel.loadWorks`, `works/?limit=1`
  per side at the Panel's load); until read, the old doors' unread words ("N yeni", "N mesaj" per role). Entering Alımlar posts
  `badges/seen/` for `lists`, Satışlar for `quotes`; the page also watches that scope. A `list` card carries `list` (the `lists/` row,
  `Work.list`): ONE trailing swipe (`SwipeRow`) — Arşivle (`canArchive`) | Yeniden dene (`canRetry`) | Talebi geri çek (`canWithdraw`:
  the swipe arms, `WithdrawButton` under the card posts), `CopyAsDraftButton` on `canCopy` (opens the new draft); a refusal is the
  beige `NoteBand` on top. Bar: the magnifier → the order book (`MarketDest.Orders`, back to this page once, `ordersBack`) and, on
  Alımlar, "+" (`WorksNewMenu`: spec PDF · sample; then Teklifte is shown). Alımlar › Teklifte ends with "Arşivlenen taslaklar" →
  `MarketDest.ArchivedLists` (`ListsScreen(archivedOnly = true)`).
- A suspended seller is not asked to move (ledger 327, `SellerInvitation.mayQuote`): a `seller/invitations/` row's `whyNoQuote`
  (a sentence; empty or absent = it may quote) takes the invitation out of the Panel's "Sizde" rows and its "N teklif isteği" count
  and out of Teklif istekleri's waiting pile; on the card the sentence is printed muted where `prepare_quote` would stand. An
  `ask/history/` row with `kind: "desk_notice"` is the desk's own line (`JowiLine.who == "desk"`): drawn under the plain word
  "Workis" (11 semibold, muted — not the expert badge) and never tied to the question above it.
- "İtiraz et" under a selling suspension (ledger 316, `CompanySections.kt` `SellingSideSection`, `JowiDoor` in `ScreenContext.kt`):
  `company.selling.state == "paused"` → the card's heading is `selling_paused_title` (ledger 323) and under `selling.note` a plain accent row `object_action`, only while the bar has a Jowi tab.
  A press = `JowiDoor.object_(selling_object_draft)`: the Jowi tab opens with the draft standing in its field (`takeDraft`) — the app
  sends nothing. The NEXT typed ask (`takeObjection`) carries `ctxObject: true` only when the question still opens with the draft's
  words; the mark is dropped after that ask either way.
- The door under Jowi's list answer (ledger 313, `JowiScreen.kt` `JowiLine.listWord`): the `ask/` answer and an `ask/history/` row carry
  `targetText` beside `listId` — printed on the door `listId` draws (the plain answer's and the match card's); absent or blank = the
  catalogue's `open_list`. `target` is not read for this door; a list landed by another door (build, collect) keeps the catalogue's word.
- The unread answer is reported (ledger 283, `data/ClientFaults.kt`; Django `2026-12-30_kirik_kapi_alarmi.md`): when the shared client's
  JSON converter cannot decode an answer (`ClientFaults.Factory` around the kotlinx factory; the door is the one `ClientFaults.marker`
  noted on that OkHttp thread), `POST workis/client-fault/ {kind: "decode", path (no query), method, hint}` — the hint is the JSON path +
  the expectation, never the body ("JSON input…" and quoted literals cut), ≤ 200 chars; once per door per launch, never retried, its
  failure shown to nobody, the screen's own sentence unchanged. 404 / 405 / 5xx are NOT reported — the server records those. Tolerant
  hand decodes (raw `JsonElement` readers) and Kapsama's slow client do not report. `X-Workis-Client` rides on every call (ledger 281).
  Konsol › Sistem's FIRST section (`SysFaults`, `GET console/system/faults/`, not drawn until the door answers): per row the server's
  `sentence`, `hint` in mono, "`sys_fault_last` stamp", bordered `sys_fault_seen` → `POST …/faults/{id}/seen/`; more than one row →
  `sys_faults_close_all` (`all`); the answer's rows replace the list, empty = `sys_faults_none`. `faultCount` is not read (no badge).
- How a page stays fresh (2026-12-30): `ChangesWatch` (`GET changes/`, 20 s in the foreground, a push, and ONE re-read on coming back
  after a minute or more away whatever the stamps say — not every server change moves a stamp) is the automatic road; the reader's own
  is a pull: `ConsoleSub(onRefresh = …)` wraps the page in a `PullToRefreshBox` (Siparişler, an order's page, Onaylar, Listeler, a
  list's page — not while typing —, Teklif istekleri); Kargo, Cari, Takvim and the Panel carry their own. The console's Panel reads
  `console/summary/` every time it appears.
  Ledger 292: a screen with no `changes/` scope carries `RereadOnReturn { load() }` (`ChangesWatch.kt`; `ON_START` after `ON_STOP`,
  `hold` = unsaved ticks) — the driver's Rotam, iç yazışma, Sürücüler, Araçlar, Bölge ve filo, Hizmet bölgesi (held while dirty),
  Puanlar, Ekip, Sabit fiyatlar, the seatless page, the console's Panel, Başvurular, Partnerler, Sorular, Yazışmalar, Sistem, Pazar,
  Abonelikler, Bölge K/Z; those four console lists read on EVERY entry. Not bound: one console yazışma (its read blanks the page),
  Konsol › Kargo, Tedarik, Kapsama, the Jowi tab. The carrier's Takvim watches `cargo`. Ledger 296: so do the driver's Rotam and the iç yazışma (the pill while a line
  is typed) — `changes/` answers a driver with `cargo` alone. Ledger 295: Puanlar watches `cargo` too (a rating moves it). Ledger 290: on "Aday ürünler" a variant warning stands on its own line under seller · code · chip · price.
- Unit tests live in `app/src/test` (junit 4, pure decode / parser tests only): `./gradlew testDebugUnitTest`.
- Kartımı paylaş (ledger 180, `ui/screens/MyCardScreen.kt` + `data/MyCardModels.kt`, `GET|POST workis/me/card/`): a row in Hesap's
  FIRST group only while `workis.console.seat` is `coordinator` | `lead` (never pilot, never by role). Card on (`on` + `url`): the QR of
  `url` made on the phone (zxing `core` only — encoder, EC M, 4-module quiet zone, pure black on white in both themes, `FilterQuality.None`)
  and window brightness 1 while it is composed (restored on dispose); WhatsApp = ACTION_VIEW `whatsappUrl` as sent, share = ACTION_SEND
  `message`, copy = `url`. Card off: `my_card_off` band + the form on the same page. The form sends only changed keys (JSON; multipart
  `photo` JPEG via `stagePhoto` + text fields when a photo goes, `removePhoto` never with it); 400 `error` above Save, typed values kept.
  `photoUrl` is relative and versioned (`?v=`) and empty while off; joined only onto WORKIS_ORIGIN. 403 `no_card` = sentence + retry.
  The other person's number is never asked; nothing stored.
  Ledger 185: `card.jowi` (`MyCardJowi`, coordinator only, else null) is a second face with its own switch. `MyCard.faces` = the
  faces that are on (Workis, then Jowi when `jowi.on` + `url`); two → `FacePicker` (the app's segmented idiom, `my_card_face` as
  its label) and ONE QR at a time, one → no picker, none → the closed band + form. The Jowi face prints `jowi.title · jowi.company`
  as sent and shares `jowi.whatsappUrl` / `message` / `url`. Form: `my_card_jowi` section before Save only while `jowi` is not null
  (`jowiOn` · `jowiEmail` · `jowiLink`, changed ones only, in the multipart path too; the empty field's hint = the card's `email` /
  `jowi.linkDefault`, drawn under it); the edit page adds `my_card_jowi_see` → `jowi.url` while that face is on.
- No role at the application · the selling side (ledger 183, `ApplyScreen.kt`, `CompanySections.kt` `SellingSideSection`):
  the wizard is Intro → 01 tax certificate · 02 e-mail · 03 agreement (labels `apply_tl1t`–`apply_tl3t`); the intro draws the
  three-row timeline, `apply_note`, and two DASHED NEUTRAL doors (muted icon, faint chevron, never a coloured border): the
  carrier's (`apply_carrier_door`) flips the SAME wizard (`ApplyViewModel.carrier`: `apply_note_carrier`, the door becomes
  `apply_company_door`, `agreement/?role=carrier`, `role: "carrier"` sent) and the expert's opens its form. A firm sends NO
  `role` (`applyWireRole`; `ApplySubmitBody.role` null is not encoded, the multipart leaves it out). No draft is kept on Android.
  Firma: `company/` › `selling {state, sells, note}` → a card before the selling / bank section only while `note` is not empty —
  heading `selling_title` (`none`) | `selling_first_publish`, the note as sent; `none` + `Graph.workspaces.canTrade` → bordered
  `selling_start` → `POST company/start-selling/` (no body, busy-guarded) → `company/` re-read (seller doors follow `seats.seller`),
  a refusal's sentence under it; `owed` → `selling_load_catalog` opens Ürünler on the Pazar tab (`OrderBookOpen.Catalog`);
  `held` / `asked` the sentence alone. Publishing: a 409 `code: "review"` opens NOTHING (only `group` opens the card) — its
  sentence is the door's note; the live sheet's `published` switch goes back to the row's value on any refusal.
- Web'den geleni kaldır (ledger 155, `FamilyScreen.kt` `clearWeb`): in the product's Web section, only while `web.url` is not empty,
  a danger row that asks first; `DELETE families/{id}/web/` → `cleared.message` (404: `error`) printed as sent in the note, then the
  family is read again. Group not found (ledger 156, `CatalogScreen.kt` review row): `workisGroup.found == false` → beige triangle +
  `group_not_found`, its own tap opens the group card; the fallback's `name` is never printed; found → "Workis grubu: name".
- Web'den getir, one site (ledger 169): the preview's link field starts with `web.link` and follows it only when the read value CHANGES
  (`webLinkRead`); `web.site` filled → a muted lock chip `web_site_only · site`. Upload row (`CatalogScreen.kt`): in `review` with a run
  neither `running` nor `stalled`, a one-line site field beside "web'den görsel getir", filled once from `GET ingestions/{id}/web/` › `site`
  (`webSites` / `readWebSite`, per id in the view model); the POST sends `site` = field trimmed ("" clears it) ONLY after that read
  answered, else the key is left out; "Sürdür" stays `{resume: true}`. The app never parses the address; a 400's `error` is the note.
- No product without a group (ledger 171): `approve/` goes through `approveCatalogFamily` (CatalogScreen.kt — `refusalFromBody`, the
  body read once) → a 409 `code: "group"` prints `error` on the preview's note AND opens the group card with it as a beige line on top
  (`notice`), Jowi's picks under it; a choice only saves (cell `category`), publishing again is the reader's press; another refusal is
  only its sentence. The card's last section `group_leave` (accent text) + `group_leave_note` is drawn only for a WAITING family (`onLeave`,
  preview when not live + Ürünler's card, never Gruplar): card closes, `cell/ {category: "none"}`, only then `approve/` (`FamilyGroupDoor.leave`,
  busy-guarded; its 409 never reopens the card). `families/{id}/` has no `workisGroup`: the review row hands `FamilyGroupSeed {name, missing}`
  through `MarketDest.Family` / `ConsoleDest.Family` (chosen on the row, else the found name; `found == false` → `missing`, the fallback's
  name never handed over). The preview's group value: chosen here (green) → `group_choose` (beige) when missing → the row's name → "Jowi:
  first". The card's search: the console's `groups` when read and not empty, else `group-suggestions/` › `groups[]`.
  A seller's own seat (`FamilyGroupDoor.sellerSeat` = no `seller` param) never draws "Yeni grup" whatever the rights; its no-pick line is
  `group_no_fit_seller`, its empty search `group_no_match_seller` (the console keeps `groups_no_*_product`, Gruplar its heading sentences).
  Every sector's "Genel" is in the search (told apart by the sector line) and a tap ALWAYS posts its id — never "already chosen" by
  `workisGroup.id`.
- Goods or a service (ledger 175): `KindPicker` (CatalogScreen.kt, `kind_goods` / `kind_service`, `kind_service_hint` while a service)
  on "Yeni ürün" — `service: true` sent ONLY for a service, goods leaves the key out — and above the group row of a WAITING product's
  preview, only when the detail carries `service`: a tap posts `cell/ {field: "service", value: <bool>}`, the answer is drawn, a refusal is
  the note and the choice stays the server's (no local state). A live product only adds `kind_service` to its brand/code line. Order stage:
  `canMark && service` → `line_mark_service` / `line_mark_service_confirm` (no payWords variant), same door. Units come from the server.
- A seller proposes the missing group (ledger 177, `data/GroupDraftModels.kt`, `GroupCardSheet` `ProposeSection`, `FamilyGroupDoor`
  `proposeFamily` / `proposeProducts`): the card's "Uygun grup yok, yeni grup önerin" stands above "böyle yayınla" only while
  `FamilyGroupDoor.mayPropose` (a seller's own seat, or a console seat whose rights say `canWrite: false`). Opened, it asks
  `group-suggestions/?new=1&family=|product=` once (failure/empty = only the box), sends from 3 trimmed letters, busy-guarded, the sheet
  not dismissable while sending. Waiting family: cell `{field: "groupDraft", value, sure?}`, and approve/ ONLY when that was written (a
  refused publish = its sentence, the proposal stays). Live band: `products/{id}/group-draft/ {name, sure?}` on each product, the first
  answer judges. A refusal is read ONCE (`refusalBody` → `groupProposeRefusal`): sentence + `groups` rows (a tap = the normal choose
  path) + "Benimki farklı, yine de öner" only for `group_similar` (the one place `sure: true` is sent); typing clears it.
  `workisGroup.draft` (review row, `FamilyGroupSeed.draft` → preview) and `bands[].groupDraft` draw "<name> · onay bekliyor"
  (`GroupWaitingLine`, hourglass, beige) in the group's place. A live band with `inGenel` (`mainGroup` "", "—", "Genel") gets
  `BandGroupRow` under it → `LiveGroupCard`: a choice posts `bands/move/ {productIds, groupId}` (`leftShared > 0` → `group_left_shared`).
  Gruplar: `drafts` (from `console/groups/drafts/` on appear, also `headings/`) — the tree tab's door row, the second tab for a seat
  that may write OR where a proposal waits (a reader's tab is named `groups_drafts_title`), the rows above the headings; `canSettle` →
  "Olduğu gibi aç" (asked) / "Düzelt ya da grup seç" (the card, `similar` on top as `groups_similar`, Genel out of the search) →
  `drafts/settle/ {key} | {key, groupId} | {key, name, toSectorId, parentId?}`; otherwise `groups_draft_coordinator`, no buttons.
- The live catalogue redraws in place (ledger 178, `data/CatalogRedraw.kt` pure + `CatalogViewModel.redrawBands`): after a withdrawal,
  a band move or a proposal only `bands/?products=` (the touched bands' `src` products, ≤ 60 a call, a band never split). Match by
  `CatalogBand.key` = (group, family): same → keeps its place and `uid` (open state + rows re-read), missing → goes, new → inserted by
  `CatalogRedraw.treeKey` (Turkish alphabet, letters after digits and signs, sub-group after its parent, headings `mainGroup ≠ group`
  last — equal to the server's `_band_key`). Full read when loading, nothing to ask, a band > 60, a failed call or a fold into an
  unasked band; an answer older than a full read (`bandsGen`) is dropped. Open state is by `uid` (fresh per decoded band); a full read
  finds open bands again by key as their slice arrives. `acted()` (live cell, rate, redraw) → a `catalog` stamp within 30 s re-reads
  only the counts; a review/upload act and a return from a family (`familyClosed()`: bands read whole when a live count moved)
  forget it. A refused withdrawal reads nothing. The catalogue has no pull-to-refresh.
- Transport quoted per job (ledger 176, `data/TransportModels.kt` + `ui/screens/partner/TransportViews.kt`): Kargo reads
  `GET cargo/transport/` on its own (a failed/404 read changes nothing) and draws "Taşıma talepleri" ABOVE the open jobs only when
  `requests` is not empty. The form (`TransportQuoteSheet`): `exclusiveNote` on top as sent, vehicles and currencies ONLY from the
  answer, an earlier quote fills price · currency · both vehicles · note · `combinedTotal`, a leg's note goes back while its vehicle is
  unchanged; price/total leave as `WorkisMoney.wire` text, read back under each as "Gönderilecek tutar" (ledger 179, `TransportAnswer.readBack`); Send waits for a price and a vehicle, busy-guarded; a refusal's sentence
  stays in the form, `closed` / `not_found` close it, the sentence is the screen's note, the list is re-read. `mate` → the total field
  + `transport_together_ask`, `transport_days` only with both days. Order stage `job.kind == "transport"` (`OrderJobTolerant`, a bad job
  never sinks the stage; ledger 231: drawn in its own card right under the head, never under the live step): quotes in the server's order, `canAccept` → asked first, then `transport/{requestId}/quotes/{id}/accept/` and
  the stage re-read whatever the answer. Cargo term `value.quoted == true` → no level, no payer, `transport_term_quoted`; only
  "Satıcı teslim eder" can still be saved. Ledger 214: `termChoices.cargo.quoted` says the same BEFORE a quote is accepted (`levels` empty
  on purpose) → the same one sentence, then `transport_term_awaits_quote`.
- A transport quote can be bargained (ledger 297, `TransportViews.kt`; Django `2026-12-30_tasima_teklifinde_indirim_ve_ret.md`): on the
  order stage each `job.quotes[]` row reads `canAsk` · `canDecline` · `asked` · `declined` · `talk[]` (`TransportTalkTolerant`). Under the
  quote `TransportTalkLines` — `words` as sent, its time under it, oldest first, no sentence built; `declined` → carrier and price muted
  + `transport_declined`, else `asked` → `transport_asked` (beige, hourglass). Under "Bu teklifi kabul et" one row of plain INK text doors
  `transport_ask_lower` / `transport_decline` → `TransportSayDialog` (title = the door's word, "carrier · price" + `transport_ask_lower_hint`
  | `transport_decline_confirm`, one optional field `transport_say_field` ≤ 400, confirm `send_action` | danger `transport_decline`) →
  `POST transport/{requestId}/quotes/{quoteId}/ask|decline/ {note?}`; the sentence or refusal is the stage's note, the stage re-reads.
  Carrier (Kargo › Taşıma talepleri): the same record under "my quote"; open + `quote.status == "declined"` → `transport_declined_carrier`,
  else open + `asked` → `transport_asked_carrier`; beside "Teklifi düzelt" the plain `transport_stand` only while `asked` → `POST
  cargo/transport/{id}/stand/` at one press (no question, as iOS and the web), the page re-reads.
- Unit label (ledger 167): `unitLabel` beside `unit` on the `ask/` answer, a need's `components[]` and history rows — the need card's
  row and the match title print `unitLabel ?: unit`; only `unit` ever goes back (createList, picks, list rows).
- Earlier orders (ledger 172, `ui/screens/partner/OrderBook.kt` + `data/OrderBookModels.kt`): Siparişler's segment counts and the
  Panel's Siparişler count are `nActive` / `nDone` (the Panel counts the RUNNING orders only — ledger 226, `activeOrderCount`: `nActive`, else the cards not `done`). "Aktif" keeps its cards, "Tamamlananlar" is
  rows of `orders/search/?tab=done` (`OrderBookPager`, `nextOffset`, deduplicated by order id + item id, an answer to an older question
  dropped, the same question re-reads as many rows as were open). The search field is sent on SUBMIT; a search or a filter sends NO `tab`
  (Retrofit `@Query`, null = left out) and the segments and the quote strip leave while it stands; the filter button stays beside the
  field. Days are the picked calendar day, "yyyy-MM-dd", UTC both ways through the DatePicker. A row is a LINE when `item` is present —
  `mode` is the server's word; role word only when not the buyer; state / satisfaction icon + word; a carrier row draws no amount; money
  as sent in `order.currency`, never summed or converted. "Tekrar al" (`BuyAgainSheet`) only on `role == "buyer"` rows (`?line=` on a
  line) and on a finished order's stage for the buyer, never while `Graph.workspaces.canTrade` is false (in memory, true until read,
  reset on sign-out). The sheet: ticks as sent, `onSale: false` said before ticking, the old price information only, `needsChoice` /
  `mode: "ask"` = nothing chosen and the button waits, exactly one of `into` / `newTitle`, `qty` as a string, the server's `message` +
  "Listeyi aç" after, never twice. Jowi `kind: "orders"` (live and history, `AskOrdersTolerant`): the answer cut at its first "\n- "
  only when `rows` is not empty, ≤3 rows, "n kez" when `times > 1`, "Tekrar al" on `canBuyAgain`; a row and "Siparişlerde göster"
  (`query` null → none) go through `OrderBookDoor` to the Pazar tab (MainScreen switches, MarketRoot opens and clears) and are drawn
  ONLY while Pazar is a firm's — no dead door on a console / expert / seatless reader.
- "Tekrar al" orders at once (ledger 201, `OrderBook.kt` `BuyAgainSheet`, `BuyAgainDirect` in `OrderBookModels.kt`): the offer's
  `direct {can, why, code, currency, seller, validUntil}` (tolerant; absent = the sheet as it was) and the rows' `nowUnitPrice` /
  `maxQtyAtOnce`. A row with a price now prints `buy_again_now_price` in ink ABOVE the old-price line (money in `direct.currency`, else
  the row's) and, only while `direct.can`, " (" + `buy_again_max_at_once` + ")" — the amount field is never limited. `direct.can` → a
  card of its own between the rows and the list picker: `buy_again_order_now` (`WorkisIcons.Bag`, accent text, never a fill; waits for a
  tick), `buy_again_stands` under it only with `validUntil`. The press asks (`buy_again_order_confirm`), then `POST orders/{id}/buy-again/order/
  {rows[{lineId, qty}]}`: the server's `message` with a tick replaces the sheet's body, the add button leaves, `onOrdered` re-reads the
  screen behind (Siparişler, the stage); a 409's `error` stands on top and the rows stay. The seat is NOT gated in the app.
  Ledger 236 (replacing 203's row): `direct.ask` → `direct.sendLine` in body ink (the server's `why` ALONE; `buy_again_send_hint` with the
  seller only while it is empty), then `buy_again_send_seller` — full width, 52dp, the sheet's ONE fill while "Sipariş ver" is closed,
  bordered when `direct.can`; waits for a tick; asked once (`ConfirmDialog`: the button's words, the same sentence), then `POST
  orders/{id}/buy-again/ask/ {rows}`; success = the added-to-a-list state (`message` + "Listeyi aç"), a 409's `error` on top. A ticked row's
  amount has − / + keys (`buyAgainStepped`: ±1, never under 1, unreadable text left as typed). `buy_again_ask_seller`, its hint and
  `buy_again_ask_quote` are unused.
  Ledger 237: `direct.askBinds` / `direct.last {number, at, terms[], total}` and the rows' `askUnitPrice` / `askCurrency` / `askVatRate`.
  `askBinds == true` → above the sentence `LastQuoteLines` (`buy_again_what_you_send`, the terms label / text as sent) and `buy_again_total`
  = the APP's sum for the quantities as they stand (`buyAgainAskTotals`: qty × price × VAT, one sum per currency joined " + ", none while a
  ticked row has no price; `last.total` is not printed here), then "Satıcıya gönder" and a bordered `buy_again_new_price` (`fresh: true`,
  asks nothing, footer `buy_again_new_price_hint`); rows print `buy_again_ask_price` | `buy_again_price_from_seller` above the old price.
  `askBinds == false` → one door `buy_again_ask_seller` with `fresh: true`, no question, sentence `why` else `buy_again_ask_alone_hint`;
  absent → ledger 236. Ledger 238: while `direct.can` ONE section instead — `why` (else `buy_again_stands`), the large filled
  `buy_again_order_now` (asks as before) and a bordered `buy_again_ask_anyway` (asks with `buy_again_send_hint`, never `why`, then
  `buy-again/ask/` without `fresh`); the 237 section only while `can` is false. The
  seller's quote form prints the invitation's `reorderNote` (non-empty) as one muted line (`WorkisIcons.Retry`) above the currency note.
- The phone order (ledger 202, `ui/screens/partner/PhoneOrderSheet.kt` + `data/PhoneOrderModels.kt`, `GET|POST seller/phone-order/`):
  Teklifler reads the form beside the invitations (`QuotesViewModel.phoneForm`; no answer = nothing drawn). `can` → `PhoneOrderDoor`
  under the page note (`WorkisIcons.Phone`, `phone_order_title`, footer `phone_order_hint`); not `can` + `why` → the title and the
  sentence, nothing to press. `customers` / `standard` are kept RAW (`customerRows`, `PhoneOrderStandard.from`: snake_case term keys,
  camelCase read too). The sheet (`PhoneOrderDraft`, pure): customer dropdown (`phone_order_choose` until chosen, "name · city",
  `phone_order_new_firm` last; no customers → opens on the new firm, eight fields, all but the e-mail needed), products (name, code,
  amount × unit price + currency, a cross removes; `phone_order_add_product` swaps the sheet's body for the searchable `seller/offers/`
  list — read when the sheet opens, a product on the form left out, ≤ 80 rows drawn), terms opened with the standard ones (lead time,
  vade 0 · 30/45/60/90 + the standard one, the frozen "satıcı teslim" row, packaging, warranty months, returns), note. `phone_order_open`
  (accent text in the bar, waits for `ready`) asks `phone_order_confirm`, then POSTs `buyer {key}` | the eight facts, `lines[{sku, qty,
  unitPrice}]` as wire text, `vadeDays`, `note`, and `leadTimeDays` / `terms.packaging|warrantyMonths|returnsText` ONLY when typed —
  `deliveryMode` never. The app checks no term; a 409 / 400 `error` stands on top, the typed values stay. Opened (same sheet): `said`
  with a green tick, the buyer's name, `poNumbers` (mono, selectable), `phone_order_not_signed` (beige) on `signed == false`; then
  `phone_order_send`: `message.text` selectable, `phone_order_whatsapp` = ACTION_VIEW `message.whatsapp` as sent, `phone_order_share` =
  ACTION_SEND, footer `phone_order_send_hint` (ledger 203); the bar keeps "Tamam", Teklifler reads again.
- The phone order lives on the Panel (ledger 262, replacing where 202 / 205 drew it): for a seller while `phoneForm.can`, a door chip
  `phone_order_title` (`WorkisIcons.Phone`) after Siparişler that opens the SAME sheet (`DeskDoor.action` — a sheet, not a page); not
  `can` = no chip. Every `pendingFixes` row waits in "Sizde" (`MineRow.PhoneFix`: `phone_fix_says` + the note in quotes, "order no ·
  buyer" under it) and a tap opens `PhoneFixSheet`; both re-read the Panel. The sheet's form opens with `phone_order_hint`. Teklif
  istekleri draws no door and no corrections — only `PhoneOrderWhy` (the server's `why` while not `can`); its Jowi labels never name
  the phone order.
- The seller's correction of a phone order (ledger 205, `PhoneOrderSheet.kt` `PhoneFixSection` / `PhoneFixSheet`, `PhoneOrderFix` in
  `PhoneOrderModels.kt`): `seller/phone-order/` › `fixes` is kept RAW (`pendingFixes`; an odd shape = none, never hides the door). Teklifler
  draws one section per fix ABOVE the phone order door whatever `can` says: `phone_fix_says` (`WorkisIcons.Bubble`), buyer + order number
  (mono), the buyer's `note` in quotes, the row `phone_fix_correct` (Pencil) → the sheet: every line's amount + unit "×" unit price +
  currency opened with the order's figures, note field `phone_fix_note`, footer `phone_fix_hold`. `phone_fix_correct` (accent text in the
  bar) only while a figure differs — `PhoneOrderFix.changed` sends ONLY the changed lines `{id, qty, unitPrice}` as wire text + `note`;
  `phone_fix_stand` only while nothing differs — `lines: []`. No question before either. `POST seller/phone-order/{orderId}/correct/`:
  success = the sheet closes, `said` is Teklifler's note, the screen reads again; a 400 / 409 `error` stands on top, the typed values stay.
  "Teklif iste" (`ListDetailScreen.kt` `SendPreviewSheet`): a refusal with `code: "agreement"` draws `entry_open_agreement` under the
  sentence (`agreement/pending/` re-read, `AgreementReacceptScreen` in a full-screen dialog), `code: "plate"` draws `entry_open_company`
  (Firma's `CompanySections` in a full-screen dialog); the sheet stays open under both.
- The order screens tell Jowi what they draw (ledger 239, `data/TradeScreenLabels.kt`): Siparişler, an order's page and the "Tekrar al"
  sheet write `ScreenContext.set("partner.orders", {view: list | order | buy_again, po}, labels)` after `setPage("orders")` — the
  screen's own catalogue labels, the one tinted action `primary`, the rest `secondary` or bare; "Tekrar al" names ONLY the doors the
  server opened (`direct.can` · `ask` · `askBinds`). `setPage` drops a `partner.orders` snapshot, so it never rides along from Listeler /
  Teklifler. Ledger 240: the sheet's − / + keys are read "<product>, Miktar ±1" (`contentDescription`).
- Teklif istekleri and the quote form tell Jowi too (ledger 245, `TradeScreenLabels.quotes` / `quoteForm`): screen `seller.quotes`, `state
  {view: list | quote_form}`; the page names "Telefon siparişi" only while `phoneForm.can`, the permissions door only while
  `standingCount > 0` (said again when they arrive), the form names `standing_toggle` only when the switch is drawn and `send_quote` is its
  one `primary`. The form is its own destination here, so the page writes its labels again when it comes back. `setPage` drops this
  snapshot as well. The form's note field is `quote_note_title` / `quote_note_placeholder` (never the buyer's `note_title`).
- Teklif istekleri in two piles (ledger 258, `QuotesScreen.kt`): under the page's doors a segmented row `quotes_tab_waiting` (+ " (n)"
  above zero; `awaitsQuote` = no quote AND the invitation open) · `quotes_tab_sent` (everything else); not chosen yet = the waiting pile
  when it holds anything; an empty pile says `quotes_waiting_empty` / `quotes_sent_empty`; the count is the app's count of its rows. The
  card's door is a ROW `prepare_quote` (pencil, accent text, chevron, 48dp) — never a fill; `send_quote` is the form's title and its one
  fill, with the paper plane. The form's discount and unit price are 16 / 17 mono, right-aligned; wiping the discount puts the list
  price back. Ledger 259: the waiting segment reads "Teklifinizi bekleyen (n)" and the card draws NO blue "teklifinizi bekliyor"
  line — `awaiting_your_quote` is not used on this page (nor in its Jowi labels).
- Unread yazışma messages read "N `msg_word`" wherever they are counted (ledgers 260 / 261): the Panel's Siparişler door, the "Sizde"
  row of an invitation, the Teklif istekleri door — split by `PartnerBadges.quotesSplit`: `invUnread` summed over the seller's
  invitations as "N mesaj", the rest of `pages.quotes` as "N yeni" — and on Teklif istekleri itself (`QuotesViewModel.unread`, `badges/`
  read on every load): each card's Yazışma row ends with its own count, the answered segment reads "Gönderilen · N mesaj". "Teklifi
  revize et" is a row of the card's actions (pencil, accent, 48dp, NO chevron — it asks first), never a link in the quote's box.
- A Teklif istekleri card's head (ledgers 263 / 264, `InvitationHeader`): first line = the buyer's short name (15 semibold, accent
  text) with the stage's number or word beside it; `buyer.city` is not drawn. Second line, 13 muted: `rfqNumber` (mono 12, as sent —
  requested of Django, never composed) + " · " + the day of `createdAt`; while it is absent or empty the server's title as before.
  Ledger 266: the quote form opens with the same two lines.
- A Teklif istekleri card's doors are ONE row (ledger 265, `DocRow`): the request / quote / order documents, Cari (credit-card icon)
  and Yazışma (its unread count before the chevron) — accent-text icon, Plex Sans 14 medium in ink, a chevron, 44dp. "Teklifi hazırla"
  keeps its accent word, "Teklifi revize et" no chevron.
- The quote form refuses a line the server would drop (ledger 267, `QuoteLineGuard` in `QuoteLoad.kt`): the server drops in silence a
  line whose quantity or unit price does not read above zero and then says "Ürünlerinizden birini seçin". Captions stand over the two
  number boxes (`discount_caption`, `unit_price_field`, 10sp faint). A discount ≥ 100 % or below 0 stays as typed in danger ink, does
  NOT move the unit price and is not sent as `discountPct`; Send prints `quote_line_guard` and sends nothing while a priced line's
  price or quantity reads ≤ 0 or a discount is out of range.
- A row off the quote · the won order's figures (ledger 294, `QuotesScreen.kt`; Django `2026-12-30_teklif_karti_rakamlari.md`): every
  product row of the quote form ends with a muted icon door (`WorkisIcons.MinusCircle`, `quote_row_skip`) — pressed, the name is struck
  through and faint, the fields leave, the row says `quote_row_not_quoted`, the door becomes `WorkisIcons.Undo` (`quote_row_restore`)
  and brings the row back with what was typed. A skipped row (`skipped`) is in no running total, no guard and not in Send's `lines`
  (all skipped = Send closed); ONLY the draft carries it — `pricedLines(draft = true)`: the line with `skip: true`, or `{sku, skip}`
  alone with no price — and `applyDraft` reads it back. `OrderStory` in the won-order box under the PO number: per line with `net` +
  `unitNet` "qty × unitNet = net · KDV vat" (mono 11 muted) and `amount` at the end; `order.totalRows` (more than one) after a hairline
  as sent (`strong` heavier); `order.quoteGap` as one muted sentence. No field = nothing drawn; no sentence built here.
- The order letter's paper prints the VAT (ledger 268, `ListDetailScreen.kt` `PaperSum`, `optionSums` in `ComparePage.kt`): under the
  lines `goods_total_ex_vat`, one `vatLine(rate)` per rate (the picked lines' own `vat` / rate summed as the server sent them — nothing
  computed) and `order_total_inc_vat` in bold, per currency; where no picked line carries a rate the single `total_label` stays.
  Ledger 269: nothing is summed across currencies; on a two-currency letter each line's amount carries its own currency.
- The Jowi tab names the screen the asker came from (ledger 246): `ScreenContext.Snapshot.title` (never sent) — Siparişler, an order's
  number, "Tekrar al", "Teklif istekleri", "Teklif gönder", "Satın alma listeleri". With no list open and a titled snapshot the tab's
  scope picker reads "<title> | Genel"; a newly arrived scope starts on the screen; on "Genel" the ask goes WITHOUT `screen` / `state` /
  `visible` (`JowiViewModel.screenCtx`), `page` as before. An untitled snapshot (catalogue, Firma, a list's page) is sent as it always was.
- The carrier-picking door on an order's page (ledger 254, `OrderStageScreen.kt`): `next.action == "cargo_pick"` → the `cargo` step's
  card ends with `cargo_pick_carrier` (ShippingBox), which opens the orders list's `CargoLevelSheet`; the stage is read again when it
  closes. The server names the control, nothing derived. Kargo's open job: a bare-day `pickupAfter` ("2026-12-29") prints "29.12".
- A list's card on Listeler (ledger 251, `ListsScreen.kt` `ListRow`): the name at the card's whole width, never cut; under it the facts
  and the status pill in one `FlowRow` (one line when both fit, else the pill on its own line); 8dp between cards.
- A sheet's door to Jowi (ledger 252, `JowiDoor` in `ScreenContext.kt`): "Tekrar al" covers the bottom bar, so its top row starts with an
  uncoloured ✦ circle (`sheet_ask_jowi` as its accessibility name) while the offer stands, no result yet and the bar has a Jowi tab
  (`JowiDoor.reachable`); a press closes the sheet and `JowiDoor.ask()` → MainScreen picks the Jowi tab, whose scope reads "Tekrar al |
  Genel" (also when the sheet was opened ON the Jowi tab). The quote form is a screen under the bar — no door.
- Onaylar, Cari and the carrier's Kargo tell Jowi too (ledger 250, `TradeScreenLabels.approvals` / `ledger` / `cargo`): `page` `onaylar` ·
  `ledger` · `kargo`, screens `partner.approvals` · `partner.ledger` · `carrier.cargo`, titled with the page's name, the labels every
  page CAN draw and NO `primary`. Before it a question from these pages rode the previous page's `page`.
- The list pages tell Jowi too (ledger 247, `TradeScreenLabels.lists` / `listDetail`): Listeler = `buyer.lists`; a list's page =
  `buyer.list_detail`, `state {status}` as the server says it, labels by stage — draft: `request_quotes` the one `primary`; quoting:
  `award_action`; ordered / closed: none. No title on the list's page (the scope keeps the LIST's name, `ctxList` as before).
  `ScreenContext` drops a trade snapshot (`TradeScreenLabels.ALL`) on `setPage`, on `openList` of ANOTHER list and (the list page's own)
  on `closeList`. Ledger 248: the pick card's variant button wraps (no `maxLines`) — a long variant is read whole.
- "Kimden": a name several member firms fit (ledger 243, `data/QuoteFromChoices.kt`, `ListDetailScreen.kt` `QuoteFromDialog`): the reading's
  `choices` (raw; a key as text or number, read as text) with no `ask` → under the reading the server's `choose` sentence and one switch
  per firm, ALL ON; a new reading resets them. "Evet, böyle" sends `QuoteFromChoices.merged` — the record as it came plus the firms still
  on (`{key, name}`), five at most in all, a key never twice, `only: true` only when `saidOnly` and one was added; no `choices` = the
  record untouched.
- A product's name is never the one-line title of a narrow sheet (ledger 241): the list row's quantity dialog is titled `qty_field`
  and the name stands as its first row, whole (no `maxLines`).
- A list's name in full (ledger 242, `ListDetailScreen.kt` `Header(fullTitle)`): when the bar's one-line title is cut (`ListTitle` reports
  `hasVisualOverflow`), the page's header starts with the name — 22 semibold, wrapped, as typed, never recased — above the date line. The
  bar keeps its title (rename lives there); a name that fits is not repeated.
- A list for one firm (ledger 238, `ListDetailScreen.kt` `SendPreviewSheet` / `SingleDoors`): `lists/{id}/` › `single {seller, words, last}`
  (tolerant, null on most lists) with non-empty `words` → under the rows `LastQuoteLines`, `last.total` AS SENT (the server's sentence,
  never the app's sum), `words`, then the sheet's fill `buy_again_send_seller` (52dp; asked once with `words`, then `request-quotes/
  {excluded, sign: true}`) and a bordered `buy_again_new_price` (the same door without `sign`), footer `buy_again_new_price_hint`;
  the usual "Gönder" is not drawn. `sign` is never sent anywhere else (`RequestQuotesBody.sign` null is not encoded).
- The standing price permission (ledger 238, `data/StandingModels.kt`, `ui/screens/partner/StandingViews.kt`): `seller/invitations/` ›
  `standing {words, lastDay, times, maxTimes}` and `standingPrices` are kept RAW. Quote form: only while `standing` decodes AND
  `signNotice` is not empty, `StandingFormSection` after the lead-time / validity / vade / delivery card — switch `standing_toggle` (off),
  and while on the day (`standing_until`, M3 DatePicker, tomorrow … `lastDay`, opens three months on) and − / + keys (`standing_times`,
  1 … `maxTimes`, opens at `times`); `standing.words` under it. ONLY Send carries `standing: true, standingUntil: "yyyy-MM-dd",
  standingTimes` and only while on — the draft autosave and the preview never. Teklifler: `standingPrices` not empty → `StandingDoorRow`
  (`standing_door`, the count as a bordered number) under the phone order door → `StandingPricesScreen` (full-screen dialog, `GET
  seller/standing/`): buyer, "number · `standing_until_line`", each line (name, unit price, `standing_max_qty`), `standing_revoke` asks
  `standing_revoke_ask`, then `POST seller/standing/{quoteId}/revoke/` — the answer's `permissions` replace the list and the door's
  count, `message` stands on top; empty → `standing_empty`. The app checks no rule of the permission.
- A list's source (ledger 206): the list page's meta line prints `list.sourceLabel` as sent (requested of Django) or the date alone —
  the `source` code is never printed.
- Ürünler for every firm that buys or sells (ledgers 207 / 209, `PartnerCompany.side` / `showsProducts`, `CompanySections.kt`
  `ProductsStartScreen`): the Panel's Ürünler door stands while `showsProducts`; its number is `counts.approved` and its badge
  `reviewBadge(counts.proposed)` ("n `panel_in_review_word`", none at 0), both only for a seller. `MarketDest.Catalog` for a firm that is
  not a seller = `ProductsStartScreen`: `selling.note` in its card and, only for `selling.state == "none"` on a seat with `canTrade`, the
  screen's ONE fill button `selling_start_load` (full width, 52dp) → `company/start-selling/` → `company/` + `auth/workspaces/` re-read
  (the same door becomes the catalogue); a refusal's sentence under it. Firma no longer draws a card for `none` (`held` / `owed` /
  `asked` stay); under the tax line it prints `side_firm_on_workis` + the side word (a buyer-only firm: "`side_buy` · `side_sell_not_started`")
  and for a buyer-only firm a `selling_start` row → `OrderBookOpen.Catalog`. Hesap: `side_on_workis` row under the firm row, the same
  `selling_start` door for a buyer-only firm; nothing for a carrier-only firm. The side is a state, never a choice.
- A published product's own page (ledger 208): an OPEN live band of exactly one family (`CatalogBand.pageFamily`: every `src[].familyId`
  the same, else the band's own) gets a first row `product_page` (`WorkisIcons.Photo`) → the family screen; the catalogue's open tab lives
  in `CatalogViewModel.segment` so the way back lands on Canlı katalog. `specAttrs[]` `key` / `label` / `value` / `unit` are read through
  `SpecText` (string · number · bool; a whole number without decimals, else with a comma).
- Two taps on a live catalogue row (ledger 209): the picture of a band row and of an offer row is a `ZoomThumb` (ledger 153's dialog,
  no photo = no tap); the rest of the row keeps its action (band opens, offer row opens the edit sheet).
- Jowi's purchase card (ledgers 210–212, `JowiScreen.kt` match card, `JowiCardMemory.kt` `DestinationLine`): a matched product prints
  NO price (`priceMin` / `priceMax` / `currency` are not drawn; a variant option is its `label`, else `sku`, never `price` — ledger 213) and its name is never cut (no `maxLines`). The destination: `dest_list_name`
  + ":" — with no server title the name field stands under it at full width (placeholder `dest_name_placeholder`), else the title beside
  it; the link under it is `dest_or_existing` while nothing is picked and drafts wait, `dest_change` once a list is picked or the server
  named one, none otherwise — accent text, never blue. "Teklif topla" is the card's one button: full width, 44dp, its own block; the
  kiremit fill only while `vm.isLastReply(line)`, an older card draws it bordered and muted; the disabled rule is unchanged. The zoom
  dialog's white card is a square (`aspectRatio(1f)`), the canvas around it.
- Choosing is signing (ledger 204). Seller (`QuotesScreen.kt`): `seller/invitations/` root `signNotice` (non-empty) is one faint line
  on top of the quote form, above the reorder and currency notes, as sent; root `hasStandardTerms` false → the `quote_keep_standard`
  switch (after the returns field) opens ON, true → OFF; on → Send carries `saveStandard: true`, the draft autosave NEVER. The
  invitation's `draft` is kept RAW and read only by `standardSeed` (`standard: true`, a real bool): when `quote/draft/` gives no draft
  and the form is untouched, `seedStandard` fills lead time, validity, vade (0/30/45/60/90 only), delivery mode, packaging, warranty
  months / text, returns — never a price, amount, note, letter or load; not saved as a draft until the seller edits. Buyer:
  `proposal.single` while quoting → no "pick all" menu in `CompareTable` (`bulk`), `proposal_single_title` above the table, the button
  reads `award_action_one`; the cell ticks and "take all from seller" stay. The order-letters sheet's fill button asks first
  (`ConfirmDialog`, title = the button's own word, `award_confirm`), then `lists/{id}/award/` as before.
- Catalogue open by default (ledger 173): `company/` › `catalogHelper.granted` with `grantedAt: null` reads `catalog_helper_default`
  (no date); the console partner row's `catalogHelper.byDefault == true` prints `catalog_helper_by_default`, never `since`.
- Jowi asks first (ledger 157): `POST ask/` may answer `kind: "ask"` — `askOptions` then `showAll` (muted) are drawn as the turn's
  `JowiOptions` (no stamp under it, even with no options); a tap sends `{q, use?, all: true}`. The `match` that follows carries `use`
  (`AskMatch.use`, kept across history re-reads) and the ticks leave with `item` + `use` + `all: true`. Without `use` nothing changes.
- A long variant series (ledger 181): the match row's `nVariants` larger than the `variants` sent → "40 / 258 varyant" (`AskProduct.variantsBeyond`,
  shown / all + `variants_word`, faint) under the picker; equal or absent → nothing. Ledger 182: the same line under a list row's variant panel
  (`PLVariantList.variantsBeyond`), both written with `WorkisMoney.count` (the app language's thousands mark). The picker keeps the server's order, `selectedSku` selected.
- An account's e-mail (ledger 158, `ApplicationDetailScreen.kt`): the application's e-mail row is LOCKED when `workis.console.seat ==
  "lead"`; `applications/{id}/update/` answering 202 on `email` = nothing changed yet (a confirmation link went out) — the field goes
  back to the address in force, `message` is shown, no tick. Jowi's fixed answer (`source: "rule"`, no `surface`) draws no stamp; no
  field that changes the address is ever opened.
- The desk reaches an account's address change (ledger 190, `ApplicationDetailScreen.kt`, `ConsolePartners.kt`, `data/ConsoleModels.kt`
  `AddressChange`): a `console/partners/` row carrying `applicationId` AND `id` (`PartnerRow.applicationRow`) draws a bordered
  `partner_app_door` (Building) → `ConsoleDest.Detail(row, back = Ortaklar)` with the row's `partnerId` + `status`, so the bar never
  offers "create firm"; Başvurular unchanged. An account = `partnerId` in the detail or the row: the e-mail row reads
  `account_email_label`, is locked for every seat and NEVER saves on cell exit; under the fields a card says `account_email_seal` and,
  unless `workis.console.seat == "lead"`, a bordered `account_email_ask` (Envelope) opens the sheet — address in force (mono,
  selectable), `account_email_new`, `account_email_ask_sub`, confirm `account_email_ask_confirm` once the trimmed text has "@",
  busy-guarded → `applications/{id}/update/ {field: "email", value}`; asked = sheet closes, `message` in the note band, the row keeps
  the old address, no tick; a refusal stays in the sheet in danger ink. Sorular: `tag == "address-change"` (ConsoleQuestion and the
  summary's rows; never the text) → `AnswerSheet` teach starts OFF and `answer_address_change_sub` stands under the field.
  Ledger 220: the desk's `AnswerSheet` ends with `close_unanswered` (accent text, no footer — ledger 221), asked once
  (`ConfirmDialog`: that word and `close_unanswered_sub`), then the existing `questions/{id}/done/`; teach starts OFF on the desk for every question.
  The expert seat's sheet has no such row and keeps teach on (`onCloseUnanswered` null, `teachDefault` true).
  Ledger 192: the detail's `addressChange {new, askedAt, expiresAt}` (`AddressPendingTolerant` — null, absent, junk or an empty `new`
  = no line) draws `AddressPendingLine` (Clock + `account_email_pending` with `new` and `expiresAt` through `WorkisClock.stamp`, beige
  ink) right under the account's e-mail row and under the sheet's form, there with `account_email_pending_again`; the ask button stays
  open. After a 202 only `addressChange` is read again (`rereadAddressChange`, typed fields stay); nothing is kept.
  Ledger 191: the address card is the LAST card of the page (after the agreement and the prior questions); the sheet's title is
  `account_email_ask_title` and the address in force stands under its label. A read-only `FormRow` (`locked` / `frozen`, every
  screen — `ReadOnlyRow` in FormRows.kt): label and value on ONE line when both fit (measured), else the label with its lock on top
  and the value under it, left-aligned, whole, selectable — no line limit; editable rows unchanged. `FormSection` clips to its shape.
  Ledgers 215 / 216: a Sorular row's `addressChange {applicationId, new}` (`AddressAskTolerant`: both needed, else null) is only the
  shortcut's data — `tag` still says what the row is (badge `badge_address_ask`), the address is never dug out of `q`. With it the row's
  button reads `address_ask_open` + " →" and opens the SAME sheet (`AddressAskFromQuestion`, the application's `AppDetailViewModel` bound
  by id) with the new address written; under the footer `address_ask_from_request` (in force, new) in beige ink on the `beigeBg` band;
  nothing is sent until the sheet's button, then the server's sentence stands on the list and the list is read again. The sheet's
  new-address field carries a small muted label (`account_email_new`) above it and a muted pencil at its end that focuses it; in DARK
  the field is a well on `canvas` (the sheet stays on `surface`), light unchanged — this sheet only so far.
- Ledger 174: Sözleşmelerim = the LAST section of Firma bilgileri (`CompanySections.kt` `MyAgreementsSection`, Company mode only) from
  `GET company/agreements/` — only `latest` rows open (an absent `latest` reads true): title · v{version}, time · signer, then
  `my_agreements_in_force` (`current`) | `my_agreements_waits`, icon + word; the rest folded in "Önceki sürümler (n)" (`earlier_one`).
  Loading · failed read (its sentence) · empty are three states; the state lives in the composition keyed on the firm. `pdfUrl`
  goes through `download` ONLY when it resolves to https on the Workis host (the shared interceptor puts the token on every host),
  busy-guarded, a non-PDF/failed fetch = a sentence, shown in `PdfViewerDialog`. Pre-check: `review {state, label, notes}` on
  `ApplicationRow` / `ApplicationDetail` (`AppReviewTolerant`) → `AppReviewChip` (ready/active green · desk beige · else muted) on the
  console row and a card on top of the application page; after a SAVED field `rereadReview()` replaces only `review` (never
  `load()`, newest read wins, a failure changes nothing). `vlines[]` "Teslim aldım" only on `canReceive == true`; `received` = the tick.
- Knowledge (Bilgi) is ONE screen behind a seat: `ExpertKnowledgeScreen(seat = Expert | Console)` with
  `KnowledgeViewModel` (expert/* vs console/* doors; console adds semantic search, author tags, pairs).
- Expert slice 2: `ExpertEarnings.kt` (door = the Panel's "Bu ay" card) and `ExpertAccountSections.kt`
  (Hesap sections for role 5 + departure/rejoin). Money stays decimal-as-string end to end.
- Every "it's done" state is `OutcomeView` (glyph + mono title + one paragraph + one kiremit action).
- Cell-exit autosave rows: `FormRow` (ui/components/FormRows.kt) — `onCommit` fires when
  focus leaves; expert form saves a prefs draft, application detail POSTs one field per call. The FIRST mail a tester gets is Workis's own, not Firebase's template: the Django System page (`/workis/console/sistem/` › Test app invitation) or `python manage.py send_tester_invite --platform android --link <invite link> mail…` sends the branded HTML mail with the group's invite link (Firebase console › Testers & Groups › Invite links); Firebase then mails only the 'new build' notices.

## API rules (from API_CONTRACT.md — the mobile side never edits Django serializers)

- Base: `https://workis.ai/api/v1/` · header `Authorization: Token <key>` (NOT Bearer), `Accept-Language: tr|en` on every request.
- Responses are camelCase; money is decimal-as-string → `BigDecimal`, never Double.
- Decode tolerantly: nullable fields + `ignoreUnknownKeys = true` (backend lights fields up after client ships).
- 401 → wipe token, back to login. 403 → routing signal (missing seat profile → onboarding), not an error screen.
- No pagination on `/workis/` lists, no WebSockets (poll/pull-to-refresh), push not implemented yet.
- Login is ONE door (ledger 56/58): send-code calls `POST /auth/door/ {email, lang}` — `known: true` → the code step
  (`otp/verify/`, `confirmSignup: true` kept), `known: false` → the native wizard opens with the address (`applyUrl` is only
  the signal, never a web view). Refusals (400/429/502) show the server's `error` as it arrives. No apply card on the login.
  `POST /auth/validate-token/` on launch.
- Roles are exact-match ints: 1 Partner, 2 Guest, 3 Coordinator, 4 Region lead, 5 Expert. Coordinator console
  only for role 3 or 4; role 5 gets its own Panel (`ui/screens/expert/`, `/workis/expert/*`) and no Cases tab.
- §10.2 re-acceptance: `GET /workis/agreement/pending/` after sign-in (AuthRepository.agreementPending) → the
  paper opens once per launch (`AgreementReacceptScreen`); Hesap keeps a reminder row until accepted.
- Live console endpoints emit ids/vkn as NUMBERS ("id":121) although the contract reads string — decode
  id-like fields with `FlexString` (data/ConsoleModels.kt), never plain String.

## Strings / i18n — single source: the iOS String Catalog

`jowiAIs/Shared/Localizable.xcstrings` is the ONE translation source for both apps.
`python3 tools/generate_strings.py` regenerates `res/values*/strings_catalog.xml`
(camelCase keys → snake_case: signInTitle → R.string.sign_in_title) and
`res/xml/locales_config.xml`. Run it after any catalog change; never edit the
generated files. New language = new locale in the catalog + rerun + add it to the
language pickers (LoginScreen tabs, AccountScreen) + Django `settings.LANGUAGES`.
Hand-kept `strings.xml` holds Android-only keys (app_name, bio_*, lang names…) —
never duplicate a catalog key there.

## Brand (canonical source: iOS `WorkisTheme.swift`; mirrored in `ui/theme/`)

- Kiremit-400 `#E8703F` = primary button fill only; kiremit-500 `#D95F2E` = slash/icons.
  One tinted primary action per screen; success green is status, never action; no pure black/white.
- Blue (`colors.blue`, ledger 75, 2026-10-28) means ONE thing: "sıra sizde" — the reader's own move is pending ("teklifinizi
  bekliyor"). One place per screen at most, always beside a word; never a link, a title, a document row (those are muted ink) or
  a second accent. Kiremit stays the one action colour.
- Sheet level (ledgers 216–218, `ui/components/SheetLevel.kt`): in DARK a bottom sheet stands on `surface` and its form boxes are
  wells on `canvas`; LIGHT unchanged, no new colour. Import `ai.workis.jowi.ui.components.ModalBottomSheet` and
  `ai.workis.jowi.ui.components.OutlinedTextField` in every file, never material3's: the sheet sets `LocalSheetLevel`, and
  `FormSection` and every outlined field read it (`sheetWell()`). A form sheet's ground is `surface` (two that stood on `canvas` flip
  in dark only); a custom sheet that passes its own ground (story, group card) keeps it. Pages, full-screen dialogs, PDF / photo
  windows are untouched; a hand-drawn box inside a sheet takes `sheetWell() ?: <its own ground>` when it is a form box.
- A sheet's title never stands between two bar buttons (ledger 219): a sheet whose top row carries both a dismiss and a confirm
  draws its title UNDER that row, 22sp semibold (order letters, the order book's filters); most sheets keep the title on top and the
  buttons at the bottom. System controls (M3 `DatePicker`, relative dates) follow the app's language through the AppCompat per-app
  locale — never read `Locale.getDefault()` for a device language.
- IBM Plex bundled in `res/font` (Sans variable + Mono statics). Mono only for logo/digits/eyebrows; Sans for reading text.
- Reading step (ledger 57, 2026-10-13): sizes written at call sites are DESIGN sizes; `ui/theme/Type.kt` renders ≤15 at +2
  (floor 11), 16+ as written, a paired `lineHeight` grows by the same amount. It lives in `ai.workis.jowi.ui.theme.Text` —
  import THAT `Text` in every file, never `androidx.compose.material3.Text`. A hand-built `TextStyle` for a text field goes
  through `.readingStep()`, a `SpanStyle` size through `readingSize()`. System font scale multiplies on top; no in-app text-size setting.
- Loading idioms: inline button spinner / breathing slash (`WorkisMark(breathing = true)`) / typing dots — never mix.
- iOS "Liquid Glass" is NOT faked — use Material 3 tonal surfaces. Cards: `surface` color, radius 20dp, 1dp `border` hairline.

## Scope

Port only Workis-era screens: Splash → OTP Login (TR/EN tabs + public Jowi ask) → Apply wizard →
Main tabs (Panel [role 3/4 console · role 5 expert] | Pazar/Başvuru [partner] · Hesap · Jowi) + console/expert/partner screens.
Do NOT port legacy jowi/Decora screens (ContentView, ChatView, Dashboard…) or `/api/ask-question/`.
`/workis/console/sistem/` stays web-only. Localization via `strings.xml` + `values-tr/` (not a hand-rolled struct).
