package com.example.sharemate.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sharemate.ui.theme.*

// ─────────────────────────────────────────────────────────────────────────────
//  Data model
// ─────────────────────────────────────────────────────────────────────────────
private data class PolicySection(
    val title: String,
    val icon: String,   // emoji icon for quick scanning
    val body: String
)

// Colors are now imported from com.example.sharemate.ui.theme

// ─────────────────────────────────────────────────────────────────────────────
//  Policy Content
// ─────────────────────────────────────────────────────────────────────────────
private val privacySections = listOf(
    PolicySection(
        title = "Introduction",
        icon = "👋",
        body = """Welcome to ShareMate. We take your privacy seriously and want to be completely transparent about how we handle your data.

This Privacy Policy explains what information we collect, why we collect it, and how it is used when you use ShareMate. By using the app, you agree to the practices described here.

Last updated: June 2025"""
    ),
    PolicySection(
        title = "Information We Collect",
        icon = "📋",
        body = """We collect only what's necessary to make ShareMate work for you.

Account Information
When you sign in via Google, we receive your name, email address, and profile Avatar Image(Url) through Firebase Authentication. We do not store your Google password.

User-Generated Data
Everything you create inside the app — Spaces (groups), member lists, manually entered expenses, payment records, and settlement histories — is stored securely in Firebase Firestore under your account.

Device & Usage Data
We may collect basic device information (OS version, app version) and anonymous usage patterns to improve app stability and performance. This data is never linked to your identity.

Notification Tokens
If you enable push notifications or email/SMS reminders, we store the relevant device token or contact detail solely to deliver those notifications."""
    ),
    PolicySection(
        title = "How We Use Your Information",
        icon = "⚙️",
        body = """Your information is used exclusively to power ShareMate's features:

• To create and manage your account and Spaces
• To record, display, and calculate shared expenses and balances
• To generate settlement summaries showing who owes whom
• To produce and export PDF reports of your expense history
• To send you push notifications or reminders (only if you opt in)
• To diagnose bugs and improve app performance

We do not use your data for advertising, profiling, or any purpose unrelated to the app's core functionality."""
    ),
    PolicySection(
        title = "Data Storage & Security",
        icon = "🔒",
        body = """Your data is stored on Google Firebase infrastructure, which includes Firestore (database) and Firebase Authentication. Firebase is a trusted, enterprise-grade platform that applies strong security measures including encryption at rest and in transit.

We implement reasonable technical safeguards within the app. However, no method of transmission over the internet is 100% secure. We encourage you to keep your Google account credentials safe.

PDF exports are generated locally on your device and are not uploaded to any server."""
    ),
    PolicySection(
        title = "Data Sharing",
        icon = "🤝",
        body = """We do not sell, trade, or rent your personal information to anyone — ever.

Your data may be shared only in these limited cases:

• With Firebase/Google: as the infrastructure provider storing and authenticating your data (subject to Google's Privacy Policy)
• Within your Spaces: members you add to a Space can see expense entries and balances relevant to that group
• Legal compliance: if required by law, court order, or to protect the safety of users

No third-party advertisers or data brokers have access to your information."""
    ),
    PolicySection(
        title = "Your Rights & Controls",
        icon = "🎛️",
        body = """You are in control of your data at all times.

• Edit or delete any expense entry or Space you created
• Remove members from your Spaces
• Delete your account and all associated data by contacting us
• Opt out of notifications at any time through device settings
• Export your data as a PDF from within the app

Users in the EU (GDPR) and California (CCPA) may have additional rights including data access, portability, and erasure. Contact us at privacy@sharemate.app to exercise these rights."""
    ),
    PolicySection(
        title = "Third-Party Services",
        icon = "🔗",
        body = """ShareMate uses the following third-party services:

• Firebase Authentication — Manages secure sign-in via Google
• Firebase Firestore — Stores all app data in the cloud
• Google Sign-In — Provides OAuth-based authentication

Each of these services is governed by Google's Privacy Policy (policies.google.com). We encourage you to review it.

We do not integrate any advertising SDKs, analytics brokers, or social tracking tools."""
    ),
    PolicySection(
        title = "Children's Privacy",
        icon = "👶",
        body = """ShareMate is not intended for children under the age of 13 (or 16 in the EU under GDPR).

We do not knowingly collect personal information from children. If you believe a child has provided us with personal data, please contact us immediately at privacy@sharemate.app and we will delete that information promptly."""
    ),
    PolicySection(
        title = "Changes to This Policy",
        icon = "📝",
        body = """We may update this Privacy Policy from time to time as the app evolves. When we make significant changes, we will notify you through the app or via your registered email.

The "Last Updated" date at the top of this policy reflects the most recent revision. Continued use of ShareMate after changes are posted constitutes your acceptance of the updated policy."""
    ),
    PolicySection(
        title = "Contact Us",
        icon = "✉️",
        body = """If you have any questions, concerns, or requests regarding this Privacy Policy, please reach out to us:

Email: privacy@sharemate.app

We aim to respond to all privacy inquiries within 5 business days."""
    )
)

private val termsSections = listOf(
    PolicySection(
        title = "Introduction",
        icon = "📜",
        body = """Welcome to ShareMate. These Terms of Service ("Terms") govern your use of the ShareMate mobile application ("App") and any related services provided by us.

By creating an account or using ShareMate, you confirm that you have read, understood, and agreed to these Terms. If you do not agree, please do not use the App.

Last updated: June 2025"""
    ),
    PolicySection(
        title = "Acceptance of Terms",
        icon = "✅",
        body = """By accessing or using ShareMate, you represent that:

• You are at least 13 years of age (or 16 in the EU)
• You have the legal authority to enter into these Terms
• You will use the App in compliance with all applicable laws and regulations

If you are using ShareMate on behalf of an organization, you agree to these Terms on that organization's behalf."""
    ),
    PolicySection(
        title = "Use of the App",
        icon = "📱",
        body = """ShareMate grants you a limited, non-exclusive, non-transferable, revocable license to use the App for personal, non-commercial expense-splitting purposes.

You may use ShareMate to:
• Create and manage expense-sharing groups (Spaces)
• Manually record and track shared expenses
• Calculate settlement balances between members
• Export expense history and balance reports as PDF

You may not use ShareMate to:
• Engage in any unlawful activity or fraud
• Harass, impersonate, or harm other users
• Attempt to reverse-engineer, copy, or redistribute the App
• Use the App for commercial resale or business services without prior consent"""
    ),
    PolicySection(
        title = "User Responsibilities",
        icon = "🧑‍💼",
        body = """You are fully responsible for all activity that occurs under your account and within the Spaces you manage.

Your responsibilities include:
• Keeping your Google account credentials secure
• Ensuring that members you add to a Space consent to having their information (name, expense records) stored in the App
• Handling any financial disputes or disagreements between group members — ShareMate is a tracking tool, not a financial intermediary
• Not adding minors to Spaces without appropriate guardian consent

You agree to notify us immediately if you suspect any unauthorized use of your account."""
    ),
    PolicySection(
        title = "Accuracy of Data",
        icon = "🔢",
        body = """ShareMate is a manual expense-tracking tool. All expense amounts, payer details, and split calculations are entered by you and your group members.

We do not independently verify the accuracy of any data entered into the App. ShareMate is not responsible for:

• Incorrect expense entries made by users
• Mathematical errors resulting from inaccurate input
• Financial disputes arising from settlements calculated by the App
• Any financial decisions made based on data shown in the App

PDF exports reflect exactly the data recorded in the App and carry no legal or financial guarantee of accuracy."""
    ),
    PolicySection(
        title = "No Payment Processing",
        icon = "💳",
        body = """ShareMate does not process, hold, transfer, or facilitate any real monetary transactions.

The App is strictly an expense tracking and settlement calculation tool. Any actual money transfers between group members must be arranged independently (e.g., via UPI, bank transfer, cash, or any payment platform of your choice).

We are not a payment service provider, bank, or financial institution. We do not hold any user funds."""
    ),
    PolicySection(
        title = "Intellectual Property",
        icon = "©️",
        body = """All content, design, code, branding, and features of ShareMate are owned by us or our licensors and are protected by intellectual property laws.

You may not copy, reproduce, distribute, or create derivative works of any part of the App without our explicit written permission.

Content you create within the App (expenses, group names, etc.) remains yours. By using the App, you grant us a limited license to store and display this content solely to operate the App on your behalf."""
    ),
    PolicySection(
        title = "Limitation of Liability",
        icon = "⚖️",
        body = """To the fullest extent permitted by applicable law, ShareMate and its developers shall not be liable for:

• Any indirect, incidental, or consequential damages
• Financial loss arising from reliance on App-calculated settlements
• Loss of data due to device failure, account deletion, or service interruption
• Disputes between group members regarding expenses or payments

ShareMate is provided "as is" and "as available" without warranties of any kind, either express or implied. We do not guarantee that the App will be error-free or uninterrupted at all times."""
    ),
    PolicySection(
        title = "Termination",
        icon = "🚪",
        body = """You may stop using ShareMate at any time. You can request deletion of your account and data by contacting us at support@sharemate.app.

We reserve the right to suspend or terminate your access to ShareMate at our discretion if you:

• Violate any provision of these Terms
• Engage in activity that is harmful, fraudulent, or abusive
• Misuse the App in ways that affect other users

Upon termination, your right to use the App ceases immediately. Provisions relating to liability, intellectual property, and dispute resolution survive termination."""
    ),
    PolicySection(
        title = "Changes to Terms",
        icon = "🔄",
        body = """We may revise these Terms from time to time. When material changes are made, we will notify you via the App or your registered email address.

The "Last Updated" date at the top of this document indicates when changes were last made. Your continued use of ShareMate after changes are posted means you accept the revised Terms.

If you do not agree to updated Terms, you should discontinue use of the App."""
    ),
    PolicySection(
        title = "Governing Law & Contact",
        icon = "🌐",
        body = """These Terms are governed by and construed in accordance with applicable laws. For users in India, Indian law applies. For users in the EU, relevant EU regulations apply in addition to these Terms.

If you have any questions about these Terms of Service, contact us at:

Email: legal@sharemate.app

We aim to respond to all inquiries within 5 business days."""
    )
)

// ─────────────────────────────────────────────────────────────────────────────
//  Main Screen
// ─────────────────────────────────────────────────────────────────────────────
@Preview
@Composable
fun LegalScreen(onBack: () -> Unit = {}) {

    var selectedTab by remember { mutableIntStateOf(0) }   // 0 = Privacy, 1 = Terms
    val listState = rememberLazyListState()

    // Scroll progress (0f → 1f)
    val totalItems = if (selectedTab == 0) privacySections.size else termsSections.size
    val scrollProgress by remember {
        derivedStateOf {
            val info = listState.layoutInfo
            val visible = info.visibleItemsInfo
            if (visible.isEmpty() || totalItems == 0) return@derivedStateOf 0f
            val lastVisible = visible.last().index
            (lastVisible + 1).toFloat() / (totalItems + 2).coerceAtLeast(1)
        }
    }
    val animatedProgress by animateFloatAsState(
        targetValue = scrollProgress,
        animationSpec = tween(300),
        label = "progress"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundDark)
    ) {

        // ── Ambient gold orb top-left ─────────────────────────────────────────
        Box(
            modifier = Modifier
                .size(260.dp)
                .align(Alignment.TopEnd)
                .background(
                    Brush.radialGradient(
                        listOf(GoldAccent.copy(0.07f), Color.Transparent)
                    ),
                    CircleShape
                )
        )

        Column(modifier = Modifier.fillMaxSize()) {

            // ── Top bar ───────────────────────────────────────────────────────
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .background(
                        Brush.verticalGradient(
                            listOf(BackgroundDark, BackgroundDark.copy(0f))
                        )
                    )
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                // Back button
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(SurfaceElevated)
                        .border(1.dp, DividerColor, CircleShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onBack
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.ArrowBack,
                        contentDescription = "Back",
                        tint = TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                // Title
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Legal",
                        color = TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.3).sp
                    )
                    Text(
                        text = "ShareMate",
                        color = GoldAccent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 1.5.sp
                    )
                }
            }

            // ── Scroll progress bar ───────────────────────────────────────────
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(DividerColor)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedProgress.coerceIn(0f, 1f))
                        .height(2.dp)
                        .background(
                            Brush.horizontalGradient(listOf(GoldMuted, GoldAccent, GoldLight))
                        )
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // ── Tab selector ──────────────────────────────────────────────────
            LegalTabBar(
                selectedTab = selectedTab,
                onTabSelected = { selectedTab = it }
            )

            Spacer(modifier = Modifier.height(4.dp))

            // ── Scrollable content ────────────────────────────────────────────
            val sections = if (selectedTab == 0) privacySections else termsSections

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(
                    start = 20.dp, end = 20.dp, top = 8.dp, bottom = 40.dp
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // ── Header card ───────────────────────────────────────────────
                item {
                    LegalHeaderCard(isPrivacy = selectedTab == 0)
                    Spacer(modifier = Modifier.height(8.dp))
                }

                // ── Accordion sections ────────────────────────────────────────
                itemsIndexed(sections) { index, section ->
                    PolicyAccordionCard(
                        section = section,
                        index = index
                    )
                }

                // ── Footer ────────────────────────────────────────────────────
                item {
                    Spacer(modifier = Modifier.height(8.dp))
                    LegalFooter()
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  Tab Bar
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun LegalTabBar(selectedTab: Int, onTabSelected: (Int) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(SurfaceElevated)
            .border(1.dp, DividerColor, RoundedCornerShape(16.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        listOf(
            Pair("Privacy Policy", Icons.Default.Shield),
            Pair("Terms of Service", Icons.Default.Lock)
        ).forEachIndexed { index, (label, icon) ->
            val isSelected = selectedTab == index
            val bgColor by animateColorAsState(
                targetValue = if (isSelected) GoldAccent else Color.Transparent,
                animationSpec = tween(300),
                label = "tabBg"
            )
            val textColor by animateColorAsState(
                targetValue = if (isSelected) BackgroundDark else TextSecondary,
                animationSpec = tween(300),
                label = "tabText"
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(bgColor)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { onTabSelected(index) }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = textColor,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = label,
                        color = textColor,
                        fontSize = 13.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  Header Card
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun LegalHeaderCard(isPrivacy: Boolean) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF1E1C1A), Color(0xFF252220)),
                    start = Offset(0f, 0f),
                    end = Offset(400f, 200f)
                )
            )
            .border(
                1.dp,
                Brush.linearGradient(
                    listOf(GoldAccent.copy(0.35f), GoldAccent.copy(0.05f), Color.Transparent),
                    start = Offset(0f, 0f),
                    end = Offset(0f, 150f)
                ),
                RoundedCornerShape(20.dp)
            )
            .padding(20.dp)
    ) {
        // Ambient glow
        Box(
            modifier = Modifier
                .size(120.dp)
                .align(Alignment.TopEnd)
                .background(
                    Brush.radialGradient(listOf(GoldAccent.copy(0.08f), Color.Transparent)),
                    CircleShape
                )
        )
        Column {
            Text(
                text = if (isPrivacy) "🔐  Privacy Policy" else "📜  Terms of Service",
                color = GoldAccent,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.8.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = if (isPrivacy)
                    "How ShareMate protects and handles your personal information"
                else
                    "The rules and guidelines for using ShareMate",
                color = TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 22.sp
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(GoldAccent.copy(0.1f))
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text("Last updated: ", color = TextMuted, fontSize = 11.sp)
                Text("June 2025", color = GoldAccent, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  Accordion Card
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun PolicyAccordionCard(section: PolicySection, index: Int) {
    var expanded by remember { mutableStateOf(index == 0) } // first section open by default

    val arrowRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(300, easing = FastOutSlowInEasing),
        label = "arrow"
    )
    val borderColor by animateColorAsState(
        targetValue = if (expanded) GoldAccent.copy(0.3f) else DividerColor,
        animationSpec = tween(300),
        label = "border"
    )
    val bgColor by animateColorAsState(
        targetValue = if (expanded) Color(0xFF1F1D1B) else SurfaceElevated,
        animationSpec = tween(300),
        label = "bg"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(16.dp))
            .animateContentSize(tween(350, easing = FastOutSlowInEasing))
    ) {
        // Left gold accent bar when expanded
        if (expanded) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(52.dp)
                    .align(Alignment.TopStart)
                    .padding(start = 0.dp)
                    .background(
                        Brush.verticalGradient(listOf(GoldAccent, GoldMuted)),
                        RoundedCornerShape(topStart = 16.dp, bottomStart = 4.dp)
                    )
            )
        }

        Column(modifier = Modifier.fillMaxWidth()) {

            // ── Header row ────────────────────────────────────────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { expanded = !expanded }
                    .padding(
                        start = if (expanded) 20.dp else 16.dp,
                        end = 16.dp,
                        top = 16.dp,
                        bottom = if (expanded) 12.dp else 16.dp
                    ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Emoji icon badge
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (expanded) GoldAccent.copy(0.15f) else SurfaceHighlight
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = section.icon, fontSize = 16.sp)
                }

                Spacer(modifier = Modifier.width(12.dp))

                Text(
                    text = section.title,
                    color = if (expanded) TextPrimary else TextSecondary,
                    fontSize = 14.sp,
                    fontWeight = if (expanded) FontWeight.Bold else FontWeight.Medium,
                    modifier = Modifier.weight(1f)
                )

                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = null,
                    tint = if (expanded) GoldAccent else TextMuted,
                    modifier = Modifier
                        .size(20.dp)
                        .rotate(arrowRotation)
                )
            }

            // ── Expandable body ───────────────────────────────────────────────
            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn(tween(250)) + expandVertically(tween(350)),
                exit = fadeOut(tween(200)) + shrinkVertically(tween(300))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 16.dp, bottom = 20.dp)
                ) {
                    // Divider
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(GoldAccent.copy(0.3f), Color.Transparent)
                                )
                            )
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    // Body text — render bullet lines with gold dots
                    section.body.split("\n").forEach { line ->
                        when {
                            line.startsWith("•") -> {
                                Row(
                                    modifier = Modifier.padding(bottom = 5.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .padding(top = 7.dp, end = 8.dp)
                                            .size(4.dp)
                                            .clip(CircleShape)
                                            .background(GoldAccent)
                                    )
                                    Text(
                                        text = line.removePrefix("•").trim(),
                                        color = TextSecondary,
                                        fontSize = 13.sp,
                                        lineHeight = 20.sp
                                    )
                                }
                            }
                            line.isBlank() -> Spacer(modifier = Modifier.height(8.dp))
                            line.endsWith(":") || (line.length < 40 && line.none { it == ' ' && line.indexOf(it) > 20 } && line == line.trim() && line.isNotBlank() && !line.startsWith("Email")) -> {
                                // Sub-heading style
                                Text(
                                    text = line,
                                    color = GoldAccent.copy(0.9f),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 0.3.sp,
                                    modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
                                )
                            }
                            else -> {
                                Text(
                                    text = line,
                                    color = TextSecondary,
                                    fontSize = 13.sp,
                                    lineHeight = 20.sp,
                                    modifier = Modifier.padding(bottom = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  Footer
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun LegalFooter() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(SurfaceElevated)
            .border(1.dp, DividerColor, RoundedCornerShape(16.dp))
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("🤝", fontSize = 24.sp)
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Questions or Concerns?",
            color = TextPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "We're always happy to help you understand\nhow ShareMate works.",
            color = TextSecondary,
            fontSize = 12.sp,
            lineHeight = 18.sp,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ContactChip(label = "privacy@sharemate.app")
            ContactChip(label = "legal@sharemate.app")
        }
        Spacer(modifier = Modifier.height(16.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(DividerColor)
        )
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "© 2025 ShareMate · All rights reserved",
            color = TextMuted,
            fontSize = 11.sp,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun ContactChip(label: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(GoldAccent.copy(0.1f))
            .border(1.dp, GoldAccent.copy(0.25f), RoundedCornerShape(20.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(
            text = label,
            color = GoldAccent,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium
        )
    }
}