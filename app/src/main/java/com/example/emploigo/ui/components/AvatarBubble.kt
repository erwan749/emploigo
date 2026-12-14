package com.example.emploigo.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.emploigo.R
import com.example.emploigo.ui.theme.EmploiGoTheme

/** Les 8 avatars de Figma, dans l'ordre de l'écran 09 ; [id] est la valeur envoyée à l'API. */
enum class Avatar(val id: String, val displayName: String, @DrawableRes val drawable: Int) {
    NEO("AVATAR_1", "Neo", R.drawable.avatar_1_neo),
    MAX("AVATAR_2", "Max", R.drawable.avatar_2_max),
    SAM("AVATAR_3", "Sam", R.drawable.avatar_3_sam),
    ACE("AVATAR_4", "Ace", R.drawable.avatar_4_ace),
    TAO("AVATAR_5", "Tao", R.drawable.avatar_5_tao),
    LILY("AVATAR_6", "Lily", R.drawable.avatar_6_lily),
    ZEN("AVATAR_7", "Zen", R.drawable.avatar_7_zen),
    MIKA("AVATAR_8", "Mika", R.drawable.avatar_8_mika),
}

enum class AvatarBadge { NONE, SELECTED, EDIT }

/**
 * Bulle d'avatar (composant Figma « Bulle avatar ») : l'avatar dans un anneau.
 * - [AvatarBadge.SELECTED] : anneau `primary` et pastille ✓ (écran 09) ;
 * - [AvatarBadge.EDIT] : anneau `textSecondary` et pastille crayon (écran 08, ouvre l'écran 09).
 */
@Composable
fun AvatarBubble(avatar: Avatar, size: Dp, badge: AvatarBadge, modifier: Modifier = Modifier) {
    val colors = EmploiGoTheme.colors
    val ring = when (badge) {
        AvatarBadge.SELECTED -> colors.primary
        AvatarBadge.EDIT -> colors.textSecondary
        AvatarBadge.NONE -> colors.borderStrong
    }
    val badgeSize = size / 3
    Box(modifier.size(size)) {
        Box(
            Modifier
                .size(size)
                .padding(size * 0.024f)
                .border(size * 0.04f, ring, CircleShape)
                .padding(size * 0.06f)
                .clip(CircleShape),
        ) {
            Image(painterResource(avatar.drawable), contentDescription = avatar.displayName, modifier = Modifier.size(size))
        }
        if (badge != AvatarBadge.NONE) {
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 0.dp, y = 0.dp)
                    .size(badgeSize)
                    .background(colors.primary, CircleShape)
                    .border(2.dp, colors.bg, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    if (badge == AvatarBadge.SELECTED) Icons.Filled.Check else Icons.Filled.Edit,
                    contentDescription = null,
                    tint = colors.onPrimary,
                    modifier = Modifier.size(badgeSize / 2),
                )
            }
        }
    }
}
