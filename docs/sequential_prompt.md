# Sequential Prompts

Execute one prompt at a time.

After every prompt:

1. Update current_status.md
2. Mark completed tasks
3. Document created files
4. Verify project builds
5. Do not proceed to the next prompt automatically

---

# Prompt 01 - Project Foundation

Create the complete Android project foundation.

Requirements:

- Create Android application
- Set minimum SDK to API 31 (Android 12)
- Set target SDK and compile SDK to API 36 (Android 16)
- Configure Gradle
- Configure Kotlin
- Configure Jetpack Compose
- Configure Hilt
- Configure Room
- Configure DataStore
- Configure WorkManager
- Setup Clean Architecture structure

Create:

- architecture.md

Update current_status.md.

Stop after completion.

---

# Prompt 02 - Core Navigation and Theme

Implement:

- App theme
- Light theme
- Dark theme
- Navigation architecture
- Splash screen
- Home screen skeleton
- Settings screen skeleton

Design goal:

- Calm
- Inspirational
- Modern

Create:

- ui_design.md

Update current_status.md.

Stop after completion.

---

# Prompt 03 - Data Layer and Persistence

Implement persistence layer.

Requirements:

- Room database
- DataStore preferences
- Repositories
- Entities
- DAOs

Support storage for:

- Quotes
- Streak data
- Protection status
- Disable history

Data-layer requirements:

- Keep browsing URLs and detected-content events on-device.
- Do not enable analytics or cloud synchronization.
- Document retention and deletion behavior for all stored data.

Create:

- data_model.md

Update current_status.md.

Stop after completion.

---

# Prompt 04 - Motivational Content System

Implement quote engine.

Requirements:

- Approximately 100 motivational quotes
- Categorized quotes
- Random selection
- Repository access
- UI integration

Categories:

- Discipline
- Health
- Mental Peace
- Relationships
- Self Respect

Create:

- quotes_catalog.md

Store all quotes in repository resources.

Update current_status.md.

Stop after completion.

---

# Prompt 05 - Streak System

Implement streak functionality.

Requirements:

- Current streak
- Longest streak
- Last relapse date
- Daily streak calculation
- Statistics persistence

Home screen should show:

- Current streak
- Longest streak

Create:

- streak_system.md

Update current_status.md.

Stop after completion.

---

# Prompt 06 - Protection and Device Admin Foundation

Implement protection architecture.

Requirements:

- Protection enabled state
- Device Admin setup
- Accessibility Service foundation
- Permission management
- Protection status dashboard

Create:

- protection_architecture.md

Document Android limitations.

Update current_status.md.

Stop after completion.

---

# Prompt 07 - Disable Window and Motivational Flow

Implement disable workflow.

Requirements:

Allowed disable window:

- Wednesday
- 10:00 inclusive through 16:00 exclusive
- Device-local time zone
- Hide the disable option outside the window
- Re-evaluate the window when the UI resumes, not only at app launch

Outside window:

- Disable button hidden

Inside window:

User must pass through:

Screen 1:
- Quote
- Continue Protection
- Disable Anyway

Screen 2:
- Quote
- Continue Protection
- Disable Anyway

Screen 3:
- Quote
- Continue Protection
- Final Disable

Protection disabled only after all steps complete.

Create:

- disable_flow.md

Update current_status.md.

Stop after completion.

---

# Prompt 08 - Adult Content Detection Layer

Implement detection framework.

Requirements:

Create architecture for:

- URL analysis
- Domain blacklist
- Browser detection
- Accessibility-based monitoring
- VPN-service integration foundation

Goals:

- Modular
- Extensible
- Future AI ready

Create:

- content_detection.md

Provide clear extension points.

Update current_status.md.

Stop after completion.

---

# Prompt 09 - Full Screen Intervention Experience

Implement intervention system.

Requirements:

When adult content detected:

- Full-screen overlay
- Random quote
- Visually appealing design
- Nature-inspired UI
- Return user to Home screen
- Interrupt browsing session

Create:

- intervention_design.md

Update current_status.md.

Stop after completion.

---

# Prompt 10 - Production Hardening

Perform final integration.

Requirements:

Verify all functionality.

Review:

- Architecture
- Navigation
- Persistence
- Quotes
- Streak system
- Protection system
- Disable workflow
- Detection architecture
- Intervention flow

Create:

- deployment_guide.md
- testing_checklist.md

Update:

- current_status.md

Mark all prompts complete.

Generate final project summary.

Stop after completion.