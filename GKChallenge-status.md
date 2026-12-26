# SMART GK CHALLENGE: stage 1 status

Repository: https://github.com/kedarnathrout2-ai/GKChallenge
App package: com.smartgk.challenge. Offline Android app (Kotlin, Jetpack Compose). No login, no ads, no paid service.

## What is built

- First launch: language choice (Odia, Hindi, English, Bengali, Telugu, Tamil). Language can be changed later in Settings.
- All screen text (menus, buttons, results, settings, About) is written in all six languages.
- Home: level, XP, virtual coins, streak, daily bonus (once per day), and the quiz modes.
- Quiz modes: Quick Quiz, Daily Challenge (same questions for the same date), Speed Round (8 seconds each), Endless (3 wrong ends it), Survival (3 wrong ends it), Practice (no timer), Topic Challenge (pick one of 16 categories), Mixed GK, Exam Prep (includes Expert questions), Weekly Championship (same set for the same week, kept on this phone only), Offline Quiz.
- Quiz rules: 4 options, answer locks after one tap, 10 points per correct answer, WIN or LOSE animation, progress bar, timer where the mode has one, 50-50 (once per quiz), Hint (real hint text, once per question), Extra Time (once per quiz, +10 seconds), Skip (counts as skipped, not wrong), duplicate tap guard.
- Difficulty rises through each quiz (easy, then medium, then hard). Expert questions only appear in Exam Prep.
- Results screen with confetti when at least half are right, personal best, XP and coins earned.
- Progress saved on the phone only: XP, levels, ranks, streak, best streak, badges, personal bests.
- Leaderboard: shows only this phone's own best scores. The global leaderboard needs internet and an online service, which is not on yet.
- Settings: language, theme (phone, light, dark), sound effects (short synthesised tones), reset progress with confirmation, About with honest limits, and a "Coming later" text card.
- Read aloud: uses the phone's text-to-speech voice. If the phone has no voice for English, the app says so.

## Question bank (honest counts)

- English questions: 400 (16 categories x 25 each).
- Difficulty: easy 112, medium 128, hard 96, expert 64.
- Translated questions (Hindi, Odia, Bengali, Telugu, Tamil): 0. Questions are shown in English with the note "Shown in English for now" in other languages.
- Files: app/src/main/assets/questions/en_part1.json and en_part2.json.
- Checks: every question has 4 different options, a correct answer from 0 to 3, a hint, and a known category. No question text is repeated.

## Deferred (not in stage 1, no buttons shown)

- Brain Battle (pass-and-play), Spin Wheel, Calendar, Missions, extra colour themes: not built in this stage.
- AI Quiz Master, AI explanations, AI-made questions: need an online service and some budget.
- Global online leaderboard, admin panel for questions, downloadable question packs, cloud backup: need an online service and some budget.
- Translated questions: planned for a later stage with native-speaker checks.

## Tested

- Unit tests (run in CI before the build):
  - Scoring: points, XP, coins, levels, ranks, streak rules, daily bonus, difficulty, daily and weekly seeds, expert filter, topic filter.
  - Quiz engine: correct and wrong answers, timeout, duplicate-answer guard, skip, next, 50-50, Hint, Extra Time, wrong-answer limit, summary counts.
  - Question files: valid format, 4 different options, correct index range, no repeated question text, 25 or more per category.
- CI build: the debug APK builds on GitHub's machines (see the release page).

## Not tested

- Not run on a real phone or an emulator.
- Read-aloud voices depend on each phone. Not checked for Hindi, Odia, Bengali, Telugu or Tamil.
- Translations of screen text are written but not yet checked by a native speaker.
- Question facts were checked by the author, not by an outside reviewer.

## Notes

- The debug APK is signed with the stable debug key that is in the repository (app/debug.keystore). It is a test build, not a Play Store build.
- Version code comes from the CI run number.
