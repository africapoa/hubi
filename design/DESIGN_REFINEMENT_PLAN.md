# Design Refinement Plan - Achieving design.png Quality

## Overview
This document outlines the steps to elevate the Hubi Android app from the current wireframe designs to match the visual quality shown in `design.png`.

---

## 🎨 Design System Updates

### 1. Color Palette Enhancement

#### Current State
- Basic Material colors
- Single primary color (#4A90E2)
- No gradients

#### Target State (from design.png)
- **Gradient Headers**:
  - Discovery: Blue to Light Blue (`#2196F3` → `#64B5F6`)
  - Map: Light Blue to Cyan (`#4FC3F7` → `#4DD0E1`)
  - Booking: Deep Blue to Blue (`#1976D2` → `#2196F3`)
  - Profile: Purple to Blue gradient (`#7B1FA2` → `#5E35B1` → `#3F51B5`)
  - Settings: Orange to Yellow (`#FF9800` → `#FFC107`)
  - Status: Blue gradient (`#2196F3` → `#42A5F5`)

- **Surface Colors**:
  - Cards: Pure White (`#FFFFFF`) with elevation
  - Background: Light Gray (`#F5F7FA`)
  - Dividers: Light Gray (`#E0E0E0`)

#### Implementation (Kotlin/Compose)
```kotlin
// Color.kt
val DiscoverGradient = Brush.verticalGradient(
    colors = listOf(
        Color(0xFF2196F3),
        Color(0xFF64B5F6)
    )
)

val ProfileGradient = Brush.verticalGradient(
    colors = listOf(
        Color(0xFF7B1FA2),
        Color(0xFF5E35B1),
        Color(0xFF3F51B5)
    )
)

val MapGradient = Brush.verticalGradient(
    colors = listOf(
        Color(0xFF4FC3F7),
        Color(0xFF4DD0E1)
    )
)

// ... more gradients
```

---

### 2. Typography System

#### Enhanced Type Scale
```kotlin
// Type.kt
val Typography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 36.sp,
        letterSpacing = 0.sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = 0.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.15.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.5.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.25.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp
    )
)
```

---

### 3. Component Elevation & Shadows

#### Current State
- Basic elevation (1-2dp)
- Standard Material shadows

#### Target State
- More pronounced elevation (2-8dp)
- Softer, larger shadows
- Floating appearance for cards

#### Implementation
```kotlin
// Elevation values
val CardElevation = 4.dp
val FABElevation = 8.dp
val ModalElevation = 16.dp

// In composables
Card(
    elevation = CardDefaults.cardElevation(
        defaultElevation = 4.dp,
        pressedElevation = 8.dp,
        focusedElevation = 6.dp,
        hoveredElevation = 6.dp
    )
)
```

---

## 📱 Screen-by-Screen Refinements

### Screen 1: Discover (Gundua htota)

#### Visual Enhancements
1. **Header with Gradient**
   - Apply blue-to-light-blue gradient
   - Height: 180dp (expanded)
   - White text and icons

2. **Search Bar**
   - Elevated white card (6dp)
   - Rounded corners (24dp)
   - Shadow below
   - Place at bottom of gradient header (overlapping)

3. **"Karibu sasa" Badge**
   - Small chip below search
   - Blue background with white text
   - Rounded (16dp)

4. **Provider Cards**
   - Pure white background
   - 12dp rounded corners
   - 4dp elevation
   - Circular profile photos (56dp diameter)
   - Clear hierarchy: Name (bold, 16sp) → Category (regular, 14sp) → Metadata (light, 12sp)

#### Code Example
```kotlin
@Composable
fun DiscoverScreenEnhanced() {
    Scaffold(
        bottomBar = { BottomNavigationBar() }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize()) {
            // Gradient Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .background(DiscoverGradient)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    // Top bar icons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Icon(
                            Icons.Default.Menu,
                            contentDescription = null,
                            tint = Color.White
                        )
                        Icon(
                            Icons.Default.Notifications,
                            contentDescription = null,
                            tint = Color.White
                        )
                    }
                }
            }

            // Content with search bar overlapping header
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(top = 140.dp)
            ) {
                item {
                    // Elevated Search Card
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = Color.White
                        )
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(8.dp),
                            placeholder = { Text("Tafuta wana huduma") },
                            leadingIcon = {
                                Icon(Icons.Default.Search, contentDescription = null)
                            },
                            colors = TextFieldDefaults.colors(
                                unfocusedContainerColor = Color.Transparent,
                                focusedContainerColor = Color.Transparent
                            ),
                            shape = RoundedCornerShape(24.dp)
                        )
                    }

                    Spacer(Modifier.height(12.dp))

                    // "Karibu sasa" chip
                    AssistChip(
                        onClick = { },
                        label = { Text("Karibu sasa", color = Color.White) },
                        leadingIcon = {
                            Icon(
                                Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = Color.White
                            )
                        },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = Color(0xFF2196F3)
                        )
                    )
                }

                item {
                    Spacer(Modifier.height(24.dp))
                    Text(
                        "Gundua htota",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Spacer(Modifier.height(16.dp))
                }

                // Provider cards with photos
                items(providers) { provider ->
                    EnhancedProviderCard(provider)
                    Spacer(Modifier.height(12.dp))
                }
            }
        }
    }
}

@Composable
fun EnhancedProviderCard(provider: ServiceProvider) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Circular Photo
            AsyncImage(
                model = provider.imageUrl,
                contentDescription = null,
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape),
                contentScale = ContentScale.Crop
            )

            Spacer(Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = provider.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = provider.category,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "${provider.distanceKm} km",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text("•", color = Color.Gray)
                    Text(
                        "Tsh ${provider.priceLabel}",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            // Distance badge
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    text = "${provider.distanceKm} km",
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
```

---

### Screen 2: Map (Ramadi)

#### Visual Enhancements
1. **Gradient Header**
   - Light blue to cyan gradient
   - Transparent/translucent overlay on map

2. **Location Cards**
   - White cards with elevation floating over map
   - Rounded corners (16dp)
   - Clear provider info with photos

3. **Action Buttons**
   - "Ombla" button: Solid blue, elevated
   - "Navigate" button: Cyan/turquoise, elevated
   - Full-width buttons at bottom

#### Code Example
```kotlin
@Composable
fun MapScreenEnhanced() {
    Box(modifier = Modifier.fillMaxSize()) {
        // Map view
        MapLibreBackground(
            providers = providers,
            selectedProviderId = selectedProviderId,
            userLocation = userLocation,
            routeGeometry = routeGeometry,
            onMarkerSelected = { },
            styleUrl = styleUrl
        )

        // Gradient overlay at top
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xCC4FC3F7), // Semi-transparent
                            Color.Transparent
                        )
                    )
                )
        )

        // Top bar with back button
        TopAppBar(
            title = { Text("Ramadi", color = Color.White) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(
                        Icons.Default.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = Color.Transparent
            )
        )

        // Provider card floating at bottom
        Card(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(16.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(
                modifier = Modifier.padding(20.dp)
            ) {
                // Provider info with photo
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AsyncImage(
                        model = selectedProvider?.imageUrl,
                        contentDescription = null,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                    )

                    Spacer(Modifier.width(12.dp))

                    Column {
                        Text(
                            selectedProvider?.name ?: "",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            "${selectedProvider?.distanceKm} km • ${selectedProvider?.travelTime}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                // Action buttons
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = { },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF2196F3)
                        ),
                        elevation = ButtonDefaults.buttonElevation(
                            defaultElevation = 4.dp
                        )
                    ) {
                        Text("Ombla")
                    }

                    Button(
                        onClick = { },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF00BCD4)
                        ),
                        elevation = ButtonDefaults.buttonElevation(
                            defaultElevation = 4.dp
                        )
                    ) {
                        Text("Navigate")
                    }
                }
            }
        }
    }
}
```

---

### Screen 3: Booking (Agiza Mros Huduma)

#### Visual Enhancements
1. **Deep Blue Gradient Header**
   - Darker blue gradient
   - White text and back button
   - Height: 120dp

2. **Provider Card**
   - White elevated card
   - Circular photo (larger, 64dp)
   - Provider name and distance clearly visible

3. **Form Sections**
   - Clear section dividers
   - Proper spacing between fields
   - Icon indicators for date/time

4. **Action Buttons**
   - "Badilisha" (Modify): Outlined button
   - "View map": Solid blue button

#### Code Example
```kotlin
@Composable
fun BookingScreenEnhanced() {
    Scaffold(
        topBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF1976D2),
                                Color(0xFF2196F3)
                            )
                        )
                    )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.Default.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }
                    Text(
                        "Agiza Mros Huduma",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Spacer(Modifier.height(8.dp))

                // Provider Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AsyncImage(
                            model = provider.imageUrl,
                            contentDescription = null,
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                        )
                        Spacer(Modifier.width(16.dp))
                        Column {
                            Text(
                                provider.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Row {
                                Icon(
                                    Icons.Default.LocationOn,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    " Upande: ${provider.distanceKm} km",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }
            }

            // Form sections
            item {
                Text(
                    "Maelezo ya huduma",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Elezea huduma unayohitaji") },
                    minLines = 3
                )
            }

            item {
                Text(
                    "Tariehe na muda",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = date,
                        onValueChange = { },
                        modifier = Modifier.weight(1f),
                        placeholder = { Text("23 April") },
                        leadingIcon = {
                            Icon(Icons.Default.CalendarToday, contentDescription = null)
                        }
                    )
                    OutlinedTextField(
                        value = time,
                        onValueChange = { },
                        modifier = Modifier.weight(1f),
                        placeholder = { Text("11:00 AM") },
                        leadingIcon = {
                            Icon(Icons.Default.AccessTime, contentDescription = null)
                        }
                    )
                }
            }

            item {
                Text(
                    "Mawasiliano",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("John") }
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("+255.024.57.882") }
                )
            }

            item {
                Text(
                    "Bajeti",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                OutlinedTextField(
                    value = budget,
                    onValueChange = { budget = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("TSh 20,000") }
                )
            }

            // Action buttons
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(
                        onClick = { },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Badilisha")
                    }
                    Button(
                        onClick = { },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF2196F3)
                        )
                    ) {
                        Text("View map")
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}
```

---

### Screen 4: Profile (John Doe)

#### Visual Enhancements
1. **Purple-to-Blue Gradient Header**
   - Beautiful gradient (purple → indigo → blue)
   - Large circular profile photo (120dp)
   - Name and email in white text
   - Height: 280dp

2. **Menu Sections**
   - White cards with slight elevation
   - Clear section headers
   - Icons + Text + Arrow pattern
   - Grouping: Maleneo aa Akaunti, Historia, Usaidizi

#### Code Example
```kotlin
@Composable
fun ProfileScreenEnhanced() {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent
                )
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                // Gradient header with profile
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(280.dp)
                        .background(ProfileGradient),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Large profile photo
                        AsyncImage(
                            model = "user_photo_url",
                            contentDescription = null,
                            modifier = Modifier
                                .size(120.dp)
                                .clip(CircleShape)
                                .border(4.dp, Color.White, CircleShape)
                        )

                        Spacer(Modifier.height(16.dp))

                        Text(
                            "John Doe",
                            style = MaterialTheme.typography.displaySmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            "johndoe@example.com",
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                    }
                }
            }

            item {
                Spacer(Modifier.height(16.dp))
            }

            // Maleneo aa Akaunti section
            item {
                Text(
                    "Maleneo aa Akaunti",
                    modifier = Modifier.padding(horizontal = 16.dp),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
            }

            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    ProfileMenuItem(
                        icon = Icons.Default.Person,
                        title = "Profil",
                        onClick = { }
                    )
                    Divider()
                    ProfileMenuItem(
                        icon = Icons.Default.CameraAlt,
                        title = "Camera",
                        onClick = { }
                    )
                    Divider()
                    ProfileMenuItem(
                        icon = Icons.Default.CalendarToday,
                        title = "Calendar",
                        onClick = { }
                    )
                }
            }

            item {
                Spacer(Modifier.height(24.dp))
            }

            // Historia section
            item {
                Text(
                    "Historia",
                    modifier = Modifier.padding(horizontal = 16.dp),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
            }

            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    ProfileMenuItem(
                        icon = Icons.Default.Assignment,
                        title = "My Bookings",
                        onClick = { }
                    )
                    Divider()
                    ProfileMenuItem(
                        icon = Icons.Default.Payment,
                        title = "Payments",
                        onClick = { }
                    )
                }
            }

            item {
                Spacer(Modifier.height(24.dp))
            }

            // Usaidizi section
            item {
                Text(
                    "Usaidizi",
                    modifier = Modifier.padding(horizontal = 16.dp),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
            }

            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    ProfileMenuItem(
                        icon = Icons.Default.Help,
                        title = "Help",
                        onClick = { }
                    )
                    Divider()
                    ProfileMenuItem(
                        icon = Icons.Default.Logout,
                        title = "Logout",
                        onClick = { }
                    )
                }
                Spacer(Modifier.height(32.dp))
            }
        }
    }
}

@Composable
fun ProfileMenuItem(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.width(16.dp))
            Text(
                title,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyLarge
            )
            Icon(
                Icons.Default.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
```

---

## 🎯 Priority Implementation Steps

### Phase 1: Foundation (Week 1-2)
1. ✅ Update color system with gradients
2. ✅ Implement enhanced typography scale
3. ✅ Add elevation system
4. ✅ Update Material theme configuration

### Phase 2: Core Screens (Week 3-4)
5. ✅ Refine Discover Screen
   - Gradient header
   - Elevated search bar
   - Enhanced provider cards with photos
6. ✅ Refine Map Screen
   - Gradient overlay
   - Floating cards
   - Enhanced action buttons
7. ✅ Refine Booking Screen
   - Gradient header
   - Better form layout
   - Date/time pickers with icons

### Phase 3: New Screens (Week 5-6)
8. ✅ Implement Profile Screen
   - Gradient header
   - Photo upload
   - Menu sections
9. ✅ Refine Job Status Screen
   - Better status indicators
   - Timeline view
10. ✅ Add Bookings History Screen

### Phase 4: Polish (Week 7-8)
11. ✅ Add micro-interactions
12. ✅ Implement animations
13. ✅ Add loading states
14. ✅ Polish spacing and alignment
15. ✅ Add haptic feedback
16. ✅ Optimize performance

---

## 📦 Required Assets

### Images
- Provider profile photos (circular, 512x512px minimum)
- User placeholder avatar
- Category icons (vector)
- Service area images

### Icons
- Use Material Icons Extended (already included)
- Custom icons for specific services (optional)

### Fonts
- Default: Roboto (system font)
- Consider custom font for branding (e.g., Inter, Poppins)

---

## 🧪 Testing Checklist

- [ ] Light/Dark mode support
- [ ] Different screen sizes (phones, tablets)
- [ ] RTL layout support (if needed)
- [ ] Accessibility (TalkBack)
- [ ] Color contrast ratios
- [ ] Touch target sizes (minimum 48dp)
- [ ] Performance (60fps animations)
- [ ] Memory usage (image loading)

---

## 📊 Success Metrics

| Metric | Current | Target | Status |
|--------|---------|--------|--------|
| Visual appeal (1-10) | 5 | 9 | 🔄 In Progress |
| User engagement | Baseline | +30% | ⏳ To measure |
| Task completion rate | Baseline | +20% | ⏳ To measure |
| App store rating | N/A | 4.5+ | ⏳ To measure |

---

## 🔗 Resources

- [Material Design 3](https://m3.material.io/)
- [Jetpack Compose Samples](https://github.com/android/compose-samples)
- [Color Tool](https://material.io/resources/color/)
- [Type Scale Generator](https://type-scale.com/)

---

**Last Updated**: 2025-11-11
**Status**: Ready for implementation
**Next Review**: After Phase 1 completion
