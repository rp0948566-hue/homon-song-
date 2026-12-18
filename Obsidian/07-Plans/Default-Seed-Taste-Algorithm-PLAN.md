# Default Seed Catalogue + Taste Drift: Build Plan
(Author: Opus planner. Implementer: Sonnet medium. All design decisions made; do not redesign.)

Project: `C:\Users\rp094\OneDrive\Desktop\song\Opentune` (Honmoon, package `com.opentune`).
Rules: GPL3 LICENSE stays. Protocol ids not renamed. Default look unchanged except one new player button. One gradle at a time, in background. Grep first, Read with offset/limit (never whole HomeScreen/BottomChrome/PlayerSheet/PlayerScreen/PlayerParts/LibraryHome).

## 0. Findings: existing code (verified)
| Thing | Where | Reuse |
|---|---|---|
| Per-song/artist logistic taste model, online learning, 20 features | `core/src/main/java/com/opentune/data/reco/TasteModel.kt` (`Taste`, `score`, `rank`, `learn`), prefs `taste_model` | Keep as scorer; feed real skip counts (4.6) |
| Long-run profile (artist affinity 45d half-life, songAffinity, repeats 6h, timeOfDayLift, fatigue) | `reco/ListenerProfile.kt` | via TasteModel; don't duplicate |
| Session skip/through, `discoveryShare()`, `autoplaySkipStreak`, `outcome()` (skip <30s; through 60% or 120s) | `reco/ListeningSession.kt` | use `outcome`, `SKIP_MS`, `discoveryShare`, `autoplaySkipStreak`, `artistKey` |
| Queue ordering | `core/.../playback/QueueEngine.kt`: `upNext` (l40), `sequence`, `steer` (l121) | add score adjust (5.3) |
| Autoplay radio fetch/blend/rank/append | `core/.../playback/PlaybackService.kt` `extendQueueIfNeeded` (l3666), `ask()` ~l3701, `QueueEngine.upNext` l3757, dislike/hidden filter l3768 | hooks 5.2 |
| Listen end | `PlaybackService.finishListen` (l1837) -> `learnFromListen` (l1858) | skip hook |
| History writes only plays heard >= min(30s, dur/2): `trackListening` l1963-1967; `History.record`; `History.records` (newest first, max 10k, `history.json`) | | Skips <30s never in History -> need skip log |
| Permanent unplayable | `PlaybackService` recover area l4065 (`permanent = ... PermanentlyUnplayableException`) | `markUnplayable` |
| Radio endpoint | `core/.../data/innertube/Innertube.kt` `next(videoId)` (l633, 5min cache); `InnertubeParser.parseWatchQueue(root, songsOnly, allVersions)` (l1363). songsOnly may swap OMV->ATV so resolved id can differ | seed resolution |
| YT radio picks w/ filters | `reco/Recommendations.kt` `youtube(videoId)`, `after(seed, engine)` | unchanged |
| Dislike exists | `core/.../data/library/LibraryStore.kt` `dislike(song)` (l405), `isDisliked` (l399), `disliked: StateFlow<Set<String>>` (l269); `PlaybackService.skipDisliked` (l923) | player button calls it; add `undislike` (missing) |
| Menu dislike | `app/.../ui/AppRoot.kt` l398-402 (Pill, no Undo); `SongMenuActions.dislike` `ui/components/SongMenu.kt` l92; `LocalSongMenu` l109 | add Undo |
| Hidden | `library/Hidden.kt` `HiddenList.hides(song)` | filter |
| Like button in player | `app/.../ui/player/PlayerScreen.kt` `RowScope.TitleRow` (l2882): `StarButton` (Apple l3075)/`HeartButton` (l3127) at l2977, then More; also in `TitleFlight` (l3023) | insert Dislike here |
| Home gate | `app/.../ui/home/HomeScreen.kt`: `hasTaste` (l382, >=25 plays); feed filter `NOSTALGIA` (l384-385, regex l955); gate uses l402 vinyls, l407 PopularToday, l430 quick-picks; `arrangeHomeShelves` `pickIndex` l597; `FreshPicks` l138 | loosen only 3 pick gates |
| Radio shelf | `core/.../data/MusicRepository.kt` `radioShelf(engine)` (l383) returns empty when history empty (why Recommended stays "Finding picks…"); `refreshPicks()` l175; `HomeSeed` l352 | seed fallback + blend |
| Recommended tab | `app/.../ui/home/RecommendedScreen.kt` | no change (fixed via radioShelf) |
| Mood/gym | `app/.../ui/mood/MoodScreen.kt` `moodSongs(q)` (l170, weighting l183) | add dislike/retired filter |
| ResetAll | `app/.../ui/library/ResetAll.kt` -> `clearApplicationUserData()` | no code; wipes new JSON so seed returns |
| Storage | No Room. JSON via `core/.../data/SavedFile.kt` (atomic, unreadable set aside) + SharedPreferences. Init in `core/.../data/Core.kt`, flush `Core.flush()` | follow `History` pattern |
| Desktop compiles `core/src/main/java` (`desktop/build.gradle.kts` l26, l221) | | new core code must be no-op when uninitialised; use only Context/File |
| Helpers | `ExploreFeed.weave(lists)`; `SongIdentity.distinct(cands, known)`; `ContentFilter.songs/shelves`; `isYouTubeId(id)` (`TrackIds.kt`); `Podcasts.isEpisode`; `String?.durationMillis()` (0 unknown); `Pills.done(text)`, `Pills.withAction(text, action){}`; `Song` @Serializable w/ `queueTier`/`smartShuffle`; `QueueTier {CONTEXT,USER,AUTOPLAY}`; `MediaItem.toSong()` carries queueTier | |

Scope cuts: no Room; no duplicate per-song plays store (day/week/month from History); no new time-of-day model; no language/era/keyword clustering (vibes = radio adjacency + artist); no "why" text line in player (changes TitleRow height) -> reason on long-press + small dot for tasting songs; no dislike button in Landscape/VideoFullScreen.

## 1. Architecture
Two new core objects:
1. `SeedCatalogue` (`core/.../data/reco/SeedCatalogue.kt`): 32 curated ids as Kotlin constant; first run resolves each via one `Innertube.next(id)` (seed song + radio); cache `filesDir/seed_catalogue.json`; provides `prior(videoId)`, seed families, Home picks, blend helper.
2. `VibeBook` (`core/.../data/reco/VibeBook.kt`): skip log, user-born vibe families, unplayable list in `filesDir/vibe_book.json`; derives `Snapshot` by replaying History plays + logged skips + likes + dislikes through vibe state machine (pure, testable). Provides `adjust()`, `shapeBatch()`, `blocked()`, `reason()`, `skipped()`, `learnRadio()`, `markUnplayable()`.

Flow: `Innertube.next(seedId)` -> SeedCatalogue.entries; History.records (plays>=30s); VibeBook skip log (<30s, written by PlaybackService); LibraryStore liked/disliked; VibeBook families -> `VibeBook.replay()` -> Snapshot(seedWeight, vibes, states, songSkips). Snapshot feeds: QueueEngine.upNext/steer (score = TasteModel.score + VibeBook.adjust), PlaybackService autoplay (shapeBatch: tasting slots, retired dropped), MusicRepository.radioShelf (cold start -> SeedCatalogue.shelf; later radio blended with seed picks by seedWeight), HomeScreen picks gate, RecommendedScreen (via radioShelf), MoodScreen filter, TasteModel.Taste.now (songSkips), PlayerScreen DislikeButton.
Privacy: all on-device; only new network = 32 `next` calls (same endpoint as autoplay); no sign-in.

## 2. Seed pipeline
### 2.1 Ids (Kotlin constant `SeedCatalogue.IDS`, this order; source `Obsidian/07-Plans/seed-video-ids.txt`)
```
MfY9YO3u7GM Pd1yGW_g2T8 GG1_DsScm6U XsOPuQ9Z7Eo XO8wew38VM8 5oExKMYIE9U cL0KKSPjZf8 Fbv6-50S1lc
kWh6fgcreyw cl0a3i2wFcc n_FCrCQ6-bA DXCd7Moy3to xvT1jH8B9AM oafxkMv4xnc M5OCLifZK1w a-HEb1vJhQ0
zaFGQEIcetM zqGW6x_5N0k 1a5nyrMtRsk uTDMVdzIhqQ xljY-LImr3E rs5gAjNytAo Gtxkc-c9D8Y -Al-S1uishM
rrhiFrEcaqQ q8Vfrq-aVmo iShylfnfMWM LlI1IkgP6BQ VdyBtGaspss ktXd_-DaXMg K-Ts-NFR62o Dp6lbdoprZ0
```
### 2.2 Constants
TITLE="Curated for you" (Home replaces display with "Quick picks"); SUBTITLE="From the Honmoon starter set"; RADIO_KEEP=25; MAX_LENGTH_MS=600_000; RETRY_MS=6h; REFRESH_MS=30d; THROTTLE_MS=120_000; READY=8 resolved seeds; PARALLEL=4 (Semaphore).
### 2.3 Model (@Serializable)
```
data class Entry(val id: String, val song: Song? = null, val radio: List<Song> = emptyList(), val at: Long = 0, val failedAt: Long = 0)
data class Saved(val v: Int = 1, val entries: List<Entry> = emptyList())
```
File `filesDir/seed_catalogue.json` via `SavedFile(file,"SeedCatalogue")`, `Json{ignoreUnknownKeys=true}`. On read drop entries with `id !in IDS`; missing ids resolved later. If `v != 1` start empty.
### 2.4 Resolution
```
init(context): read file -> entries StateFlow; rebuild()   // rebuild = priors map + families
prefetch(): scope.launch { ensure() }   // own SupervisorJob + Dispatchers.IO
suspend ensure(maxWaitMs = Long.MAX_VALUE): job = running ?: scope.async{resolveDue()}; withTimeoutOrNull(maxWaitMs){job.await()}
resolveDue(): if now-lastTry < THROTTLE_MS return; lastTry=now
  due = IDS where e==null || (e.song==null && now-e.failedAt>=RETRY_MS) || (e.song!=null && now-e.at>=REFRESH_MS)
  due.map{ async{ gate.withPermit{ resolveOne(it) } } }.awaitAll(); save()
resolveOne(id): rows = try{ InnertubeParser.parseWatchQueue(Innertube.next(id), songsOnly = AppSettings.playback.value.songsOnly) }
   catch(CancellationException){throw} catch(Exception){log; return}  // offline: no failedAt
   publish(entryFrom(id, rows, now)); rebuild()
internal fun entryFrom(id, rows, now): Entry  // pure, unit-tested
  seed = rows.firstOrNull{it.videoId==id} ?: rows.firstOrNull() ?: return Entry(id, failedAt=now)
  radio = rows.filter{ it.videoId!=seed.videoId && it.videoId!=id && usable(it) }.let{ SongIdentity.distinct(it, listOf(seed)) }.take(RADIO_KEEP)
  return Entry(id, seed, radio, at=now)
internal fun usable(s) = isYouTubeId(s.videoId) && !Podcasts.isEpisode(s.videoId) && s.durationText.durationMillis().let{ it==0L || it<=MAX_LENGTH_MS }
```
Seed with no radio gets empty radio list.
### 2.5 Derived (rebuilt every publish)
- `prior(videoId)`: 1.0 for entry.id or entry.song.videoId; else `0.8 - 0.4*r/n` for radio position r (0-based) of n; max over entries; else 0.
- `families(): List<SeedFamily(id="seed:"+entry.id, label=song.title, ids={id,song.videoId}+radio ids, artists=artistKey of seed+radio)>` using `ListeningSession.artistKey`.
- `ready()` = count(song!=null) >= READY.
### 2.6 Picks and shelf
```
fun pick(n, turn, exclude, snap=VibeBook.state.value): List<Song>
  if n<=0 return empty
  fams = entries with song!=null whose snap state for "seed:"+id is null or SEED
         .shuffled(Random(turn)).sortedByDescending{ snap.vibes["seed:"+it.id]?.score ?: 0.0 }
  ExploreFeed.weave(fams.map{ listOf(it.song!!) + it.radio.take(8) })
    .filter{ id !in exclude && !LibraryStore.isDisliked(id) && !LibraryStore.hidden.value.hides(it) && id !in snap.unplayable }
    .distinctBy{videoId}.let{ContentFilter.songs(it)}.take(n)
fun shelf(turn): HomeShelf? = pick(20,turn,emptySet()).takeIf{it.size>=4}?.let{ HomeShelf(TITLE, it.map{ s-> ShelfItem(s.title,s.artist,s.thumbnailUrl,s.videoId,null,explicit=s.isExplicit==true)}, SUBTITLE) }
fun blend(seed, radio, total)  // pure
  n=min(seed.size,total); if n==0 return radio.take(total)
  slots={ floor(i*total/n) for i in 0 until n }; r = radio minus seed ids
  for k in 0 until total: take from seed if k in slots else r; if source empty use other; stop when both empty
```
Cold start: weave puts every family's seed song first -> first 20 picks = 20 curated songs rotated by `turn`.
### 2.7 Offline/failure
Offline first run: nothing to show (placeholder; Recommended shows "Finding picks for you…"); next Home load/pull retries (THROTTLE_MS). After one success cache works offline. Region-blocked/removed seed: empty answer -> failedAt, retry 6h. Playback permanent failure: `markUnplayable(id)` 30 days. Dedup via SongIdentity.distinct + distinctBy. Explicit kept; `hideExplicit` applies via ContentFilter. Podcasts and >10min excluded.

## 3. Data model
No Room. `vibe_book.json` (`VibeBook.Book`, @Serializable, v=1):
```
data class SkipMark(val at: Long, val id: String, val artist: String, val early: Boolean, val chosen: Boolean)  // max 2000, drop oldest
data class Family(val id: String, val label: String, val artists: List<String>, val createdAt: Long)          // user-born, max 150
data class Book(val v: Int = 1, val skips: List<SkipMark> = emptyList(), val families: List<Family> = emptyList(), val unplayable: Map<String, Long> = emptyMap())
```
Save like History: `MutableStateFlow<Book>`, `drop(1)`, dirty, `debounce(1_500)`, `SavedFile.write`, `flush()` from `Core.flush()`. Vibe states derived by replay (nothing to migrate/corrupt). Reset: ResetAll wipes filesDir -> seedWeight 1, `prefetch()` re-resolves next launch.

## 4. Algorithm
### 4.1 Events (replay, oldest first)
| Kind | Source | Weight w |
|---|---|---|
| T through | History record where `ListeningSession.outcome(listenedMs, len>0?)`==THROUGH | +1.0, +0.5 replay bonus if same song had T/A in previous 7d |
| A imported | History `fromAccount` or `listenedMs<=0` | +0.6 (counts as T for days/throughs) |
| P partial | History otherwise | +0.2 |
| S skip 8-30s | skip log early=false | -0.6, x0.5 if chosen |
| E early skip <8s | skip log early=true | -1.0, x0.5 if chosen |
| L like | `LibraryStore.liked` (`SongRef.likedAt`) | +2.0, only first 3 per vibe |
| D dislike | `LibraryStore.disliked` applied at end (no timestamp) | -2.5 each, max 3, not decayed |
`chosen` = `song.queueTier != AUTOPLAY && !song.smartShuffle`. Outcome events = T,A,P,S,E. Disliked id -> artist via index of History, skip log, catalogue songs; unknown id ignored.
### 4.2 Constants (VibeBook)
```
HALF_LIFE_MS=21d EARLY_MS=8000 REPLAY_WINDOW=7d DAYS_WINDOW=14d
SEED_HALF=100.0 SEED_FLOOR=0.05 SEED_BONUS=0.5 VIBE_W=0.15 TRUSTED_BONUS=0.05
PROMOTE_DAYS=3 PROMOTE_THR=5.0 PROMOTE_V=0.35 PROMOTE_MAX_SKIPRATE=0.4
FAST_LIKES=2 FAST_DAYS=2
RETIRE_N=4 RETIRE_V=-0.3 RETIRE_DISLIKES=2 RETIRE_EARLY_STREAK=3
DEMOTE_N=6 DEMOTE_V=-0.2 SEED_DEMOTE_V=-0.3
COOLDOWN=21d*2^(retires-1) max 84d; on wake S*=0.5
SKIPS_FOR_TASTE_MS=60d UNPLAYABLE_MS=30d
EPS_MIN=0.05 EPS_MAX=0.20 EPS_COLD=0.10 MAX_TASTING=3 FIRST_SLOT=2 MIN_GAP=4 MIN_BATCH=5
```
### 4.3 Vibes
Vibe = family: `seed:<id>` (one per resolved seed; fixed; member ids + radio artists); `a:<artistKey>` user-born (label artist display name; artists = that artist + first 15 radio artists; grows only while TRUSTED, up to 60); implicit `a:<artistKey>` for artist in no family (`a:#<videoId>` if artist empty).
```
vibeOf(videoId, artist): seedIndex[videoId]?.let{return it}
  a = artistKey(artist); cands = artistIndex[a]
  if cands nonEmpty -> best by (rank(state)*10 + V), rank SEED=TRUSTED=3, TASTING=2, NEW=1, RETIRED=0
  else "a:$a"
```
### 4.4 States
SEED (curated family, members get prior); NEW (no outcome events); TASTING (>=1 outcome, not trusted); TRUSTED (passed rules); RETIRED (blocked from autoplay/picks during cooldown).
Accumulators per vibe: S decayed score; thr decayed count T+A; skp decayed count S+E; days = epoch days with T/A; likes; dislikes; n outcome events since state entered; earlyStreak; retires; retiredUntil.
Derived: `V = tanh(S_eff/4)`, `S_eff = S + (-2.5)*min(dislikes,3)`; `skipRate = skp/(thr+skp)` (0 if 0/0); `days14 = |days in [t-14d,t]|`.
```
for e in events sorted by at:
  v = acc(vibeOf(e.id,e.artist))   // seed fams precreated SEED, others NEW
  decayTo(v,e.at)  // S,thr,skp *= 0.5^((e.at-v.lastAt)/HALF_LIFE_MS)
  wake(v,e.at)     // RETIRED && e.at>=retiredUntil -> state=(any events? TASTING: NEW); S*=0.5; n=0
  v.S += weight(e)
  T/A: thr+=1; days+=epochDay(e.at,zone); earlyStreak=0
  P: earlyStreak=0
  S: skp+=1
  E: skp+=1; earlyStreak+=1
  L: likes+=1
  if outcome: n+=1; if state==NEW: state=TASTING
  check(v,e.at)
after loop: apply dislikes; each v: decayTo(now); wake(now); repeat check(v,now) until stable (max 3 passes)
check(v,t):
  NEW/TASTING -> TRUSTED if (days14>=3 && thr>=5.0 && V>=0.35 && skipRate<=0.4) || (likes>=2 && days14>=2)
  NEW/TASTING -> RETIRED if (n>=4 && V<=-0.3) || dislikes>=2 || earlyStreak>=3   (retires+=1; retiredUntil=t+min(84d,21d*2^(retires-1)); n=0)
  TRUSTED -> TASTING if n>=6 && V<=-0.2 (n=0)
  SEED -> TASTING if n>=6 && V<=-0.3 (n=0; family loses prior)
```
One-off vs new vibe: single-day binge -> days14=1 -> stays TASTING (tasting cap). Sustained (>=3 days in 14, >=5 throughs, mostly not skipped) -> TRUSTED.
### 4.5 Seed prior + blend
`seedWeight α = max(0.05, 1/(1 + History.records.size/100))` -> 1.0 at install, 0.5 at 100 plays, 0.25 at 300, 0.05 from ~1900. Imported history counts.
```
adjust(song,p,snap=state.value): v=snap.vibeOf(song)
  prior = if v.state==SEED SeedCatalogue.prior(song.videoId) else 0.0
  bonus = TRUSTED +0.05, RETIRED -0.5, else 0
  return p + 0.5*α*prior + 0.15*V + bonus
```
EMPTY snapshot + empty catalogue -> returns p unchanged (tests, desktop).
### 4.6 Per-song stats
`snapshot.songSkips` = S+E events per song in last 60d; merged into `TasteModel.Taste.songSkips` so the existing -2.2 "skipped this song before" weight fires (today never, History has no <30s rows). Plays per day/week/month, repeats, time-of-day stay from History + ListenerProfile; `reason()` computes plays7d on demand.
### 4.7 Tasting slots (`shapeBatch`)
```
shapeBatch(batch, anchor: Song?, session, snap=state.value):
  if batch.size<2 return batch
  anchorVibe = anchor?.let{snap.vibeOf(it).id}
  anchorArtists = liveFamilyArtists(anchorVibe)   // read live Book (learnRadio ran just before)
  kept = batch minus (id in snap.unplayable) minus (vibe RETIRED && vibe.id != anchorVibe)
  untrusted(s)= v=snap.vibeOf(s); v.id!=anchorVibe && artistKey(s) !in anchorArtists && v.state in {NEW,TASTING}
  (taste,trusted)=kept.partition(untrusted)
  eps=clamp(0.5*session.discoveryShare(),0.05,0.20); if α>=0.8 eps=min(eps,0.10); if session.autoplaySkipStreak>=2 eps=0
  maxT=(eps==0 || kept.size<5)?0:min(3,max(1,floor(kept.size*eps)))
  if trusted.size<5 return kept   // never starve
  gap=max(4,round(1/eps)); out=trusted; for (i,s) in taste.take(maxT): out.add(min(out.size, 2+i*gap), s)
  return out  // extra tasting songs left out of this batch
```
Effect: default discoveryShare 0.3 -> eps 0.15 -> ~1 tasting per 7; never first two slots; surrounded by trusted; max 3 per batch.
### 4.8 `learnRadio(anchor, radio)`
```
v=snap.vibeOf(anchor); if v.id starts "seed:" return
fam = live families[v.id] ?: (if implicit) create Family(v.id, mainArtist(anchor.artist), [artistKey(anchor)], now)
if (created || v.state==TRUSTED) fam.artists=(fam.artists+radio.map(artistKey).filter(nonEmpty).take(15)).distinct().take(60)
if families.size>150 evict oldest-created family whose snapshot state is NEW
save
```
### 4.9 Reasons `reason(song): String?` (first match)
1 seed song: "From the Honmoon starter set"; 2 state SEED: "In the radio of “<label>” from the starter set"; 3 TRUSTED: "You keep coming back to <label>"; 4 NEW/TASTING: "Trying something new: <label>. Like or skip to teach Honmoon"; 5 else "Picked from what you play". If History has >=3 plays of song in last 7d append " · played N× this week". `isTasting(song)` = state NEW or TASTING.
### 4.10 Recompute
`VibeBook.init` combines History.records, LibraryStore.liked, LibraryStore.disliked, book, SeedCatalogue.entries; debounce 500ms; `withContext(Dispatchers.Default){replay(...)}` -> `_state`; `state: StateFlow<Snapshot>` starts `Snapshot.EMPTY`. Never replay on main thread.

## 5. Integration
### 5.1 Home + Recommended
`MusicRepository.radioShelf(engine)` (l383):
```
SeedCatalogue.prefetch(); turn = homeRefreshes.get()
if (recent.isEmpty()) { SeedCatalogue.ensure(maxWaitMs=4_000); return listOfNotNull(SeedCatalogue.shelf(launchShuffle+turn)) }
last = recent[turn % recent.size]
result = try{ Recommendations.after(last.toSong(), engine) } catch(CancellationException){throw} catch(Exception){ Result(emptyList(), engine) }
if (engine==YOUTUBE) VibeBook.learnRadio(last.toSong(), result.songs)
fresh = (existing filter)
shaped = VibeBook.shapeBatch(fresh, last.toSong(), ListeningSession.snapshot())
songs = existing (SPOTIFY: shaped.take(20); else unseen.shuffled + seen).take(20) // using shaped
if (engine != SPOTIFY): n = SeedCatalogue.ready()? max(1, round(20*VibeBook.state.value.seedWeight)) : 0
   songs = SeedCatalogue.blend(SeedCatalogue.pick(n, launchShuffle+turn, heard+songs ids), songs, 20)
then existing size check + HomeShelf("Because you played …")
```
`HomeScreen.kt`: `arrangeHomeShelves` pickIndex -> `listOf(SeedCatalogue.TITLE, HomeSeed.TITLE_PREFIX, "Because you played")`. After l382:
```
val pickShelf = freshPicks ?: feed.quickPicks
val showPicks = hasTaste || pickShelf?.items?.any { SeedCatalogue.prior(it.videoId ?: "") > 0 } == true
```
l402 `if (!hasTaste)` -> `if (!showPicks)`; l407 `if (hasTaste)` -> `if (showPicks)`; l430 `&& hasTaste` -> `&& showPicks`. Leave l384 (`feed.cards`, `hasTaste`) and NOSTALGIA untouched. Near `freshPicks`:
```
val seedReady = SeedCatalogue.entries.collectAsState().value.count{ it.song!=null } >= SeedCatalogue.READY
LaunchedEffect(seedReady){ if (seedReady && freshPicks==null) fresh.refresh(MusicRepository.refreshPicks()) }
```
RecommendedScreen unchanged.
### 5.2 Autoplay (PlaybackService.kt)
1. `ask()` (~l3701) inside each async after retry loop, before returning answer: `if (answer.isNotEmpty() && isYouTubeId(song.videoId)) com.opentune.data.reco.VibeBook.learnRadio(song, answer)`.
2. l3756 inside `withContext(Dispatchers.Default)`: `VibeBook.shapeBatch(QueueEngine.upNext(...), queue.lastOrNull{ it.queueTier != QueueTier.AUTOPLAY }, ListeningSession.snapshot())`.
3. `finishListen` before `listenRecord?.let{ History.updateListened(...) }` (l1840):
```
listenSong?.takeIf{ listenRecord==null && heard in 1_000 until ListeningSession.SKIP_MS && !Podcasts.isEpisode(it.videoId) && !com.opentune.data.audiobooks.Audiobooks.isChapter(it.videoId) }
  ?.let{ VibeBook.skipped(it, early = heard < VibeBook.EARLY_MS, chosen = it.queueTier != QueueTier.AUTOPLAY && !it.smartShuffle) }
```
(`listenRecord==null` = History did not record -> no double count.)
4. `recover` after `val permanent = ...` (l4066): `if (permanent) com.opentune.data.reco.VibeBook.markUnplayable(mediaId)`.
### 5.3 QueueEngine
l42 (`upNext`) and l126 (`steer`): replace `TasteModel.score(s, r, taste)` with `com.opentune.data.reco.VibeBook.adjust(s, TasteModel.score(s, r, taste))`.
### 5.4 TasteModel
Add `Taste` ctor param `skips: Map<String,Int> = emptyMap()`; end of init: `skips.forEach{ (id,n)-> songSkips.merge(id,n,Int::plus) }`; in `Taste.now(...)` pass `skips = VibeBook.state.value.songSkips`. FEATURES/weights unchanged.
### 5.5 Mood/gym
`MoodScreen.moodSongs` before sorting: `.filterNot{ LibraryStore.isDisliked(it.videoId) || com.opentune.data.reco.VibeBook.blocked(it) }` (`blocked` = vibe RETIRED or song unplayable). Keep the existing 3+ plays artist weighting.
### 5.6 Untouched
SmartShuffle, user playlists, albums, Liked, downloads never filtered. HomeSeed (followed artists) and Spotify engine path unchanged.

## 6. UI: Dislike button + reasons
In `PlayerScreen.kt` `RowScope.TitleRow` before `if (apple) StarButton…` (l2977):
```
if (!compact && !wrapTitle && onTap == null && !song.videoId.startsWith("local:")) { DislikeButton(song); Spacer(Modifier.width(8.dp)) }
```
Row: title, 10dp, Dislike(46dp), 8dp, Star/Heart(46dp), 10dp, More(46dp). Hidden in compact/wrapped headers. Not in Landscape/VideoFullScreen.
New `@Composable private fun DislikeButton(song: Song)` next to `StarButton`:
- Container as More button: `Modifier.size(46.dp)`, then `posterGlass(CircleShape)` when `playerGlassButtons()`, else `clip(CircleShape).background(if (apple) Color.White.copy(alpha=0.14f) else LocalContentColor.current.copy(alpha=PLAYER_BUTTON_TINT))`.
- State: `disliked = LibraryStore.disliked.collectAsState().value.contains(song.videoId)`.
- Icon not disliked: `AppIcons.ThumbDownOffAlt` 22dp tint LocalContentColor, desc "Dislike". Disliked: `AppIcons.ThumbUp` (filled) with `graphicsLayer{ rotationZ=180f }`, tint `Color(0xFFFF453A)`, desc "Remove dislike". No filled thumb-down drawable exists; compare on screen; if thumb faces wrong side add `scaleX=-1f`.
- Gestures: `combinedClickable(interactionSource=null, indication=FocusRing(CircleShape), onClickLabel=…, onLongClick=…, onClick=…)`; import `androidx.compose.foundation.combinedClickable` (used in BottomChrome.kt l1225). Tap: `haptics.pattern(Haptics.Pattern.OFF)`; `if (disliked) LibraryStore.undislike(song) else (LocalSongMenu.current?.dislike ?: LibraryStore::dislike)(song)` (read LocalSongMenu.current in composition). Dislike skips current song (existing skipDisliked) and rates down on YTM when signed in. Long-press: `com.opentune.data.Pills.done(com.opentune.data.reco.VibeBook.reason(song) ?: "You picked this one")`.
- Tasting dot (optional): when `song.queueTier==AUTOPLAY && !disliked && VibeBook.state.collectAsState().value.isTasting(song)`: `Box(Modifier.align(Alignment.TopEnd).padding(top=7.dp,end=7.dp).size(7.dp).clip(CircleShape).background(Color(0xFF64D2FF)))`.
`AppRoot.kt` l398-402: replace `Pills.done(...)` with `Pills.withAction(Tr.f("You won't hear \"{0}\" in autoplay again", s.title), "Undo"){ LibraryStore.undislike(s) }`.
`LibraryStore.kt` after `dislike`:
```
fun undislike(song: Song) {
  update { d -> d.copy(disliked = d.disliked - song.videoId) }
  if (AccountStore.signedIn.value && !song.videoId.startsWith("local:")) scope.launch {
    runCatching{ Innertube.rate(song.videoId, LikeStatus.INDIFFERENT) }.onFailure{ Log.w("LibraryStore","Couldn't clear the rating of ${song.videoId}", it) } }
}
```

## 7. Ordered build tasks (Sonnet)
Paths relative to `Opentune/`.
**Gradle A (unit tests, after task 6):** `cd /c/Users/rp094/OneDrive/Desktop/song/Opentune && JAVA_HOME="C:/Program Files/Eclipse Adoptium/jdk-21.0.13.10002-hotspot" ./gradlew :core:testDebugUnitTest --tests "com.opentune.data.reco.*" --tests "com.opentune.playback.QueueEngine*" -q` (if task missing: `./gradlew :core:tasks --all -q | grep -i unittest`).
**Gradle B (release, after task 12):** `cd /c/Users/rp094/OneDrive/Desktop/song/Opentune; JAVA_HOME="C:/Program Files/Eclipse Adoptium/jdk-21.0.13.10002-hotspot" ./gradlew :app:assembleRelease -q -PuniversalOnly=true -x checkTdlibLibraries -x lintVitalAnalyzeRelease -x lintVitalReportRelease -x lintVitalRelease`
Run each in background, one at a time; interrupted gradle = unknown state, rebuild.
1. New `core/src/main/java/com/opentune/data/reco/SeedCatalogue.kt`: constants 2.2, models 2.3, init/prefetch/ensure/resolveDue/resolveOne/entryFrom/usable, derived 2.5, pick/shelf/blend 2.6, `internal fun reset()`. Log via `com.opentune.data.DebugLog` tag "SeedCatalogue".
2. New `core/.../data/reco/VibeBook.kt`: models sec 3; constants 4.2; `enum State{SEED,NEW,TASTING,TRUSTED,RETIRED}`; `data class Vibe(id,label,state,score,days14,throughs,skipRate,retiredUntil)`; `class Snapshot(seedWeight,vibes,classifier,songSkips,unplayable)` with `vibeOf(song)`, `isTasting(song)`, `companion EMPTY`. Functions: init(context), flush(), skipped(song,early,chosen,now), learnRadio, markUnplayable(id) (expire 30d), adjust, shapeBatch, blocked(song), reason(song), `internal fun replay(records, skips, liked: List<SongRef>, disliked: Set<String>, seedFams, userFams, unplayable, now, zone=ZoneId.systemDefault()): Snapshot` (pure), `internal fun reset()`. Property initialisers hold only MutableStateFlow and Json (desktop/tests).
3. `core/.../data/library/LibraryStore.kt`: add `undislike`.
4. `core/.../data/reco/TasteModel.kt`: 5.4 changes; existing `TasteModelTest` must pass.
5. New tests `core/src/test/java/com/opentune/data/reco/SeedCatalogueTest.kt`, `VibeBookTest.kt` (sec 8).
6. `core/.../playback/QueueEngine.kt`: 5.3. Existing tests pass unchanged (EMPTY snapshot identity). **Run Gradle A.**
7. `core/.../data/Core.kt`: after `LibraryStore.init(app)` add `SeedCatalogue.init(app)`, `VibeBook.init(app)`, `if (phone) SeedCatalogue.prefetch()`; in `flush()` add `VibeBook.flush()`.
8. `PlaybackService.kt`: four hooks 5.2 (Grep `learnFromListen(`, `fun ask()`, `val permanent`; check imports of QueueTier/Podcasts).
9. `MusicRepository.kt`: 5.1 radioShelf.
10. `HomeScreen.kt`: 5.1 edits (pickIndex, showPicks x3, seed-ready LaunchedEffect). Don't touch l384/NOSTALGIA.
11. `MoodScreen.kt` filter (5.5); `AppRoot.kt` Undo pill (sec 6).
12. `PlayerScreen.kt`: DislikeButton + TitleRow insertion + combinedClickable import. **Run Gradle B.** Install `adb install -r app/build/outputs/apk/release/<apk>` (relative path; adb = `$LOCALAPPDATA/Android/Sdk/platform-tools/adb.exe`, `MSYS_NO_PATHCONV=1`); launch `adb shell am start -n com.opentune/.icon.Classic`.
13. Update Obsidian CURRENT-STATE.md and Known-Limitations.md (skips-on-stop risk, sec 9).
Tasks 1-6 one compile unit (Gradle A); 7-12 one Gradle B run.

## 8. Tests
### SeedCatalogueTest
- `entryFrom("A",[A,B,B',P(12:00)])`: seed A, radio [B] (B' removed by SongIdentity, P dropped).
- `entryFrom("A",[])`: song==null, failedAt==now.
- `entryFrom("A",[A2,C])`: seed A2, radio [C].
- `prior` entry A, radio [r0..r3]: A=1.0; r0=0.8; r2=0.8-0.4*2/4=0.6; unknown=0.
- `blend([s1,s2],[r1..r10],10)` = [s1,r1,r2,r3,r4,s2,r5,r6,r7,r8]; `blend([],R,20)` = R.take(20).
### VibeBookTest (zone UTC, DAY=86_400_000; plays `PlayRecord(id,id,artist,durationText="3:00",playedAt=t,listenedMs=175_000)`)
1. seedWeight: 0 recs 1.0; 100 -> 0.5; 300 -> 0.25; 10_000 -> 0.05.
2. adjust: p=0.6, α=0.5, seed song (prior 1, SEED, V=0) -> 0.85; non-seed p=0.9 NEW vibe V=0.5 -> 0.975; EMPTY snapshot -> p.
3. One-off binge: 10 T on day 0, now=day 0 -> TASTING (days14=1; V=0.987).
4. Sustained: 2 T each on day 0,2,5 (distinct ids), now=day5: thr=1.696+1.812+2=5.508>=5; days14=3; V>=0.98; skipRate 0 -> TRUSTED.
5. Retire: skips for artist Y autoplay day 0: E,E,S,E -> S=-3.6, V=tanh(-0.9)=-0.716, n=4 -> RETIRED, retiredUntil=day 21; at day 20 still RETIRED; at day 21 TASTING with S=-3.6*0.5^(21/21)*0.5=-0.9.
6. E,E,E -> RETIRED via streak (n=3).
7. Two disliked ids of artist Z (known from History) -> RETIRED.
8. Seed demotion: seed family 6 autoplay S skips -> S=-3.6, V=-0.716 -> TASTING; prior no longer applied in adjust.
9. Fast path: 2 likes + T on 2 days -> TRUSTED.
10. songSkips: 2 S marks for s within 60d -> 2; 61d old excluded. `TasteModel.Taste(emptyList(), emptySet(), skips=mapOf("s" to 2))` -> feature idx 4 = 1.0.
11. shapeBatch: [t1..t8 trusted,n1,n2 untrusted], discoveryShare 0.3 (eps .15), α .5: maxT=max(1,floor(10*.15))=1 -> [t1,t2,n1,t3..t8] (size 9, n2 dropped). autoplaySkipStreak=2 -> t1..t8. Only 3 trusted -> kept unchanged. RETIRED non-anchor vibe dropped; anchor vibe never capped.
12. learnRadio: implicit "a:x" creates family with x + up to 15 radio artists; seed anchor creates nothing; NEW family doesn't grow on 2nd call; TRUSTED grows up to 60.
### Emulator (uiautomator dump for coords; never blind-tap)
1. ASK USER before clearing data (`pm clear` / ResetAll wipes sign-ins).
2. Fresh online launch: within ~10s Home Quick picks/vinyls/Popular show curated songs; Recommended shows covers.
3. Pull refresh: different seed rotation.
4. Tap pick: plays, autoplay appended.
5. Long-press thumbs-down: pill "From the Honmoon starter set"/"In the radio of …".
6. Tap thumbs-down: song skips, "won't hear … Undo" pill; Undo, return to song: outline icon.
7. Apple layout + appleLook: glass circle matches star/More; title marquees; check default layout too.
8. Airplane mode + cleared data: no crash, no picks; network back + pull: picks appear.
9. ResetAll hold (ask first): restarts with seed picks.
10. `adb logcat -s SeedCatalogue VibeBook`: no exceptions.
11. Debug build only: `adb shell run-as com.opentune ls files` shows seed_catalogue.json, vibe_book.json.

## 9. Risks / open questions (defaults apply until user answers)
1. Dislike from player skips song and rates down on YTM when signed in (existing behaviour). Keep?
2. Big Spotify/YT import makes α small (5%) at once; OK or count only on-device plays?
3. Curated picks come before welcome's followed-artist seed (HomeSeed). OK?
4. Blending applies to YouTube and JioSaavn; Spotify engine order untouched. OK?
5. App uses YTM `RDAMVM<id>` radio, not YouTube `RD<id>` from the links (may differ); radios refetched every 30d. Freeze (`REFRESH_MS=Long.MAX_VALUE`)? Try exact `RD<id>` list?
6. Radio depth 25/seed (~800 songs). Change?
7. Known limit: stopping playback/closing app within 30s logs a skip (finishListen can't tell stop from skip).
8. Extra 46dp button shortens title in all player styles (marquee; unverified on small phones).

Not checked by planner: YTM radio vs YouTube radio equality; that player's song carries autoplay tag for the tasting dot; filled thumb look rotated 180°.

Critical files: PlaybackService.kt, MusicRepository.kt, QueueEngine.kt, HomeScreen.kt, PlayerScreen.kt.
