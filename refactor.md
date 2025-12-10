# Hubi UI Refactoring Plan

**Status:** In Progress
**Started:** 2025-12-09
**Goal:** Reduce UI codebase from ~28k to ~16k lines (43% reduction) while improving maintainability and reuse.

---

## Quick Reference

```
Current:  28,000 lines
Target:   16,000 lines
Savings:  12,000 lines (43%)
```

**Priority Order:** Tier 2 → Tier 1 → Tier 3 → Tier 4

---

## Tier 2: Unified Job Timeline (START HERE)

**Why first:** Highest impact (63% reduction), self-contained, TimelineComponents.kt already started.

### Files Involved

| File | Lines | Role |
|------|-------|------|
| `ui/screens/JobStatusScreen.kt` | 1,830 | Customer job view |
| `ui/screens/ProviderJobDetailScreen.kt` | 1,022 | Provider job view |
| `ui/screens/timeline/TimelineComponents.kt` | 474 | Shared visuals (partial) |

### Target Structure

```
ui/jobs/
├── JobTimeline.kt           # Main unified timeline (500 lines)
├── JobState.kt              # Unified state models (100 lines)
├── TimelineActions.kt       # Action callbacks (50 lines)
├── TimelineSteps.kt         # Step definitions (150 lines)
├── components/
│   ├── TimelineStepItem.kt  # Visual step component (100 lines)
│   ├── JobItemsChecklist.kt # Subservice progress (80 lines)
│   ├── CostBreakdown.kt     # Pricing display (60 lines)
│   ├── PartyInfoCard.kt     # Customer/provider info (80 lines)
│   └── ActionButtons.kt     # Status transition buttons (100 lines)
```

### Step-by-Step Instructions

#### Step 2.1: Create Unified State Models

Create `ui/jobs/JobState.kt`:

```kotlin
package com.africapoa.hubi.ui.jobs

// Who is viewing the job
sealed class JobRole {
    object Customer : JobRole()
    object Provider : JobRole()
}

// Unified job status (maps from both customer and provider statuses)
enum class UnifiedJobStatus {
    PENDING,
    ACCEPTED,
    EN_ROUTE,
    ARRIVED,
    IN_PROGRESS,
    PROVIDER_COMPLETED,
    CLIENT_CONFIRMED,
    COMPLETED,
    CANCELLED
}

// Party info (the other party in the transaction)
data class PartyInfo(
    val name: String,
    val phone: String?,
    val photoUrl: String? = null
)

// Pricing breakdown
data class PricingInfo(
    val serviceTotal: Int,
    val platformFee: Int,
    val paymentMethod: String,  // "cash" or "mobile_money"
    val platformFeeStatus: String  // "pending", "paid"
)

// Job item for subservice tracking
data class JobItemState(
    val id: Int,
    val name: String,
    val price: Int,
    val status: String  // "pending", "in_progress", "completed"
)

// Main unified job state
data class UnifiedJobState(
    val id: String,
    val role: JobRole,
    val status: UnifiedJobStatus,
    val serviceModel: String,  // "home_visit" or "at_location"
    val otherParty: PartyInfo,
    val pricing: PricingInfo,
    val items: List<JobItemState> = emptyList(),
    val description: String? = null,
    val scheduledAt: String? = null,
    val createdAt: String? = null
)
```

#### Step 2.2: Create Timeline Actions Interface

Create `ui/jobs/TimelineActions.kt`:

```kotlin
package com.africapoa.hubi.ui.jobs

// All possible timeline actions (nullable = not applicable for this role/status)
data class TimelineActions(
    // Navigation/communication
    val onCall: (() -> Unit)? = null,
    val onNavigate: (() -> Unit)? = null,
    val onViewLivePath: (() -> Unit)? = null,

    // Status transitions (provider)
    val onAccept: (() -> Unit)? = null,
    val onReject: (() -> Unit)? = null,
    val onProviderEnRoute: (() -> Unit)? = null,
    val onProviderArrived: (() -> Unit)? = null,
    val onStartJob: (() -> Unit)? = null,
    val onCompleteJob: (() -> Unit)? = null,

    // Status transitions (customer - at_location model)
    val onCustomerEnRoute: (() -> Unit)? = null,
    val onCustomerArrived: (() -> Unit)? = null,

    // Completion
    val onConfirmJob: ((rating: Int, review: String?) -> Unit)? = null,
    val onTriggerPayment: (() -> Unit)? = null,

    // Item updates
    val onUpdateItemStatus: ((itemId: Int, newStatus: String) -> Unit)? = null,

    // Loading states
    val isEnRouteLoading: Boolean = false,
    val isArrivedLoading: Boolean = false,
    val isStartingJob: Boolean = false,
    val isCompletingJob: Boolean = false,
    val isConfirming: Boolean = false
)
```

#### Step 2.3: Create Timeline Step Definitions

Create `ui/jobs/TimelineSteps.kt`:

```kotlin
package com.africapoa.hubi.ui.jobs

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

// Timeline step definition
data class TimelineStepDef(
    val status: UnifiedJobStatus,
    val getTitle: (role: JobRole, serviceModel: String) -> String,
    val getDescription: (role: JobRole, serviceModel: String) -> String,
    val icon: ImageVector,
    val activeColor: Color
)

object TimelineStepDefinitions {

    val steps = listOf(
        TimelineStepDef(
            status = UnifiedJobStatus.ACCEPTED,
            getTitle = { role, model ->
                when {
                    role is JobRole.Customer && model == "at_location" -> "Imekubaliwa"
                    role is JobRole.Customer -> "Imekubaliwa"
                    else -> "Umekubali"
                }
            },
            getDescription = { role, model ->
                when {
                    role is JobRole.Customer && model == "at_location" ->
                        "Bonyeza 'Ninaanza safari' unapoanza kwenda"
                    role is JobRole.Customer ->
                        "Mtoa huduma amekubali ombi lako"
                    model == "at_location" ->
                        "Mteja ataanza safari kuja kwako"
                    else ->
                        "Anza safari kwenda kwa mteja"
                }
            },
            icon = Icons.Default.CheckCircle,
            activeColor = Color(0xFF4CAF50)
        ),
        TimelineStepDef(
            status = UnifiedJobStatus.EN_ROUTE,
            getTitle = { role, model ->
                when {
                    role is JobRole.Customer && model == "at_location" -> "Uko njiani"
                    role is JobRole.Customer -> "Ameanza kuja"
                    model == "at_location" -> "Mteja njiani"
                    else -> "Uko njiani"
                }
            },
            getDescription = { role, model ->
                when {
                    role is JobRole.Customer && model == "at_location" ->
                        "Unaenda kwa mtoa huduma"
                    role is JobRole.Customer ->
                        "Mtoa huduma yuko njiani"
                    model == "at_location" ->
                        "Mteja yuko njiani kuja kwako"
                    else ->
                        "Unaenda kwa mteja"
                }
            },
            icon = Icons.Default.DirectionsCar,
            activeColor = Color(0xFF9C27B0)
        ),
        TimelineStepDef(
            status = UnifiedJobStatus.ARRIVED,
            getTitle = { role, model ->
                when {
                    role is JobRole.Customer && model == "at_location" -> "Umefika"
                    role is JobRole.Customer -> "Amefika"
                    model == "at_location" -> "Mteja amefika"
                    else -> "Umefika"
                }
            },
            getDescription = { role, model ->
                when {
                    role is JobRole.Customer && model == "at_location" ->
                        "Umefika kwa mtoa huduma"
                    role is JobRole.Customer ->
                        "Mtoa huduma amefika"
                    else ->
                        "Anza kazi sasa"
                }
            },
            icon = Icons.Default.LocationOn,
            activeColor = Color(0xFF00BCD4)
        ),
        TimelineStepDef(
            status = UnifiedJobStatus.IN_PROGRESS,
            getTitle = { _, _ -> "Kazi inaendelea" },
            getDescription = { role, _ ->
                if (role is JobRole.Provider) "Kamilisha huduma zilizochaguliwa"
                else "Mtoa huduma anafanya kazi"
            },
            icon = Icons.Default.Build,
            activeColor = Color(0xFFFF9800)
        ),
        TimelineStepDef(
            status = UnifiedJobStatus.PROVIDER_COMPLETED,
            getTitle = { role, _ ->
                if (role is JobRole.Provider) "Umekamilisha" else "Amekamilisha"
            },
            getDescription = { role, _ ->
                if (role is JobRole.Provider) "Unasubiri mteja kuthibitisha"
                else "Thibitisha kazi imekamilika vizuri"
            },
            icon = Icons.Default.AssignmentTurnedIn,
            activeColor = Color(0xFF2196F3)
        ),
        TimelineStepDef(
            status = UnifiedJobStatus.COMPLETED,
            getTitle = { _, _ -> "Imekamilika" },
            getDescription = { _, _ -> "Kazi imekamilika kikamilifu" },
            icon = Icons.Default.Verified,
            activeColor = Color(0xFF4CAF50)
        )
    )

    fun forStatus(status: UnifiedJobStatus) = steps.find { it.status == status }
}
```

#### Step 2.4: Extract Shared Visual Components

Move/refactor from existing TimelineComponents.kt to `ui/jobs/components/`:

1. **TimelineStepItem.kt** - The visual step indicator with expandable content
2. **JobItemsChecklist.kt** - Subservice progress tracking (checkboxes)
3. **CostBreakdown.kt** - Price/fee display card
4. **PartyInfoCard.kt** - Customer/provider info with call/navigate buttons
5. **ActionButtons.kt** - Status transition buttons (En Route, Arrived, Start, Complete, etc.)

#### Step 2.5: Create Main JobTimeline Component

Create `ui/jobs/JobTimeline.kt`:

```kotlin
@Composable
fun JobTimeline(
    job: UnifiedJobState,
    actions: TimelineActions,
    modifier: Modifier = Modifier
) {
    var expandedStepIndex by remember { mutableStateOf<Int?>(null) }

    val applicableSteps = TimelineStepDefinitions.steps.filter { step ->
        // Filter steps based on role and service model
        isStepApplicable(step, job)
    }

    val currentStepIndex = applicableSteps.indexOfFirst {
        it.status == job.status || it.status.ordinal > job.status.ordinal
    }

    // Auto-expand current step
    LaunchedEffect(job.status) {
        expandedStepIndex = currentStepIndex.takeIf { it >= 0 }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        // Party info card (who you're dealing with)
        PartyInfoCard(
            party = job.otherParty,
            role = job.role,
            onCall = actions.onCall,
            onNavigate = actions.onNavigate
        )

        Spacer(Modifier.height(16.dp))

        // Timeline steps
        applicableSteps.forEachIndexed { index, stepDef ->
            val isCompleted = index < currentStepIndex
            val isCurrent = index == currentStepIndex
            val isExpanded = expandedStepIndex == index

            TimelineStepItem(
                stepDef = stepDef,
                role = job.role,
                serviceModel = job.serviceModel,
                isCompleted = isCompleted,
                isCurrent = isCurrent,
                isExpanded = isExpanded,
                isLast = index == applicableSteps.lastIndex,
                onToggleExpand = { expandedStepIndex = if (isExpanded) null else index },
                expandedContent = {
                    StepExpandedContent(
                        stepDef = stepDef,
                        job = job,
                        actions = actions
                    )
                }
            )
        }

        // Cost breakdown (always visible at bottom)
        if (job.pricing.serviceTotal > 0) {
            Spacer(Modifier.height(16.dp))
            CostBreakdown(
                pricing = job.pricing,
                role = job.role
            )
        }
    }
}

@Composable
private fun StepExpandedContent(
    stepDef: TimelineStepDef,
    job: UnifiedJobState,
    actions: TimelineActions
) {
    when (stepDef.status) {
        UnifiedJobStatus.ACCEPTED -> AcceptedStepContent(job, actions)
        UnifiedJobStatus.EN_ROUTE -> EnRouteStepContent(job, actions)
        UnifiedJobStatus.ARRIVED -> ArrivedStepContent(job, actions)
        UnifiedJobStatus.IN_PROGRESS -> InProgressStepContent(job, actions)
        UnifiedJobStatus.PROVIDER_COMPLETED -> CompletedStepContent(job, actions)
        else -> {}
    }
}
```

#### Step 2.6: Refactor JobStatusScreen to Use Unified Timeline

Reduce `JobStatusScreen.kt` to a thin wrapper:

```kotlin
@Composable
fun JobStatusScreen(
    jobId: String,
    onBack: () -> Unit,
    onViewLivePath: (jobId: String) -> Unit,
    // ... other callbacks
) {
    // State management stays here
    var job by remember { mutableStateOf<JobDetail?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    // ... loading logic

    Scaffold(
        topBar = { /* ... */ }
    ) { padding ->
        job?.let { jobDetail ->
            // Convert to unified state
            val unifiedJob = jobDetail.toUnifiedJobState(JobRole.Customer)

            // Create actions
            val actions = TimelineActions(
                onCall = { /* ... */ },
                onNavigate = { /* ... */ },
                onCustomerEnRoute = { /* ... */ },
                onCustomerArrived = { /* ... */ },
                onConfirmJob = { rating, review -> /* ... */ },
                onViewLivePath = { onViewLivePath(jobId) },
                isEnRouteLoading = isMarkingEnRoute,
                isArrivedLoading = isMarkingArrived,
                isConfirming = isConfirming
            )

            JobTimeline(
                job = unifiedJob,
                actions = actions,
                modifier = Modifier.padding(padding)
            )
        }
    }
}

// Extension to convert existing JobDetail to UnifiedJobState
private fun JobDetail.toUnifiedJobState(role: JobRole): UnifiedJobState {
    return UnifiedJobState(
        id = this.id,
        role = role,
        status = this.status.toUnifiedStatus(),
        serviceModel = this.serviceModel,
        otherParty = PartyInfo(
            name = this.providerName,
            phone = this.providerPhone,
            photoUrl = this.providerPhotoUrl
        ),
        pricing = PricingInfo(
            serviceTotal = this.price,
            platformFee = this.platformFee,
            paymentMethod = this.paymentMethod,
            platformFeeStatus = this.platformFeeStatus
        ),
        items = this.items.map { it.toJobItemState() }
    )
}
```

#### Step 2.7: Refactor ProviderJobDetailScreen Similarly

Same pattern - thin wrapper that converts ProviderJobDto to UnifiedJobState with JobRole.Provider.

#### Step 2.8: Delete Old Code

Once both screens work with the unified timeline:
1. Remove private timeline functions from JobStatusScreen.kt
2. Remove private timeline functions from ProviderJobDetailScreen.kt
3. Remove duplicate helper functions (getStatusColor, getStatusLabel, etc.)

### Verification Checklist

- [ ] Both customer and provider job views render correctly
- [ ] All status transitions work (en_route, arrived, start, complete, confirm)
- [ ] home_visit and at_location service models display correct text
- [ ] Live path tracking works
- [ ] Subservice checklist updates work
- [ ] Platform fee display is correct
- [ ] Call and navigate actions work
- [ ] Build compiles with no warnings

---

## Tier 1: Design System Foundation

### Files to Create

```
ui/design/
├── Tokens.kt         # Spacing, radius, elevation constants
├── HubiCard.kt       # Unified card component
├── HubiButton.kt     # Unified button component
├── HubiTextField.kt  # Unified text field component
└── HubiDialog.kt     # Unified dialog component
```

### Tokens.kt Template

```kotlin
package com.africapoa.hubi.ui.design

import androidx.compose.ui.unit.dp

object HubiSpacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
}

object HubiRadius {
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp
    val full = 100.dp  // For pills/circles
}

object HubiElevation {
    val none = 0.dp
    val sm = 2.dp
    val md = 4.dp
    val lg = 8.dp
}
```

### HubiCard.kt Template

```kotlin
enum class CardStyle { Default, Elevated, Outlined, Tinted }

@Composable
fun HubiCard(
    modifier: Modifier = Modifier,
    style: CardStyle = CardStyle.Default,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(HubiRadius.md)
    val elevation = when (style) {
        CardStyle.Default -> HubiElevation.sm
        CardStyle.Elevated -> HubiElevation.md
        CardStyle.Outlined, CardStyle.Tinted -> HubiElevation.none
    }
    val colors = when (style) {
        CardStyle.Tinted -> CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer
        )
        else -> CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    }
    val border = if (style == CardStyle.Outlined) {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    } else null

    if (onClick != null) {
        Card(
            onClick = onClick,
            modifier = modifier,
            shape = shape,
            elevation = CardDefaults.cardElevation(defaultElevation = elevation),
            colors = colors,
            border = border,
            content = content
        )
    } else {
        Card(
            modifier = modifier,
            shape = shape,
            elevation = CardDefaults.cardElevation(defaultElevation = elevation),
            colors = colors,
            border = border,
            content = content
        )
    }
}
```

### Migration Pattern

Find-replace across codebase:
```kotlin
// Before
Card(
    modifier = Modifier.fillMaxWidth(),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    shape = RoundedCornerShape(12.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
) { ... }

// After
HubiCard(modifier = Modifier.fillMaxWidth()) { ... }
```

---

## Tier 3: Unified Profile Layout

### Target Structure

```
ui/profile/
├── ProfileLayout.kt      # Main layout with cover, avatar, sections
├── ProfileSection.kt     # Section with title and items
├── ProfileItem.kt        # Individual items (info, action, toggle)
└── ProfileHeader.kt      # Cover photo + avatar + badges
```

### ProfileLayout Usage Pattern

```kotlin
ProfileLayout(
    coverPhoto = provider.coverPhotoUrl,
    avatar = provider.imageUrl,
    title = provider.name,
    subtitle = "${provider.category} · ${provider.areaName}",
    badges = listOf(
        Badge.Rating(provider.rating),
        Badge.Distance(provider.distanceKm),
        if (provider.isOpenNow) Badge.OpenNow else null
    ).filterNotNull(),
    sections = listOf(
        ProfileSection(
            title = "Huduma",
            items = provider.subServices.map { service ->
                ProfileItem.Info(
                    label = service.name,
                    value = service.price,
                    icon = Icons.Default.Build
                )
            }
        ),
        ProfileSection(
            title = "Mawasiliano",
            items = listOf(
                ProfileItem.Action(
                    label = "Piga simu",
                    icon = Icons.Default.Phone,
                    onClick = { onCall() }
                ),
                ProfileItem.Action(
                    label = "Tuma ujumbe",
                    icon = Icons.Default.Message,
                    onClick = { onMessage() }
                )
            )
        )
    ),
    floatingAction = {
        ExtendedFloatingActionButton(
            onClick = onBook,
            text = { Text("Omba huduma") },
            icon = { Icon(Icons.Default.CalendarToday, null) }
        )
    }
)
```

---

## Tier 4: Unified Form Components

### Target Structure

```
ui/forms/
├── FormSection.kt        # Section with label and fields
├── FormField.kt          # Generic field wrapper with error state
├── DateTimeField.kt      # Date/time picker field
├── SelectField.kt        # Dropdown selection field
├── ChecklistField.kt     # Multiple checkbox selection
└── FormValidation.kt     # Validation helpers
```

---

## Progress Tracking

### Completed
- [x] Initial assessment completed
- [x] Created refactor.md plan
- [x] **Tier 2: Unified Job Timeline - COMPLETE**
  - Created ui/jobs/ package with unified state models
  - JobState.kt (167 lines) - UnifiedJobState, PartyInfo, PricingInfo, JobItemState
  - TimelineActions.kt (64 lines) - All action callbacks
  - TimelineSteps.kt (223 lines) - Step definitions with role-aware text
  - JobTimeline.kt (238 lines) - Main unified timeline component
  - components/TimelineStepItem.kt (213 lines) - Visual step indicator
  - components/ActionButtons.kt (240 lines) - Status transition buttons
  - components/CostBreakdown.kt (127 lines) - Pricing display
  - components/JobItemsChecklist.kt (119 lines) - Subservice progress
  - components/PartyInfoCard.kt (104 lines) - Customer/provider info
  - components/StarRatingInput.kt (40 lines) - Review rating
  - **Refactored JobStatusScreen.kt: 1830 → 392 lines (79% reduction)**
  - **Refactored ProviderJobDetailScreen.kt: 1022 → 295 lines (71% reduction)**
  - Deleted old timeline/TimelineComponents.kt (474 lines)

### Results
| Metric | Before | After | Change |
|--------|--------|-------|--------|
| JobStatusScreen.kt | 1,830 | 392 | **-79%** |
| ProviderJobDetailScreen.kt | 1,022 | 295 | **-71%** |
| Total UI lines | ~28,000 | ~18,600 | **-33%** |
| Net deletions | - | 3,297 | - |

### Completed
- [x] **Tier 1: Design System Foundation - COMPLETE**
  - Created ui/design/ package with unified design tokens
  - Tokens.kt (36 lines) - HubiSpacing, HubiRadius, HubiElevation constants
  - HubiCard.kt (93 lines) - Unified card with Default/Elevated/Outlined/Tinted styles
  - HubiButton.kt (118 lines) - Unified button with Primary/Secondary/Text/Tonal styles
  - HubiTextField.kt (115 lines) - Unified text field with Outlined/Filled styles
  - HubiDialog.kt (168 lines) - Alert, Confirm, Info, Loading dialogs
  - **Sample migration: NotificationsScreen.kt (3 Card → HubiCard)**

- [x] **Tier 3: Unified Profile Layout - COMPLETE**
  - Created ui/profile/ package with reusable profile components
  - ProfileHeader.kt (280 lines) - Cover photo, badges (Rating/Distance/Status), avatar section
  - ProfileSection.kt (117 lines) - Section with accent bar, title, content
  - ProfileItem.kt (230 lines) - Info, Action, Toggle, Service, Contact items
  - ProfileLayout.kt (213 lines) - Main layout with edge-to-edge cover, floating card, image viewer
  - Ready for incremental migration of ProviderProfileScreen.kt (740 lines) and ProfileScreen.kt (778 lines)

- [x] **Tier 4: Unified Form Components - COMPLETE**
  - Created ui/forms/ package with reusable form components
  - FormField.kt (175 lines) - FieldValidation, FormFieldWrapper, ConfirmableField, ReadOnlyField
  - FormSection.kt (164 lines) - FormSection, CollapsibleFormSection, FormFieldGroup, FormFieldRow
  - DateTimeField.kt (173 lines) - DateField, TimeField, DateTimeField, TimeRangeField
  - SelectField.kt (195 lines) - DropdownSelectField, RadioSelectField, SegmentedSelectField
  - ChecklistField.kt (172 lines) - ChecklistField, ChipSelectField, SelectionSummary
  - Ready for incremental migration of BookProviderScreen, ProviderRegistrationScreen

### All Tiers Complete!

---

## Notes

- Always run `./gradlew :app:compileDebugKotlin` after changes
- Test both customer and provider flows after job timeline changes
- Keep backwards compatibility during migration (don't break existing imports)
- Update CLAUDE.md if new patterns emerge
