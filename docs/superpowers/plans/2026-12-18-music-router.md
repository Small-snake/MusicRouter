# MusicRouter Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task.

**Goal:** Import a song with multiple verified links, find it offline and open a chosen provider.
**Architecture:** Shared Kotlin library, Compose UI and platform adapters. UI and Android AppFunctions use the same library and route planner.
**Tech Stack:** Kotlin Multiplatform, Compose, Room, SQLite, Coroutines, AndroidX AppFunctions.
**Spec:** docs/architecture.md

## Global Constraints
Android API 26+, AppFunctions 36+, build SDK 37. No keys or user data in source. Never infer playback from a launch.
## Review Focus
Spoofed domains, duplicate links, unavailable apps, ambiguous recordings, cold service invocation.
## Tasks
- [ ] Start with shared/src/commonTest/kotlin/music/RouterTest.kt. Exercise hostile URLs, repeated links and provider preference. Run gradle :shared:desktopTest.
- [ ] Implement Router.parse(text) and Router.choose(links, preferred, available) in shared/src/commonMain/kotlin/music/Router.kt. Preserve separate recordings with matching titles. Re-run tests.
- [ ] Add shared Library.kt and LibraryScreen.kt. Verify restart persistence, favorite toggle, filter, add and remove with separate records.
- [ ] Wire androidApp MainActivity, ACTION_SEND, and BaseMusicService. Assemble debug and inspect the generated index on API 36+. Test permission-free cold start and fallback for absent apps.
- [ ] Connect Desktop Main.kt and iOS MainViewController.kt. Validate JVM tests, Android build and Apple framework separately. Record release blockers.
