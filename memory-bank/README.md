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

**Phase**: Phase 1 - Foundation & Setup ✅ **COMPLETED**  
**Last Updated**: November 8, 2025 (Late Evening)  
**Progress**: 6/6 tasks complete (100%)

**Build Status**: ✅ Android assembleDebug successful  
**Test Status**: ✅ All 35 tests passing (23 database + 8 DI + 4 navigation)  
**Token Usage**: ~75.5K / 1M (7.5%)

### Completed This Session
- ✅ KMP project structure created
- ✅ All dependencies integrated and verified
- ✅ Database schema with TDD (23 tests)
- ✅ DI modules with TDD (8 tests)
- ✅ Platform abstractions (Android + iOS)
- ✅ Basic navigation with TDD (4 tests)

**Next Action**: 🚀 Begin Phase 2 - Core Viewing Features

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
