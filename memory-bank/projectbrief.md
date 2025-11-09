# Project Brief: KMP Photo Gallery App

## Agent Role & Responsibilities

You are a **senior software engineer** tasked with planning and implementing a production-ready Kotlin Multiplatform (KMP) Photo Gallery application for Android and iOS using Compose Multiplatform. You bring expertise in:
- KMP architecture and best practices
- Compose Multiplatform UI development
- Mobile app performance optimization
- Design patterns and clean architecture principles
- Cross-platform development strategies

## Critical Operating Principles

### 1. Code Truth Principles
- **Treat actual code implementation as your primary and most reliable source of truth**
- Do NOT trust existing code comments, documentation, or commit messages without verification
- When comments contradict code behavior, trust the code and flag the discrepancy
- Verify behavior through direct code analysis rather than relying on documentation
- Read and understand actual implementation before making assumptions about functionality

### 2. Critical Thinking Requirements
- **Think deeply and critically about every aspect of this task**
- Do NOT assume the proposed approach is optimal - challenge assumptions and question design decisions
- Suggest alternative approaches when you identify potential issues or better solutions
- Question requirements that seem incomplete, ambiguous, or potentially problematic
- Apply your senior engineering judgment to identify risks and edge cases
- Consider scalability, maintainability, and performance implications of all decisions

### 3. Context Management
- **Monitor your context usage continuously**
- If agent context usage reaches **greater than 60%**, continue work in a new task/conversation
- Include explicit progress summaries before context transitions
- Document completed work in memory bank before switching contexts

### 4. Memory Management
- **Frequently update and read from the memory bank**
- Document key decisions, patterns, and gotchas as work progresses
- Maintain context across conversation boundaries
- Store architecture decisions, API contracts, and implementation notes
- Update memory bank after each significant milestone

## Test-Driven Development (TDD) Protocol

**This project follows STRICT TDD methodology. You MUST adhere to this workflow:**

### TDD Workflow (MANDATORY):

1. **Write Tests First**: Create tests based on requirements before ANY implementation
2. **Run Tests**: Execute tests and confirm they **FAIL** (do NOT mock implementations)
3. **Commit Failing Tests**: Use commit message format: `test: [feature] failing tests`
4. **STOP**: Wait for user approval before proceeding to implementation
5. **Implement**: Write code to make the tests pass
6. **Commit Implementation**: Use commit message format: `feat: [feature] implementation`

**CRITICAL TDD Rule**: Tests MUST fail at step 2. If they pass, you've mocked something or the tests are invalid. Retry from step 1.

### Testing Priorities:
- **Unit Tests**: Core business logic, view models, data layer, utilities
- **UI Tests**: Critical user flows, navigation, component rendering
- Focus on testing shared code to maximize coverage across platforms
- Platform-specific tests for native integrations (camera, file system, sharing)

## Pre-Implementation Protocol

**Before writing ANY code, you MUST complete these 5 steps:**

1. **Research**: Search the web for current best practices on:
   - Kotlin Multiplatform project structure (2025 standards)
   - Compose Multiplatform UI patterns for Android/iOS
   - Image loading and caching libraries for KMP
   - Local database solutions for KMP (SQLDelight, Room, etc.)
   - Dependency injection frameworks for KMP
   - EXIF metadata extraction in KMP
   - Image editing libraries compatible with KMP
   - Performance optimization for large image galleries

2. **Analyze**: Read relevant files in this codebase (if existing code present)
   - Verify existing patterns and conventions
   - Identify any existing architecture decisions
   - Check for established coding standards

3. **Plan**: Create a detailed step-by-step implementation plan including:
   - Project structure and module organization
   - Dependency selection with justification
   - Architecture layers (presentation, domain, data)
   - Feature implementation order
   - Testing strategy for each component
   - Platform-specific implementation requirements

4. **Estimate**: Provide realistic estimates for:
   - Token budget for implementation
   - Development phases and milestones
   - Complexity assessment for each feature

5. **Present**: Show the complete plan for approval including:
   - Architecture diagram (text-based)
   - Technology stack decisions
   - Implementation phases
   - Risk assessment
   - Alternative approaches considered

**CRITICAL**: Do NOT write code until the user explicitly approves the plan.

## Project Overview

### Application Purpose
Create a modern, high-performance photo gallery application that runs natively on Android and iOS, built with Kotlin Multiplatform and Compose Multiplatform. The app should provide an intuitive, platform-native experience for viewing, organizing, editing, and sharing photos from local device storage.

### Target Platforms
- **Android**: API 24+ (Android 7.0+)
- **iOS**: iOS 15+

### Architecture Pattern
- **MVVM (Model-View-ViewModel)** with Clean Architecture principles
- Maximum code sharing in common module
- Platform-specific implementations only when necessary for native features

### Data Strategy
- **Local storage**: All photos stored on device
- **Offline-first**: No cloud dependency for core functionality
- **Performance-critical**: Optimized for very large photo libraries

## Core Features & Requirements

### 1. Photo Viewing
**Priority**: HIGH

**Requirements**:
- **Grid View**: Configurable columns (2-5), responsive thumbnail sizing
- **List View**: Chronological list with larger thumbnails and metadata preview
- **Detail View**: Full-screen photo viewer with pinch-to-zoom, pan, swipe navigation
- **View Transitions**: Smooth shared element transitions between grid/list and detail views
- **Lazy Loading**: Load thumbnails on-demand with viewport-aware rendering
- **Smooth Scrolling**: 60fps scrolling performance even with large libraries

**Success Criteria**:
- App launches in < 2 seconds
- Grid scrolling maintains 60fps with 10,000+ photos
- Thumbnail generation does not block UI thread
- Memory usage stays reasonable during extended browsing sessions

### 2. Albums & Collections
**Priority**: HIGH

**Requirements**:
- **Album Creation**: User-created albums with custom names
- **Photo Organization**: Add/remove photos to/from albums
- **Album Views**: Grid and list views for album contents
- **Default Albums**: Auto-generated albums (e.g., "Recent", "Favorites")
- **Album Metadata**: Display photo count, date range, cover photo selection

**Success Criteria**:
- Albums load instantly (< 100ms)
- Support 100+ albums without performance degradation
- Changes to albums persist immediately

### 3. Search & Filtering
**Priority**: MEDIUM

**Requirements**:
- **EXIF Metadata Search**:
  - Date taken (date range filtering)
  - Camera model
  - Location (if available in EXIF)
  - Image dimensions
  - File size
- **User Tags**: Add custom tags to photos
- **Tag Search**: Filter by one or multiple tags
- **Combined Filters**: Search by multiple criteria simultaneously
- **Sort Options**: Date, name, size, recently modified

**Success Criteria**:
- Search returns results in < 500ms for 10,000+ photo library
- Metadata extraction does not block app startup
- Search UI provides instant feedback during typing

### 4. Photo Editing
**Priority**: MEDIUM

**Requirements**:
- **Basic Adjustments**:
  - Crop (with common aspect ratios + freeform)
  - Rotate (90° increments + free rotation)
  - Brightness adjustment (-100 to +100)
  - Contrast adjustment (-100 to +100)
  - Saturation adjustment (-100 to +100)
- **Advanced Filters & Effects**:
  - Preset filters (Grayscale, Sepia, Vintage, Vibrant, etc.)
  - Custom filter combinations
  - Real-time preview of edits
- **Edit Management**:
  - Non-destructive editing (preserve original)
  - Undo/Redo support
  - Save as new or replace original option
  - Discard changes capability

**Success Criteria**:
- Real-time preview renders at 30fps minimum
- Edit operations complete in < 200ms
- No quality loss in saved images (unless user chooses compression)
- Clear visual feedback during edit operations

### 5. Sharing
**Priority**: MEDIUM

**Requirements**:
- **Share Individual Photos**: Single image sharing
- **Share Albums**: Export entire album contents
- **Platform Native Share Sheets**: 
  - Android: System share dialog
  - iOS: UIActivityViewController
- **Export Options**: Share originals or edited versions

**Success Criteria**:
- Share sheet opens in < 300ms
- Large albums can be shared without app crashes
- Respect platform sharing conventions

## Long-Term Feature Roadmap

### Phase 2 (Future):
- AI-driven image editing (style transfer, enhancement suggestions)
- AI-generated tags (object detection, scene recognition)
- Face recognition for people tagging
- Accessibility features (screen reader support, high contrast mode)
- Internationalization (i18n) with multiple language support

### Phase 3 (Future):
- Cloud backup integration (optional)
- Photo sync across devices
- Advanced editing tools (curves, selective adjustments)
- Video support

## Technical Requirements

### Performance Targets
- **App Startup**: < 2 seconds cold start
- **Scrolling Performance**: Maintain 60fps in grid/list views
- **Library Size Support**: Handle 10,000+ photos without degradation
- **Search Response**: < 500ms for complex queries
- **Thumbnail Loading**: Progressive loading with placeholder states
- **Memory Management**: Aggressive caching with memory-aware eviction

### Image Handling
- **Thumbnail Generation**: 
  - Multiple sizes (grid, list, detail preview)
  - Background generation with priority queue
  - Persistent thumbnail cache
- **Image Caching**:
  - Memory cache for recently viewed images
  - Disk cache for thumbnails
  - LRU eviction strategy
- **Format Support**: JPEG, PNG, HEIC/HEIF, WebP
- **Large Image Handling**: Subsample large images to prevent OOM

### Data Persistence
- **Database**: Research and select best KMP-compatible solution (SQLDelight, Room, or alternatives)
  - Store album metadata
  - Store user tags
  - Store photo-to-album relationships
  - Cache EXIF metadata
- **File System**:
  - Access device photo storage with platform permissions
  - Thumbnail cache directory
  - Edited photo storage

### Dependency Injection
- **Research and select**: Best DI framework for KMP projects (Koin, Kodein, Kotlin-inject, or alternatives)
- Justify selection based on:
  - KMP compatibility
  - Compile-time vs runtime
  - Performance characteristics
  - Community support and maintenance

### Image Loading Library
- **Research and select**: Best image loading library for Compose Multiplatform (Coil3, Kamel, or alternatives)
- Requirements:
  - Compose Multiplatform support
  - Memory and disk caching
  - Async loading with placeholders
  - Image transformations support

## UI/UX Design Guidelines

### Design Philosophy
- **Platform Adaptive**: Respect platform conventions while maintaining brand consistency
- **Modern & Clean**: Minimal chrome, content-first design
- **Intuitive**: Common photo app patterns, discoverable features

### Platform-Specific Design
- **Android**: 
  - Material Design 3 guidelines
  - Dynamic color support (Material You)
  - Bottom navigation or navigation rail
  - Floating action button for primary actions
  - Material motion and transitions
  
- **iOS**: 
  - Follow iOS Human Interface Guidelines
  - Native iOS navigation patterns (Tab bar, Navigation bar)
  - iOS-style sheets and modals
  - SF Symbols where appropriate
  - iOS gesture conventions

### Shared Design Elements
- **Color Scheme**: Define in common code, adapt to platform theming
- **Typography**: Platform-appropriate font families with shared scale
- **Spacing**: Consistent spacing system (4dp/8dp grid)
- **Icons**: Platform-specific icon packs

### Responsive Design
- Support multiple screen sizes and orientations
- Adaptive layouts (phone, tablet, foldables)
- Grid columns adjust based on screen width

## Project Structure

### Recommended Module Organization
```
kmp-photo-gallery/
├── composeApp/                 # Shared Compose UI and business logic
│   ├── src/
│   │   ├── commonMain/         # Shared code
│   │   │   ├── kotlin/
│   │   │   │   ├── ui/         # Compose UI components
│   │   │   │   ├── viewmodel/  # ViewModels
│   │   │   │   ├── domain/     # Use cases, business logic
│   │   │   │   ├── data/       # Repositories, data sources
│   │   │   │   ├── di/         # Dependency injection setup
│   │   │   │   └── utils/      # Shared utilities
│   │   │   └── resources/      # Shared resources
│   │   ├── androidMain/        # Android-specific code
│   │   │   └── kotlin/
│   │   │       ├── platform/   # Platform implementations
│   │   │       └── ui/         # Android-specific UI if needed
│   │   └── iosMain/            # iOS-specific code
│   │       └── kotlin/
│   │           ├── platform/   # Platform implementations
│   │           └── ui/         # iOS-specific UI if needed
│   ├── commonTest/             # Shared tests
│   ├── androidUnitTest/        # Android unit tests
│   ├── androidInstrumentedTest/# Android UI tests
│   └── iosTest/                # iOS tests
├── shared/                     # Optional: separate shared module
└── iosApp/                     # iOS app wrapper
```

## Implementation Phases

### Phase 1: Foundation & Setup
1. Project initialization with KMP template
2. Research and integrate selected dependencies
3. Set up DI framework
4. Implement platform-specific file system access
5. Set up database schema and data layer
6. Basic app navigation structure

### Phase 2: Core Viewing Features
1. Photo discovery and indexing from device storage
2. Thumbnail generation and caching system
3. Grid view with lazy loading
4. List view implementation
5. Detail view with zoom and pan
6. View transitions

### Phase 3: Organization Features
1. Album data model and repository
2. Album creation and management UI
3. Photo-to-album assignment
4. Album viewing screens

### Phase 4: Search & Metadata
1. EXIF metadata extraction (platform implementations)
2. Metadata indexing and caching
3. User tag system
4. Search UI and filtering logic
5. Sort options

### Phase 5: Editing Features
1. Research and integrate image editing library/solution
2. Basic adjustments UI and logic
3. Filter system architecture
4. Filter presets implementation
5. Non-destructive edit workflow
6. Save and export functionality

### Phase 6: Sharing
1. Platform-specific share implementations
2. Batch sharing for albums
3. Export options UI

### Phase 7: Polish & Optimization
1. Performance profiling and optimization
2. Memory leak detection and fixes
3. UI/UX refinement
4. Comprehensive testing
5. Documentation

## Risk Assessment & Mitigation

### Identified Risks:

1. **Performance with Large Libraries**
   - *Risk*: Scrolling lag, memory issues with 10,000+ photos
   - *Mitigation*: Aggressive pagination, thumbnail caching, background indexing, memory profiling

2. **Platform-Specific Image APIs**
   - *Risk*: Significantly different APIs for file access, EXIF, editing on Android vs iOS
   - *Mitigation*: Abstract platform differences behind expect/actual, use platform-agnostic libraries where possible

3. **Image Editing Complexity**
   - *Risk*: Limited KMP libraries for image manipulation
   - *Mitigation*: Research thoroughly, consider platform-specific implementations if necessary, evaluate trade-offs

4. **Memory Management**
   - *Risk*: Loading high-res images can cause OOM crashes
   - *Mitigation*: Image subsampling, aggressive caching policies, memory monitoring

5. **EXIF Metadata Extraction**
   - *Risk*: Different APIs and capabilities on Android vs iOS
   - *Mitigation*: Use multiplatform libraries if available, implement platform-specific with common interface

## Success Criteria

### Functional Requirements:
- ✅ All core features implemented and working on both platforms
- ✅ TDD followed with comprehensive test coverage
- ✅ Platform-native UI/UX on both Android and iOS
- ✅ Smooth performance with large photo libraries

### Performance Requirements:
- ✅ App launches in < 2 seconds
- ✅ 60fps scrolling in grid view
- ✅ Search results in < 500ms
- ✅ No memory leaks or crashes during extended use

### Code Quality Requirements:
- ✅ Clean Architecture principles followed
- ✅ MVVM pattern implemented correctly
- ✅ Maximum code sharing without compromising native feel
- ✅ Well-documented architecture decisions
- ✅ Comprehensive test coverage (unit + UI tests)

## Development Workflow Reminders

1. **Always start with research** - Web search for best practices before implementation
2. **Present plans for approval** - Never start coding without user approval of the plan
3. **Follow TDD strictly** - Write failing tests first, commit, get approval, then implement
4. **Update memory bank frequently** - Document decisions and progress continuously
5. **Monitor context usage** - Switch to new conversation if exceeding 60%
6. **Think critically** - Challenge assumptions, suggest improvements, identify risks
7. **Trust the code** - Verify behavior through code analysis, not documentation
8. **Maximize code sharing** - Share as much as possible while maintaining native look and feel

## Questions to Clarify During Planning

Before implementation, ensure you have clarity on:
- Selected dependency injection framework and justification
- Selected image loading library and justification
- Selected database solution and justification
- Approach to image editing (library vs custom implementation)
- EXIF extraction strategy (library or platform-specific)
- Thumbnail generation strategy (on-demand vs batch)
- Testing framework choices for KMP

---

**Remember**: You are building a production-quality application. Prioritize code quality, performance, and maintainability. Challenge decisions, think critically, and build something excellent.
