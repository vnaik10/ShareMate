# ShareMate Personal Finance Tracking Plan

## Overview
This plan outlines the implementation of:
1. Special dashboard/view for Vikas Naik showing personal financial summary
2. Validation to prevent special characters in member name input
3. Personal money tracking screen (what I owe/get back)

## 1. Detecting Vikas Naik Login

### Current Authentication Flow
- Uses Firebase Authentication with Google Sign-In (AuthViewModel.kt)
- Current user info available via:
  - `authViewModel.currentUserDisplayName` (StateFlow<String?>)
  - `authViewModel.currentUserEmail` (String?)
  - `authViewModel.currentUserId` (String?)

### Implementation Approach
In any screen where we want to show Vikas-specific content:
```kotlin
val currentUserName = authViewModel.currentUserDisplayName.collectAsState()
val isVikasNaik = currentUserName.value?.equals("Vikas Naik", ignoreCase = true) == true
```

## 2. Special Dashboard for Vikas Naik

### Features to Show
- Total amount Vikas needs to pay to others
- Total amount Vikas should receive from others
- Net balance (positive = should receive, negative = owes)
- Recent transactions involving Vikas
- Upcoming payments/requests

### Implementation Plan
Create a new screen or modify existing SettlementScreen to show Vikas-specific summary when he's logged in.

```kotlin
@Composable
fun VikasFinancialSummaryScreen(
    viewModel: ExpenseViewModel,
    authViewModel: AuthViewModel,
    spaceId: Long,
    onBackClick: () -> Unit
) {
    // Check if current user is Vikas Naik
    val currentUserName by authViewModel.currentUserDisplayName.collectAsState()
    val isVikasNaik = currentUserName?.equals("Vikas Naik", ignoreCase = true) == true
    
    if (!isVikasNaik) {
        // Redirect to normal settlement screen or show error
        SettlementScreen(viewModel, spaceId, onBackClick)
        return
    }
    
    // Get Vikas-specific data
    val membersFlow = remember(viewModel, spaceId) { viewModel.getMembersForSpace(spaceId) }
    val expensesFlow = remember(viewModel, spaceId) { viewModel.getExpensesForSpace(spaceId) }
    
    // Process data to show Vikas-specific summary
    // ... implementation details
    
    Scaffold(
        // ... UI implementation
    ) {
        // Vikas-specific financial summary UI
    }
}
```

## 3. Member Name Validation

### Current Validation (AddMember.kt lines 181-187)
```kotlin
onValueChange = { newValue ->
    if (newValue.length <= 25) {
        memberNames = memberNames.toMutableList().apply {
            this[index] = newValue
        }
        showErrors = false
    }
},
```

### Enhanced Validation Plan
Add regex validation to prevent special characters while allowing:
- Letters (A-Z, a-z)
- Numbers (0-9)
- Spaces (for first/last names)
- Hyphens and apostrophes (for names like "Jean-Pierre" or "O'Connor")

```kotlin
val nameRegex = Regex("^[a-zA-Z0-9\\s\\-']+$")

onValueChange = { newValue ->
    if (newValue.length <= 25 && nameRegex.matches(newValue)) {
        memberNames = memberNames.toMutableList().apply {
            this[index] = newValue
        }
        showErrors = false
    } else {
        showErrors = true
    }
},
```

Add supporting text to show validation error:
```kotlin
supportingText = {
    if (showErrors) {
        if (name.isBlank()) {
            Text("Name required")
        } else if (!nameRegex.matches(name)) {
            Text("Name can only contain letters, numbers, spaces, hyphens, and apostrophes")
        }
    }
}
```

## 4. Personal Money Tracking Screen

### Purpose
Show the logged-in user (especially Vikas) how much they owe others and how much others owe them.

### Key Components
1. **Summary Cards**
   - Total amount you owe (red)
   - Total amount you should get back (green)
   - Net balance

2. **Detailed Lists**
   - People you owe money to
   - People who owe you money
   - Recent transactions

3. **Actions**
   - Send payment request
   - Mark as paid
   - Settle up

### Data Calculation
Utilize existing balance calculation logic but filter for current user:
```kotlin
// Get current user's name
val currentUserName by authViewModel.currentUserDisplayName.collectAsState()

// Calculate balances for all members
val allBalances = calculateBalances(memberNames, expenseList)

// Find current user's balance
val userBalance = allBalances.firstOrNull { it.name.equals(currentUserName, ignoreCase = true) }

// If positive: others owe you (you should get back)
// If negative: you owe others (you need to pay)
```

### UI Implementation Plan
Create a new screen `PersonalFinanceScreen.kt` that shows:
- Welcome message with user's name
- Summary cards with owed/get-back amounts
- Two sections: "You Owe" and "Others Owe You"
- Action buttons for settling up

## 5. Implementation Steps

### Phase 1: Authentication Enhancement
1. Add helper function in AuthViewModel to check if current user is Vikas Naik
2. Create utility function to get current user's name safely

### Phase 2: Input Validation
1. Update AddMember.kt with enhanced name validation
2. Add regex pattern constant for reusability
3. Update error messages to be more descriptive

### Phase 3: Special Dashboard
1. Create VikasFinancialSummaryScreen.kt
2. Implement logic to show only when Vikas Naik is logged in
3. Design UI with personal financial summary

### Phase 4: Personal Finance Screen
1. Create PersonalFinanceScreen.kt
2. Implement balance calculation filtered for current user
3. Design UI showing owed/get-back breakdown
4. Add navigation from home/profile screens

### Phase 5: Integration
1. Update navigation to include new screens
2. Add appropriate routing based on user type
3. Test with different user accounts

## 6. Files to Modify/Create

### Modify:
- `app/src/main/java/com/example/sharemate/screens/AddMember.kt` - Enhanced validation
- `app/src/main/java/com/example/sharemate/data/viewmodel/AuthViewModel.kt` - Add helper methods
- `app/src/main/java/com/example/sharemate/screens/HomeScreen.kt` - Add navigation to personal finance screen

### Create:
- `app/src/main/java/com/example/sharemate/screens/VikasFinancialSummaryScreen.kt`
- `app/src/main/java/com/example/sharemate/screens/PersonalFinanceScreen.kt`
- `app/src/main/java/com/example/sharemate/utils/ValidationUtils.kt` (for regex patterns)

## 7. Testing Considerations
- Test with Vikas Naik account to see special dashboard
- Test with regular accounts to ensure normal behavior
- Test name validation with various special characters
- Test edge cases like empty names, very long names
- Verify financial calculations are correct for personal screen