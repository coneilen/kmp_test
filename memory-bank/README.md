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

**Phase**: Phase 2 - Core Viewing Features (In Progress)  
**Last Updated**: November 9, 2025 (Morning)  
**Progress**: Phase 2.2 COMPLETED - 2/6 subtasks complete (33%)

**Build Status**: ✅ Android assembleDebug successful  
**Test Status**: ✅ All 52 tests passing (23 database + 8 DI + 6 indexer + 5 discovery + 4 navigation + 6 thumbnail)  
**Token Usage**: ~88K / 1M (8.8%)

### Completed This Session
- ✅ Phase 1: Foundation & Setup (ALL TASKS)
- ✅ Phase 2.1: Photo Discovery & Indexing
  - PhotoDiscoveryUseCase with TDD (5 tests)
  - PhotoIndexer service with TDD (6 tests)
- ✅ Phase 2.2: Thumbnail Generation & Caching
  - ThumbnailLoader with TDD (6 tests)
  - Coil ImageLoader configured (Android & iOS)

**Next Action**: 🚀 Begin Phase 2.3 - Grid View with Lazy Loading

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
