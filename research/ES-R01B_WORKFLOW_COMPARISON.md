# ES-R01B — Competitor workflow comparison (2026-12-11)

Desk research only; vendor claims not runtime verification. Unknown means not established by inspected sources, not absent.

| Product | Relevant evidence | Implication |
|---|---|---|
| [RPG Spark](https://rpgspark.app/faq) / [US App Store](https://apps.apple.com/us/app/rpg-spark-dice-generators/id6758527880) | Offline generic tools, custom sheets, four integrated systems, oracle and journals; JSON campaign backup/restore; free + $4.99 one-time Pro listed, no ads. | Direct competitor for toolbox and solo facilitation; backup is not evidence of executable authored campaign schema. |
| [Hearth](https://hearthdnd.org/welcome) | Free, offline after first load, no required account, optional AI and Google sync, direct phone linking, file backups; browser and Android. | Direct competitor for hybrid play; test network path, secrets and recovery; browser data clearing risk. |
| [ArcForge](https://play.google.com/store/apps/details?id=com.arcforge.app) | AI solo narrator, collaboration, custom systems, marketplace; free start, premium generation, offline-ready claim. | Exact offline AI behavior, premium price and package portability unverified. |
| [Foundry](https://foundryvtt.com/article/faq/) / [hosting](https://foundryvtt.com/article/hosting/) | Self-hosting, host need not be GM, offline after initial license activation in typical use. | Distinguish host role from GM role; setup complexity is a test target, not assumed flaw. |
| [Eremite](https://eremite.app/) | Oracle-based self-directed play, PDF/photo sheets, custom fields, whole campaign file and Markdown journal, free start and one-time unlock. | Preserve editable manual records and portable saves; oracle play differs from prewritten adventure execution. |
| [PUM Lite](https://play.google.com/store/apps/details?id=com.jeansenvaars.pum.lite) | Offline-first mobile oracle/storytelling, custom random tables. | Assess assisted improvisation as optional mode. |
| [Bert's Gamebook Creator](https://bertgames.com/games/gamebook-creator/) | Branching authored games, stats, inventory, portable .gamebook files, offline Android editor/player. | Direct competitor for scripted engine and portability. |
| [Stories Designer](https://play.google.com/store/apps/details?id=design.scottconger.stories) | Branching choices, conditions, inventory, portable complete story with media, optional BYO AI; offline author/read. | Strong overlap: do not claim unique offline AI-independent packages. |
| [AdventureWeaver](https://charliestormapps.com/adventureweaver/) | AI-generated branching stories stored and playable offline, according to vendor. | Direct overlap with generate-once/play-offline; verify mechanics and external AI template options. |
| [Passages](https://apps.apple.com/us/app/passages-interactive-fiction/id6838527055) | Twine formats, offline downloaded stories, HTML/ZIP/Twee imports and exports. | Existing formats deserve interoperability research; do not execute arbitrary imported HTML in trusted runtime. |

## Qualitative user signals
- [Mobile solo workflow](https://www.reddit.com/r/Solo_Roleplaying/comments/1ftj6l8): user assembled several apps for offline play; suggests fragmentation, not population prevalence.
- [Solo friction](https://www.reddit.com/r/Solo_Roleplaying/comments/1w7tgtn/): user describes rule lookup and journaling interrupting flow; offer authored playable mode without requiring improvisation.
- [In-person Foundry workflow](https://www.reddit.com/r/FoundryVTT/comments/1wnxf26/): new GM describes learning burden and wants phone sheets alongside GM-controlled tokens. Useful scenario, not representative survey.
- [Projected Foundry setup](https://www.reddit.com/r/FoundryVTT/comments/1rhse4s/anyone_using_foundry_vtt_for_inperson_sessions/): real-world reported use of laptop/HDMI projected screen and physical table.

## Workflow acceptance hypotheses (proposed, not tests executed)
A: fresh launch to roll D20 without account/campaign; target <=2 deliberate taps after home. B: create freeform character and edit inventory without rules automation. C: import prewritten campaign with no custom art, play in airplane mode, interrupt during choice/combat and resume without duplication. D: join two-device local session, own turns, hide GM-only state, disconnect/rejoin; no internet on supported LAN. E: projector public-only map and physical dice; manual roll entry optional. F: export generation contract, accept valid external AI output, reject broken references with actionable feedback, preserve prior saves. G: export/reimport complete data independently of service. Timing targets provisional.

## Decision implications
Offline alone is not differentiation. Toolbox+authored engine+local cooperative play+portable external generation contracts is a hypothesis, not a proven unique combination. Preserve distinct manual/assisted/scripted modes; don't require oracle improvisation or live AI. Avoid mandatory setup and cloud. Study existing formats and user workflows before architecture. No price, platform, feature implementation, or licensing decision made. Further research: independent hands-on comparison when available, broader feedback sampling, direct pricing verification where unknown; next ES-R02 tabletop fundamentals and ES-R04 solo systems.