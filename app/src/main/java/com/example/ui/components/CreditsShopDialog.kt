package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.UserProfile
import com.example.ui.motion.LenisTransitions
import com.example.ui.motion.rememberLenisFlingBehavior
import com.example.ui.theme.CharcoalCard
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmberRed
import com.example.ui.theme.MidnightSlate
import com.example.ui.theme.MistWhite
import com.example.ui.theme.OnyxBlack
import com.example.ui.theme.PlatinumGrey
import com.example.ui.theme.SlateText
import com.example.ui.theme.SteelBorder
import com.example.ui.theme.WarmAmber

data class ShopItem(
    val id: String,
    val title: String,
    val description: String,
    val costCredits: Int,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val accentColor: Color
)

private val SHOP_ITEMS = listOf(
    ShopItem(
        id = "streak_freeze",
        title = "Streak Freeze",
        description = "Protects your infinite streak from resetting if you miss logging daily routines or playing for a day.",
        costCredits = 120,
        icon = Icons.Default.Shield,
        accentColor = ElectricCyan
    ),
    ShopItem(
        id = "energy_surge",
        title = "Crystal Energy Surge",
        description = "Instantly charges +5 days of energy into your streak crystal and grants +50 XP.",
        costCredits = 100,
        icon = Icons.Default.Bolt,
        accentColor = CrimsonRed
    ),
    ShopItem(
        id = "ai_tutor_token",
        title = "Polyglot AI Token Pass",
        description = "Unlocks 10 advanced neural tutor coaching prompts with zero rate limits.",
        costCredits = 250,
        icon = Icons.Default.AutoAwesome,
        accentColor = PlatinumGrey
    ),
    ShopItem(
        id = "night_story_grimoire",
        title = "Bilingual Grimoire",
        description = "Generates an epic bilingual bedtime story weaving all your mastered vocab words.",
        costCredits = 80,
        icon = Icons.Default.LocalFireDepartment,
        accentColor = WarmAmber
    )
)

@Composable
fun CreditsShopDialog(
    profile: UserProfile,
    onDismiss: () -> Unit,
    onBuyItem: (ShopItem) -> Unit
) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MidnightSlate,
        title = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.ShoppingCart, contentDescription = null, tint = CrimsonRed)
                        Text("Kryxsa Shop", style = MaterialTheme.typography.headlineSmall)
                    }
                    Surface(
                        color = CrimsonContainer,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CrimsonRed.copy(alpha = 0.6f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Default.Bolt, contentDescription = null, tint = EmberRed, modifier = Modifier.size(16.dp))
                            Text(
                                text = "${profile.xpPoints} XP",
                                style = MaterialTheme.typography.labelMedium,
                                color = MistWhite,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = ElectricCyan.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Default.Shield, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(14.dp))
                            Text(
                                text = "${profile.streakFreezes} Freezes Active",
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricCyan,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Text(
                        text = "${profile.streakDays}d active streak",
                        style = MaterialTheme.typography.labelSmall,
                        color = SlateText
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Spend XP Credits to acquire protective shields, energy surges, and AI power-ups.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SlateText
                )

                LazyColumn(
                    flingBehavior = rememberLenisFlingBehavior(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(320.dp)
                ) {
                    items(SHOP_ITEMS, key = { it.id }) { item ->
                        val canAfford = profile.xpPoints >= item.costCredits
                        LiquidGlassSurface(
                            shape = RoundedCornerShape(16.dp),
                            tintColor = CharcoalCard,
                            borderColor = if (canAfford) SteelBorder else SteelBorder.copy(alpha = 0.35f),
                            accentGlow = item.accentColor,
                            tintAlpha = 0.60f
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    color = item.accentColor.copy(alpha = 0.18f),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, item.accentColor.copy(alpha = 0.5f)),
                                    modifier = Modifier.size(42.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = item.icon,
                                            contentDescription = null,
                                            tint = item.accentColor,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MistWhite
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = item.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SlateText
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = "${item.costCredits} XP Credits",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (canAfford) CrimsonRed else SlateText,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                Button(
                                    onClick = { onBuyItem(item) },
                                    enabled = canAfford,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = CrimsonRed,
                                        disabledContainerColor = CharcoalSurface,
                                        contentColor = MistWhite,
                                        disabledContentColor = SlateText.copy(alpha = 0.5f)
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier.testTag("buy_shop_item_${item.id}")
                                ) {
                                    Text(
                                        text = if (canAfford) "Claim" else "Need XP",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("close_shop_button")) {
                Text("Close", color = ElectricCyan)
            }
        },
        dismissButton = null
    )
}
