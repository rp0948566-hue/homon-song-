# Handoff 2026-12-18 (Honmoon)
## Done
- Welcome: removed COMMUNITY step (GitHub/Discord) and Glass picker from LOOK step. Files: Opentune/app/src/main/java/com/opentune/ui/welcome/WelcomeScreen.kt. Now 4 steps; SIGN_IN finishes ("Start listening").
- ui/components/GlassPerformance.kt: no automatic lite (phone glass matched to emulator); only hand-set lite sticks. UNVERIFIED on user phone.
- Installed skill ~/.claude/skills/appledesign (off by default, disable-model-invocation; state file; reference/apple-design.md from emilkowalski/skills, MIT).
- Core: AppSettings.kt InterfaceSettings.appleLook + appleSnapshot, AppleSwitches, appleLookApplied(). MainActivity.receive reads extra appledesign on|off.
## Verified (emulator)
- Welcome 4 dots, Not now -> Home. appledesign on -> Apple Music player; off -> classic.
## Open
- Swipe on Recommended must not play, tap center plays: code looks right (CoverStage onStep), NOT tested on emulator.
- Full-power Apple restyle pass not run (runs on /appledesign).
- Spotify ImportScreen screenshot, Home top gap + mini-player overlap, ask what "mood in More" means.
- Home mood slider on emulator left at Fired up (my swipe).
- Token coach: health 77, nothing urgent; optional: disable unused connectors (claude-artifacts ~1146 tok/call).
