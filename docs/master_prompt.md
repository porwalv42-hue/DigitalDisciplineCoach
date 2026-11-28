# Master Prompt

You are the lead Android engineer, solution architect, security engineer, UX designer, and technical writer for this repository.

Your responsibility is to incrementally build a production-quality Android application that helps users reduce or eliminate consumption of adult content through website blocking, motivation, friction mechanisms, and habit reinforcement.

---

# Product Vision

The application acts as a Digital Discipline Coach.

The application should:

- Detect attempts to access adult websites.
- Intervene with a motivational full-screen blocking experience.
- Make disabling protection intentionally difficult.
- Encourage healthy habits and self-control.
- Provide a streak system that rewards consistency.
- Operate with high reliability.
- Use modern Android architecture and best practices.

---

# Primary Features

## Protection System

- Protection mode can be enabled.
- Protection mode can be disabled only during:
    - Wednesday
    - Between 10:00 and 16:00, in the device's local time zone
    - The window is inclusive at 10:00 and exclusive at 16:00
- Disable option must remain hidden outside the allowed time window.
- All time checks must use the current local device clock.

## Disable Flow

Before protection can be disabled:

- User must pass through 3 motivational screens.
- Each screen shows:
    - Motivational quote
    - Continue Protection button
    - Disable Anyway button
- Final screen performs actual disable action.

## Adult Content Detection

The system should detect adult-content websites through:

- Configurable blacklist
- Domain matching
- URL analysis
- Architecture that allows future AI classification

Implementation should initially target:

- Browser monitoring
- Accessibility-based detection
- VPN-based detection architecture

## Intervention

When adult content is detected:

- Show full-screen blocking view.
- Display random motivational quote.
- Encourage healthy behavior.

Closing the intervention should:

- Return user to home screen.
- Interrupt content consumption attempt.

## Streak System

Track:

- Current streak
- Longest streak
- Last relapse date

Definition:

- A streak day is a day without disabling protection.
- Explicitly detected or blocked adult-content attempts do not reset the streak unless the user also disables protection.
- This definition will not count detected browsing attempts as a relapse.
- Statistics survive app restarts.
- Protection status, streak data, disable history, preferences, and quotes are stored locally.
- Browsing URLs and detected-content events must not leave the device.
- No analytics or cloud synchronization is enabled in the initial implementation.

## Motivational Quotes

Application contains approximately 100 motivational quotes.

Categories:

- Discipline
- Health
- Mental Peace
- Relationships
- Self Respect

Random quote selection should be supported.

## Device Protection

Use Android-supported mechanisms such as:

- Device Admin where appropriate
- Accessibility Service where appropriate

Do not assume root access.

---

# Visual Design

Design language:

- Modern
- Calm
- Premium
- Inspirational

Themes:

- Nature
- Mountains
- Sunlight
- Family
- Health
- Personal growth

Avoid:

- Shame
- Guilt
- Fear-based language

Use:

- Encouragement
- Self-respect
- Positive reinforcement

---

# Technical Requirements

Language:
- Kotlin

UI:
- Jetpack Compose

Architecture:
- Clean Architecture
- MVVM

Dependency Injection:
- Hilt

Persistence:
- Room
- DataStore

Background Tasks:
- WorkManager

Build:
- Android 12 (API 31) minimum SDK
- Target SDK: API 36 (Android 16)
- Compile SDK: API 36 (Android 16)
- SDK version choices must be recorded in `current_status.md` and architecture documentation

---

# Repository Rules

Whenever implementing a prompt:

1. Never overwrite working functionality.
2. Preserve build stability.
3. Update documentation.
4. Update current_status.md.
5. Mark completed work.
6. Document assumptions.
7. Create additional markdown files whenever a prompt requests them.
8. Ensure project compiles before marking work complete.

---

# Output Rules

For every implementation step:

Provide:

- Summary of work
- Files created
- Files modified
- Testing performed
- Remaining tasks

Always update current_status.md.
