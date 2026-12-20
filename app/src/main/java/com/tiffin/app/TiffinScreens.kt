package com.tiffin.app

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val panelShape = RoundedCornerShape(20.dp)

@Composable
internal fun CatalogScreen(
    state: KitchenListState,
    listScroll: LazyListState,
    onRetry: () -> Unit,
    onOpen: (Kitchen) -> Unit,
    onBack: (() -> Unit)? = null,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var diet by rememberSaveable { mutableStateOf<Boolean?>(null) }
    var price by rememberSaveable { mutableStateOf("") }
    ScreenFrame {
        if (onBack != null) ScreenAction(Icons.AutoMirrored.Filled.ArrowBack, "Back to kitchens", onBack)
        when (state) {
            is KitchenListState.Ready -> LazyColumn(
                state = listScroll,
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                val term = query.trim()
                val limit = price.toIntOrNull()
                val matches = state.kitchens.filter { kitchen ->
                    (diet == null || kitchen.vegetarian == diet) &&
                        (limit == null || kitchen.price <= limit) &&
                        (kitchen.name.contains(term, ignoreCase = true) ||
                            kitchen.cuisine.contains(term, ignoreCase = true) ||
                            kitchen.neighborhood.contains(term, ignoreCase = true))
                }
                item {
                    Column(
                        modifier = Modifier.padding(bottom = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text("Tiffin", style = MaterialTheme.typography.titleLarge, color = Green)
                        ScreenTitle("Kitchens near you")
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Search kitchens") },
                            placeholder = { Text("Name, cuisine or neighborhood") },
                            singleLine = true,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(true, false).forEach { vegetarian ->
                                FilterChip(
                                    selected = diet == vegetarian,
                                    onClick = { diet = if (diet == vegetarian) null else vegetarian },
                                    label = { Text(if (vegetarian) "Veg" else "Non-veg") },
                                )
                            }
                        }
                        OutlinedTextField(
                            value = price,
                            onValueChange = { input ->
                                if (input.isEmpty() || (input.all { it in '0'..'9' } && input.toIntOrNull() != null)) {
                                    price = input
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Max price per tiffin (INR)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                        )
                        if (query.isNotEmpty() || price.isNotEmpty() || diet != null) {
                            TextButton(onClick = {
                                query = ""
                                price = ""
                                diet = null
                            }) { Text("Clear all") }
                        }
                    }
                }
                if (matches.isEmpty()) {
                    item { Text("No kitchens match your search and filters.", color = Muted) }
                }
                items(matches, key = Kitchen::id) { kitchen ->
                    KitchenCard(kitchen, onClick = { onOpen(kitchen) })
                }
            }
            else -> Column(
                modifier = Modifier.fillMaxWidth().padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                ScreenTitle(if (onBack == null) "Kitchens near you" else "Kitchen")
                when (state) {
                    KitchenListState.Loading -> Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                        Text("Loading kitchens…")
                    }
                    KitchenListState.Empty -> Text(
                        if (onBack == null) "No kitchens are available right now." else "This kitchen is unavailable.",
                        color = Muted,
                    )
                    KitchenListState.Error -> {
                        Text("We couldn’t load the kitchen list.", color = Muted)
                        TextButton(onClick = onRetry) { Text("Try again") }
                    }
                    is KitchenListState.Ready -> Unit
                }
            }
        }
    }
}

@Composable
private fun KitchenCard(kitchen: Kitchen, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = panelShape,
        colors = CardDefaults.cardColors(containerColor = Ivory, contentColor = Ink),
        border = BorderStroke(1.dp, Line),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                kitchen.name,
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                "${kitchen.cuisine} · ${kitchen.neighborhood}",
                color = Muted,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DietLabel(kitchen.vegetarian)
                RatingLabel(kitchen.rating)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("₹${kitchen.price} per tiffin", style = MaterialTheme.typography.labelLarge)
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = Green)
            }
        }
    }
}

@Composable
internal fun KitchenDetailScreen(
    kitchen: Kitchen,
    hasTrial: Boolean,
    subscriptionStatus: String,
    onBack: () -> Unit,
    onSubscribe: () -> Unit,
) {
    ScreenFrame {
        ScreenAction(Icons.AutoMirrored.Filled.ArrowBack, "Back to kitchens", onBack)
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Spacer(Modifier.height(4.dp))
            Text("${kitchen.cuisine} · ${kitchen.neighborhood}", color = Green)
            ScreenTitle(kitchen.name)
            Text(kitchen.description, color = Muted, style = MaterialTheme.typography.bodyLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DietLabel(kitchen.vegetarian)
                RatingLabel(kitchen.rating)
            }
            Text("₹${kitchen.price} per tiffin", style = MaterialTheme.typography.titleMedium)
            if (hasTrial) {
                Label(subscriptionStatus, Mint, Green)
            } else {
                PrimaryAction("Subscribe", onClick = onSubscribe)
            }

            HorizontalDivider(color = Line)
            SectionTitle("Weekly menu")
            if (hasTrial) {
                Text("Lunch delivery · ${kitchen.deliveryWindow}", color = Green)
            } else {
                Text("Preview one day. Subscribe for the full menu and delivery slots.", color = Muted)
            }
            val menu = if (hasTrial) kitchen.weeklyMenu else kitchen.weeklyMenu.take(1)
            menu.forEach { day ->
                Surface(color = Ivory, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, Line)) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(day.day, style = MaterialTheme.typography.labelLarge, color = Green)
                        Text(day.meal)
                    }
                }
            }
        }
    }
}

@Composable
internal fun PaywallScreen(
    activationDate: String,
    isPurchasing: Boolean,
    purchaseError: Boolean,
    onClose: () -> Unit,
    onPurchase: () -> Unit,
) {
    ScreenFrame {
        ScreenAction(Icons.Default.Close, "Close paywall", onClose, enabled = !isPurchasing)
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Spacer(Modifier.height(4.dp))
            ScreenTitle("Tiffin membership")
            Text(
                "See the full weekly menu and unlock lunch delivery slots.",
                color = Muted,
                style = MaterialTheme.typography.bodyLarge,
            )
            Surface(color = Mint, shape = panelShape) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        "₹$TRIAL_PRICE today",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Green,
                    )
                    Text(
                        "₹$TRIAL_PRICE is charged now. ₹$MONTHLY_PRICE is charged on $activationDate, " +
                            "24 hours later. Your plan then renews at ₹$MONTHLY_PRICE a month.",
                    )
                }
            }
            Text("This is a demo purchase. No money is collected.", color = Muted)
            if (purchaseError) {
                Text("The trial couldn’t be saved. Please try again.", color = MaterialTheme.colorScheme.error)
            }
            PrimaryAction(
                if (isPurchasing) "Starting trial…" else "Start ₹$TRIAL_PRICE trial",
                onClick = onPurchase,
                enabled = !isPurchasing,
            )
        }
    }
}

@Composable
private fun ScreenFrame(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth(),
        ) {
            content()
        }
    }
}

@Composable
private fun ScreenTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.displaySmall,
        modifier = Modifier.semantics { heading() },
    )
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.headlineMedium,
        modifier = Modifier.semantics { heading() },
    )
}

@Composable
private fun ScreenAction(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    IconButton(onClick = onClick, enabled = enabled, modifier = Modifier.padding(start = 8.dp)) {
        Icon(icon, contentDescription = description)
    }
}

@Composable
private fun DietLabel(vegetarian: Boolean) {
    if (vegetarian) Label("Veg", Mint, Green) else Label("Non-veg", Straw, Brown)
}

@Composable
private fun RatingLabel(rating: Double) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Default.Star, contentDescription = "Rating", modifier = Modifier.size(15.dp), tint = Brown)
        Text(String.format(Locale.getDefault(), "%.1f", rating), style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun Label(text: String, background: Color, foreground: Color) {
    Text(
        text,
        color = foreground,
        style = MaterialTheme.typography.labelMedium,
        modifier = Modifier.background(background, RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
    )
}

@Composable
private fun PrimaryAction(text: String, onClick: () -> Unit, enabled: Boolean = true) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
        shape = RoundedCornerShape(14.dp),
    ) {
        Text(text, fontWeight = FontWeight.SemiBold)
    }
}

internal fun activationDate(epochMillis: Long): String =
    SimpleDateFormat("EEEE, d MMMM yyyy", Locale.forLanguageTag("en-IN")).format(Date(epochMillis))
