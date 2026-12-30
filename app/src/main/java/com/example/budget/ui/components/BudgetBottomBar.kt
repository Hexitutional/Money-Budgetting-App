package com.example.budget.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.budget.R
import com.example.budget.ui.navigation.BudgetDestination
import com.example.budget.ui.navigation.BudgetRoutes
import com.example.budget.ui.theme.BudgetTheme
import com.example.budget.ui.theme.accentGradientBrush

/**
 * Five-slot bottom bar: Home, Chart, raised centre "+", Balance, Settings.
 * The "+" is not a tab; it opens the full-screen entry route.
 */
@Composable
fun BudgetBottomBar(
    currentRoute: String?,
    onDestinationSelected: (BudgetDestination) -> Unit,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 24.dp),
    ) {
        NavigationBar(
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
        ) {
            val (leftTabs, rightTabs) = BudgetDestination.entries.chunked(2)
            leftTabs.forEach { destination ->
                BudgetNavigationBarItem(
                    destination = destination,
                    selected = currentRoute == destination.route,
                    onClick = {
                        SoundEffects.play(SoundEffect.CLICK)
                        onDestinationSelected(destination)
                    },
                )
            }
            Spacer(modifier = Modifier.weight(1f))
            rightTabs.forEach { destination ->
                BudgetNavigationBarItem(
                    destination = destination,
                    selected = currentRoute == destination.route,
                    onClick = {
                        SoundEffects.play(SoundEffect.CLICK)
                        onDestinationSelected(destination)
                    },
                )
            }
        }
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = (-24).dp)
                .size(56.dp)
                .shadow(elevation = 8.dp, shape = CircleShape)
                .clip(CircleShape)
                .background(accentGradientBrush()),
            contentAlignment = Alignment.Center,
        ) {
            IconButton(
                onClick = {
                    SoundEffects.play(SoundEffect.CLICK)
                    onAddClick()
                },
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = stringResource(R.string.nav_add),
                    tint = MaterialTheme.colorScheme.onPrimary,
                )
            }
        }
    }
}

@Composable
private fun RowScope.BudgetNavigationBarItem(
    destination: BudgetDestination,
    selected: Boolean,
    onClick: () -> Unit,
) {
    NavigationBarItem(
        selected = selected,
        onClick = onClick,
        icon = { Icon(imageVector = destination.icon, contentDescription = null) },
        label = {
            Text(
                text = stringResource(destination.labelRes),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        colors = NavigationBarItemDefaults.colors(
            selectedIconColor = MaterialTheme.colorScheme.primary,
            selectedTextColor = MaterialTheme.colorScheme.primary,
            indicatorColor = Color.Transparent,
            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
    )
}

@Preview(showBackground = true)
@Composable
private fun BudgetBottomBarPreview() {
    BudgetTheme {
        BudgetBottomBar(
            currentRoute = BudgetRoutes.HOME,
            onDestinationSelected = {},
            onAddClick = {},
        )
    }
}
