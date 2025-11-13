# Memory Bank - KMP Photo Gallery Project

This directory contains the living documentation and memory for the KMP Photo Gallery application project.

## Purpose

The memory bank serves as persistent context storage across conversation boundaries, enabling:
- Continuity across multiple development sessions
- Quick project orientation for new sessions
- Historical decision tracking
- Pattern and lesson capture

## File Structure

### Core Files

- **`projectbrief.md`** - Complete project specification, requirements, and operating principles
- **`progress.md`** - Current status, completed tasks, next steps, and phase tracking
- **`decisions.md`** - Architecture and technology decisions with rationale
- **`architecture.md`** - Detailed architecture documentation and patterns
- **`gotchas.md`** - Lessons learned, pitfalls, and non-obvious behaviors
- **`research-notes.md`** - Research findings and technology evaluations

### Usage Guidelines

#### Starting a New Session
1. Read `progress.md` to understand current status
2. Review `decisions.md` for key architectural choices
3. Check `gotchas.md` for known issues
4. Continue from "Next Steps" in progress.md

#### During Development
- Update `progress.md` after completing significant milestones
- Document decisions in `decisions.md` as they are made
- Add findings to `research-notes.md` during research phases
- Capture lessons in `gotchas.md` when discovering issues
- Update `architecture.md` as patterns emerge

#### Before Context Switch (>60% usage)
- Update all relevant files with current status
- Ensure `progress.md` reflects latest state
- Document any in-progress work
- Note blockers or open questions

## Update Frequency

- **`progress.md`**: After each completed task or significant milestone
- **`decisions.md`**: When making any architectural or technology choice
- **`architecture.md`**: When patterns are established or modified
- **`gotchas.md`**: Immediately when discovering a lesson or pitfall
- **`research-notes.md`**: During and after research activities

## Critical Principles

From the project brief, remember:

1. **Code Truth**: Trust actual code over documentation
2. **Critical Thinking**: Challenge assumptions, question decisions
3. **Context Management**: Monitor usage, switch conversations at >60%
4. **Memory Management**: Update memory bank frequently
5. **TDD Protocol**: Write tests first, commit, get approval, implement

## Current Project Status

**Phase**: Phase 6 - AI Features 🧠 **IN PROGRESS**  
**Last Updated**: November 12, 2025 (AI Image Tagging - Implementation Starting!)  
**Progress**: TASK008 active - 0/19 subtasks complete (0%)

**Build Status**: ✅ Android assembleDebug successful  
**Test Status**: ✅ All 278 tests passing (Phases 1-5 complete)  

### What's Working
- ✅ Photo viewing (grid, list, detail with zoom/pan)
- ✅ Albums and collections (create, manage, organize)
- ✅ Search and filtering (FTS5, metadata, tags, date ranges)
- ✅ Tagging system (create, assign, search by tags)
- ✅ Photo editing (crop, rotate, adjust, filters, save/export)
- ✅ Automatic photo indexing with incremental loading
- ✅ Background geolocation updates with progress tracking
- ✅ Automatic photo refresh when library changes
- ✅ GPS location display with interactive maps
- ✅ All 278 tests passing (Phases 1-5 complete)

### What's In Progress (RIGHT NOW!)
- 🚧 **AI-Driven Image Tagging** (TASK008)
  - Research complete: ML Kit (Android) + Vision Framework (iOS)
  - Automatic background tagging approach approved
  - 19 subtasks planned, ready to implement
  - Following proven GeolocationWorker pattern
  - Estimated: 4-5 days

### What's Next After AI Tagging
- **Phase 7**: Sharing features (individual photos, albums, platform share sheets)
- **Phase 8**: Polish & optimization (performance, memory, UI refinement)
- **Future**: Cloud backup, video support, advanced editing
  - Repository pagination & sorting (6 tests)
  - PhotoGalleryViewModel (15 tests)
  - PhotoGridScreen with LazyVerticalGrid
  - Configurable columns (2-5)
  - Pull-to-refresh
  - Sort menu UI
- ✅ Phase 2.4: List View Implementation
  - ViewMode enum with preferences (4 tests)
  - PhotoListItem composable
  - PhotoListScreen with LazyColumn
  - View toggle button
- ✅ Phase 2.5: Detail View with Zoom and Pan
  - PhotoDetailViewModel
  - PhotoDetailScreen with full-screen display
  - Zoom gesture (1x-5x scale)
  - Pan gesture with bounds
  - Navigation integration

**Next Action**: 🎉 Phase 2 Core Features Complete! Consider Phase 3 (Albums) or test with real data

---

## Quick Reference

### Pre-Implementation Protocol Steps
1. **Research**: Web search for best practices (8 topics)
2. **Analyze**: Read existing codebase (if any)
3. **Plan**: Create detailed implementation plan
4. **Estimate**: Provide token budget and timeline
5. **Present**: Get user approval before coding

### TDD Workflow
1. Write failing tests
2. Commit: `test: [feature] failing tests`
3. Get approval
4. Implement code
5. Commit: `feat: [feature] implementation`

### Technology Stack (Decided ✅)
- **Database**: SQLDelight 2.0.2 (type-safe SQL, excellent KMP support)
- **DI Framework**: Koin 3.5.6 (KMP-first, Compose integration)
- **Image Loading**: Coil 3.0.0-rc01 (production-ready KMP support)
- **Navigation**: Voyager 1.0.0 (KMP-native navigation)
- **Image Editing**: Platform-specific (native performance)
- **EXIF**: Platform-specific (ExifInterface on Android, ImageIO on iOS)

---

*This memory bank grows with the project. Keep it updated and trust it as your source of truth.*
