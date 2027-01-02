# AGENTS.md — CONTAGIOUS

Compact agent guide for `idan-fun/CONTAGIOUS` (Android Kotlin + Jetpack Compose scientific literature feed). Keep this file terse (<120 lines) and update it whenever a PR changes architecture, invariants, or workflows.

## Cost-Saving Rules
- **Skip binaries & build artifacts**: Never inspect `docs/assets/banners/*.jpg` (200 files), `app/src/main/res/mipmap-*/*.png`, `*.ico`, `app/build/**`, or `.gradle/**` unless the task explicitly edits that asset.
- **Targeted reads only**: Several files exceed 1,000 lines (`docs/index.html`, `ContagiousFeedTest.kt`, `AuthorMetricsClient.kt`, `ConfigScreen.kt`, `FeedScreen.kt`, `ContagiousViewModel.kt`, `JournalLogoBadge.kt`, `InfectiousDiseasesConfig.kt`, `EuropePmcClient.kt`). Always locate symbols with `rg -n` and read narrow line ranges (`StartLine`/`EndLine`).
- **Don't touch auto-managed release fields**: Never bump `versionCode`/`versionName` in `app/build.gradle.kts` or release links in `docs/index.html` manually — `.github/workflows/build-apk-and-pages.yml` auto-bumps, builds, publishes GitHub Releases, and commits back to `main`.
- **Minimal-diff UI edits**: For small UI/layout tweaks, prefer the simplest Compose change (spacing, padding, `Row`/weights) over custom `Layout`s, and avoid exploratory reads of unrelated files.
- **Cold-cache / Maven `429` fast-path**: On a fresh VM (empty `~/.gradle/caches`) or at the first Maven Central `HTTP 429`, stop local Gradle immediately (don't probe mirrors) and verify via PR CI (`Android CI`).
- **Sync `main` first**: Always `git pull --ff-only origin main` before branching so CI's version-bump commits don't cause conflicts.

## Build, Test & CI
- **Fastest verify (unit tests)**: `./gradlew testDebugUnitTest --no-daemon` (add `--offline` when the Gradle cache is warm).
- **Full local verify**: `./gradlew testDebugUnitTest assembleDebug --no-daemon` (run `assembleDebug` once before opening a PR, not after every small edit).
- **PR CI (`.github/workflows/ci.yml`)**: Runs `./gradlew testDebugUnitTest lintDebug assembleDebug` on `app/**` changes. Watch for Android Lint rules (`MissingPermission` guards on notifications/jobs, `ProduceStateDoesNotAssignValue`).
- **Unit tests**: All 57 tests live in `app/src/test/java/com/contagious/app/ContagiousFeedTest.kt`. Use `runTest`, `sampleArticles.first().copy(...)`, and thread-safe collections (`CopyOnWriteArrayList`) inside `MockWebServer` dispatchers.
- **Pages + Release**: Pushing `app/**` to `main` triggers both `Build APK and Update Pages` and GitHub's `pages-build-deployment` (expected; Pages deploys from `main/docs`).

## Architecture Map (`app/src/main/java/com/contagious/app/`)
- `specialty/SpecialtyConfig.kt` & `InfectiousDiseasesConfig.kt` — **All domain-specific data**: 23 default + 34 optional journals, 10 ID categories, `TITLE_ABS:` scope query, `isScopedJournalArticleRelevant`, journal RSS feeds, copy, and banner URLs. Keep all code outside `specialty/` discipline-agnostic.
- `model/ContagiousModels.kt` — `Article`, `ScientificJournal`, `FeedConfig`, `ContagiousCatalog` (prioritized `matchJournal`, `searchOptionalJournals`), `FeedEngine` (`processFeed`, `findHighlightRanges`, WhatsApp `buildSavedArticlesShareText`, `selectNewWatchlistDigestMatches`).
- `data/EuropePmcClient.kt` — Progressive & batch Europe PMC search (chunks general journals by 6, intersects `generalMedicineScopeQuery AND categoryClause`, applies `isScopedJournalArticleRelevant` in `mapToArticle`), citing articles, and `fetchAuthorPapers` (ORCID → `AUTH:` name fallback).
- `data/AuthorMetricsClient.kt` — Two-wave concurrent abstract recovery (Wave 1: PubMed, Crossref, RSS, EPMC `fullTextXML`; Wave 2: Semantic Scholar, OpenAlex, PubMed `CommentOn`) + author stats (`fetchAuthorDetails` S2 → `fetchOpenAlexAuthorDetails` OpenAlex fallback).
- `data/PreferencesRepository.kt` & `ArticleFileStore.kt` — User preferences in DataStore; cached articles, saved articles, and per-article notes in atomic JSON files (`ArticleFileStore`).
- `data/CountryBannerLoader.kt` — Fetches & disk-caches (7d TTL) country banners from `docs/assets/banners/<cc>.jpg`.
- `data/AiPicksClient.kt` — Fetches & atomically disk-caches (6h TTL) the rolling 12-month AI Picks JSON (`SpecialtyConfig.aiPicksUrl`) with O(1) PMID→DOI matching (`AiPicksMatcher.resolvePick`).
- `data/WatchlistDigestService.kt` — Opt-in daily `JobScheduler` watchlist digest notifications.
- `ui/ContagiousViewModel.kt` — Single state holder (`computeFeedSnapshot`), author sheet (S2 → OpenAlex → EPMC merge; avoids caching all-null metrics after transient errors), citations sheet, AI Picks sheet/refresh, watchlist/notes.
- `ui/screens/FeedScreen.kt` — Framed banner + scroll scrim, IME-safe search (`BackHandler` disabled while keyboard visible), AI Picks filter bar, study-type/journal/topic quick filters.
- `ui/screens/SavedScreen.kt` — Saved articles, AI Picks filter bar/badges, inline personal notes, WhatsApp-formatted Share All.
- `ui/screens/ConfigScreen.kt` — Theme, AI Picks toggles/filter/refresh, watchlist + daily alerts, hide letters/editorials, type-ahead optional journal finder (`Add medical & life science journals`), clean `Done` button (no count).
- `ui/components/` — `ArticleCard.kt` (deliberate swipe threshold `>= 0.45f`, share, term highlights, tappable AI Pick pill), `AiPickBottomSheet.kt` (score, metadata chips, cap callout, rationale, caveat), `AuthorBottomSheet.kt` (renders verified `0` metrics via `!= null`), `CitationsBottomSheet.kt`, `JournalLogoBadge.kt` (bespoke masthead emblem per journal + `DEDICATED_EMBLEM_JOURNAL_IDS`), `CountryFlagColors.kt`, `FlagPersonIcon.kt`, `SortBar.kt` (`SortBar`, `AiPickFilterBar`).

## Key Invariants
1. **Adding journals**: Set `isDefaultPreset = false` for non-core medical/life-science titles and `isGeneralMedicine = true` for any non-ID-dedicated journal (so `TITLE_ABS:` + `isScopedJournalArticleRelevant` filters out non-ID papers & lab viral vectors). Every catalog journal MUST have a dedicated emblem in `JournalLogoBadge.kt` and its ID in `DEDICATED_EMBLEM_JOURNAL_IDS` (verified by unit test).
2. **`matchJournal` priority**: Exact ISSN/eISSN → exact normalized name across all journals → exact `shortCode` → multi-word longest-first substring → unique `mastheadSubtitle` (never let short titles like `Nature`/`Science`/`Cell` or shared subtitles hijack longer journal names).
3. **Empty journal selection**: Both `EuropePmcClient` and `FeedEngine.processFeed` treat empty `selectedJournalIds` as `defaultJournals` / `defaultJournalIds`.
4. **Country matching (`CountryFlagColors.detectCountryCode`)**: Two-pass matcher — explicit country/region before city/state — to prevent biomedical false positives (e.g., *New South Wales* → `AU`, *Beth Israel* → `US`). Add regression tests for any new rule.
5. **Banners & Icons**:
   - Country banners: `docs/assets/banners/<cc>.jpg`, lowercase ISO regex `^[a-z]{2}(-[a-z]{2,3})?$` (e.g., `us.jpg`, `gb-wls.jpg`), `1600×400` (4:1) JPEG, dark navy-teal `#0E2A33` left brand panel + cartoon scene on right (`contagious_top_banner.jpg` is `2048×512`).
   - Favicons (`docs/favicon.ico`, `docs/assets/favicon*.png`, `apple-touch-icon.png`, `contagious-logo.png`) and Android launcher icons (`ic_launcher_foreground.png`, `mipmap-*`, `colors.xml` `#0E2A33`): use the single bold green bacterium mascot close-up so it stays legible at 16×16 px.

## Git & PR Workflow
1. Branch from up-to-date `main`; keep commits focused.
2. Run local verification before pushing; push and open PR with `gh pr create --head <branch> --base main`.
3. **Auto-merge when confident**: When confident with the change, merge automatically without asking — run `gh pr checks <PR> --watch` (when CI applies) → `gh pr merge <PR> --squash --delete-branch` → `git checkout main && git pull --ff-only origin main`. Only pause for user approval if a change is risky, ambiguous, or needs design confirmation.
4. Review and update `AGENTS.md` in any PR that adds/moves files or changes build, CI, or domain invariants.
