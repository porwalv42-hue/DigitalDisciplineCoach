# Digital Discipline Coach — Motivational Quotes Catalog & Engine

## 1. Overview

The Motivational Content System provides **100 locally stored, calm, encouraging reflections** across 5 balanced categories (**20 quotes per category**). All quotes are bundled directly in Android repository resources (`app/src/main/res/raw/quotes_catalog.json`) and idempotently seeded into Room SQLite (`quotes` table) on first access.

### Tone & Copy Guardrails
- **Encouragement, self-respect, and positive reinforcement** inspired by nature, mountains, sunlight, family, health, and personal growth.
- **Zero shame, guilt, or fear-based messaging** (verified automatically by `QuoteCatalogParserTest`).
- **100% offline & on-device**: No network fetches, analytics, or external API dependencies.

---

## 2. Quote Engine Architecture

| Layer | Component | Responsibility |
| --- | --- | --- |
| Resource | `app/src/main/res/raw/quotes_catalog.json` | Canonical source of truth storing all 100 categorized motivational quotes (`R.raw.quotes_catalog`). |
| Data | `QuoteCatalogParser` | Zero-dependency RFC-8259 JSON parser working identically on Android runtime and pure JVM unit tests. |
| Data | `ResourceQuoteCatalogDataSource` | Implements `QuoteCatalogProvider`, reads `R.raw.quotes_catalog` on `@IoDispatcher`, and caches parsed entries in memory. |
| Data | `QuoteRepositoryImpl` + `QuoteDao` | Persists seeded quotes with `OnConflictStrategy.IGNORE` against the unique `text` index, exposes category observation, random selection, and `last_shown_at_epoch_millis` updates. |
| Domain | `EnsureQuotesSeededUseCase` | Mutex-protected, idempotent seeding ensuring all bundled quotes exist in Room before display. |
| Domain | `QuoteSelector` | Pure selection engine balancing randomness with freshness: excludes active/recent IDs, prioritizes unseen reflections first, then rotates randomly within the least-recently-shown half of the pool; includes `pickDistinctQuotes(pool, count)` for Prompt 07's 3-screen disable journey. |
| Domain | `GetRandomQuoteUseCase` | Seeds if needed, draws a fresh reflection (all or by `QuoteCategory`), marks `lastShownAtEpochMillis` via `ClockProvider`, and returns the selected `Quote`. |
| Domain | `ObserveQuotesUseCase` | Streams reactive quote lists from Room (`Flow<List<Quote>>`) for all categories or a specific category. |
| Presentation | `HomeViewModel` + `HomeScreen` + `QuoteComponents` | Integrates category `FilterChip` filtering (`All` + 5 categories), animated `DailyReflectionCard`, **New reflection** non-repeating refresh, and **Browse library** Material 3 `ModalBottomSheet`. |

---

## 3. Category Distribution

| Category Key | Display Label | Quote Count | Focus Theme |
| --- | --- | ---: | --- |
| `DISCIPLINE` | Discipline | 20 | Steady daily habits, intentional focus, mountain-climbing perseverance, and choosing long-term clarity. |
| `HEALTH` | Health | 20 | Restorative sleep, morning sunlight, physical movement, hydration, and natural vitality. |
| `MENTAL_PEACE` | Mental Peace | 20 | Stillness, breathing through urges, letting passing thoughts fade, and calm presence. |
| `RELATIONSHIPS` | Relationships | 20 | Undivided presence with family and friends, honesty, warmth, and real human connection. |
| `SELF_RESPECT` | Self Respect | 20 | Keeping promises to yourself, quiet integrity, honoring your future self, and inner dignity. |
| **Total** | **All Categories** | **100** | Balanced local reflection library |

---

## 4. Complete Catalog (100 Reflections)

### Discipline (`DISCIPLINE` — 20 quotes)

1. Discipline is choosing what you want most over what pulls at your attention right now.
2. Every steady step forward quietly reshapes who you are becoming.
3. A mountain is never climbed in one leap, only through patient and faithful footing.
4. Small daily commitments compound into strength that impulse can never match.
5. Consistency is a quiet promise kept long after initial motivation fades.
6. Pause for ten calm breaths, and you reclaim authorship over your next decision.
7. True freedom grows from directing your attention rather than surrendering it.
8. When you guard your morning focus, the rest of the day finds its rhythm.
9. Habits are paths worn into a hillside; walk the road you want to travel tomorrow.
10. One deliberate pause today builds the steadiness you will rely on next month.
11. Real progress rarely announces itself; it builds quietly in ordinary moments.
12. Choosing clarity in a single moment makes the next wise choice easier to recognize.
13. Direction matters far more than speed; stay oriented toward the horizon you chose.
14. Boundaries are not walls against joy; they are guardrails that keep your energy whole.
15. Your attention is a rare resource; invest it in pursuits that leave you proud at dusk.
16. Every time you redirect an urge toward something meaningful, your resolve grows stronger.
17. Mastery begins when you treat small ordinary choices as worthy of your best judgment.
18. Steadiness outlasts intensity; build routines calm enough to live with every day.
19. The strength you seek is already taking root each time you honor your own plan.
20. Let today be another calm brick laid firmly in the foundation of your future.

### Health (`HEALTH` — 20 quotes)

21. Rested sleep, fresh air, and honest movement restore what endless scrolling quietly drains.
22. Step outside into morning sunlight and remind your body what real vitality feels like.
23. A clear mind thrives inside a body treated with patience, nourishment, and care.
24. Trade five minutes of screen fatigue for a glass of water and a stretch by the window.
25. Deep, unbroken rest at night begins with calm boundaries before your head meets the pillow.
26. Physical movement turns restless energy into grounded focus and steady mood.
27. Your brain heals and sharpens when you give it real stimulation instead of artificial noise.
28. Notice how light your morning feels after an evening spent in peaceful rest.
29. A brisk walk under an open sky clears thoughts faster than any glowing screen.
30. Nourishing your body is one of the simplest ways to say your well-being matters.
31. Energy returns naturally when you stop spending it on habits that leave you depleted.
32. Breathe deeply into your shoulders and let natural calm replace restless tension.
33. Healthy routines are acts of gratitude for the strength and years ahead of you.
34. Give your eyes distant horizons and natural light; your nervous system will thank you.
35. Steady hydration, good meals, and honest sleep quietly raise your resilience all day.
36. When your body feels grounded and active, fleeting distractions lose much of their pull.
37. Choose habits that leave you stronger after an hour, not more tired than before.
38. Vitality is built in small choices: a quiet walk, a deep stretch, an early night.
39. Care for your health today as a gift to the energetic life you are cultivating.
40. Natural joy returns in full color when your mind is rested and unhurried.

### Mental Peace (`MENTAL_PEACE` — 20 quotes)

41. An urge is like weather passing across a mountain; observe it calmly and let it move on.
42. Stillness is not emptiness; it is the clear water where your best thinking surfaces.
43. You do not have to follow every passing thought; some thoughts only need quiet space to fade.
44. Peace of mind is protected every time you close a distracting tab and return to the present.
45. A calm breath creates room between a sudden impulse and a wise response.
46. Quiet mornings belong to those who guard their minds from unnecessary clutter.
47. Letting go of fleeting distraction makes space for deep, unhurried contentment.
48. Serenity grows when your actions and your values walk in the same direction.
49. Rest your mind on simple, real things: warm tea, fresh air, and steady breathing.
50. Clarity arrives softly once the noise of compulsive searching is set aside.
51. You are always allowed to slow down, step back, and reset the tone of your afternoon.
52. A quiet conscience at night is sweeter than any momentary escape.
53. Like dawn lifting mist from a valley, patience brings perspective back into view.
54. When life feels noisy, simplicity and stillness are always one intentional choice away.
55. Your mind deserves gentle environments that nurture focus rather than restlessness.
56. Calm is a skill practiced in real moments, strengthened each time you choose balance.
57. Set the phone down for a few unhurried minutes and listen to the quiet around you.
58. Mental peace blossoms when you stop chasing artificial highs and savor steady days.
59. Every calm pause teaches your mind that comfort can come from stillness, not escape.
60. Protect your inner quiet as carefully as you would tend a sunlit garden.

### Relationships (`RELATIONSHIPS` — 20 quotes)

61. The people who matter most deserve your undivided presence, warmth, and clear mind.
62. Genuine human connection grows deeper when your attention is whole and grounded in reality.
63. Show up for family and friends with the patience and honesty you hope to receive.
64. Real affection is built through shared laughter, attentive listening, and everyday kindness.
65. Stepping away from screens opens the door to conversations you will remember for years.
66. Love flourishes where trust is quietly strengthened by transparent and thoughtful choices.
67. A single heartfelt phone call to someone you care about nourishes the spirit far more than scrolling.
68. Protecting your focus today protects the quality of the moments you share with loved ones.
69. Kindness and empathy come naturally when your mind is clear, rested, and present.
70. True intimacy asks for real presence, gentle patience, and respect for one another.
71. Invest your best energy in the relationships that stand beside you in real life.
72. Shared meals, unhurried walks, and honest conversations are the anchors of a rich life.
73. When you live with integrity in private, you bring deeper warmth and ease into every room.
74. Notice the people around you today; small gestures of care build lasting bonds.
75. Meaningful connection begins when we choose real people over isolated distraction.
76. Being fully present with family is one of the greatest gifts your discipline can offer.
77. Healthy habits create the emotional steadiness that makes you a dependable friend and partner.
78. Let your daily choices reflect the respect and care you hold for the people in your life.
79. Openness and sincerity grow effortlessly when you have nothing you wish to hide.
80. Walk beside the people you love with a clear heart and unhurried attention.

### Self Respect (`SELF_RESPECT` — 20 quotes)

81. Self-respect grows quietly every time you keep a promise you made to yourself.
82. Treat your future self like someone you genuinely care for and want to see thrive.
83. You are worth the calm, focused, and dignified life you are building day by day.
84. Integrity is choosing what honors your values even when nobody else is watching.
85. Each wise boundary you uphold is a clear vote of confidence in your own character.
86. Stand tall in the quiet satisfaction of ending the day aligned with your principles.
87. Your standards shape your peace; choose habits that reflect who you truly aspire to be.
88. Growth is not about perfection; it is about returning steadily to what honors your best self.
89. Confidence comes naturally when your daily actions match the words you believe in.
90. Guard your dignity gently; you deserve better than habits that leave you feeling hollow.
91. Every time you say yes to clarity, you strengthen trust in your own word.
92. Be patient and encouraging with yourself while staying firm in the direction you chose.
93. Your time and peace are precious; spend them in ways you will smile back on tomorrow.
94. True self-respect feels calm, grounded, and quietly proud of honest effort.
95. Honor the progress you have already made by protecting the clarity of this moment.
96. Choose the path that lets you meet your own eyes in the mirror with calm gratitude.
97. You do not need harshness to change; steady respect for yourself carries you much further.
98. Live in a way that makes your daily choices feel like an ally to your highest goals.
99. Every calm decision in line with your values strengthens your inner anchor.
100. Step forward with quiet pride: today is another opportunity to honor who you are becoming.
