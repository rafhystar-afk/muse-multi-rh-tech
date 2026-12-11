package id.rhtech.musemulti.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import id.rhtech.musemulti.Poppins
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File

/**
 * Warm Coral-Orange Editorial palette inspired by the user's visual reference:
 * Alabaster canvas (#F6F5F1), pure white rounded cards (#FFFFFF),
 * vibrant tangerine-orange hero & primary accent (#EC6619),
 * and deep obsidian bottom navigation bar (#111113).
 */
/** Sakelar tema global: dibaca lewat getter MuseColors di bawah, jadi
 *  semua halaman peraja ikut berubah saat MainActivity mengubahnya
 *  (tema Terang Clean Light / Gelap Midnight Orbit, toggle di Pengaturan). */
internal var museDarkTheme by mutableStateOf(false)
    private set

internal fun setMuseDarkTheme(dark: Boolean) { museDarkTheme = dark }

/**
 * Warm Coral-Orange Editorial palette inspired by the user's visual reference:
 * Alabaster canvas (#F6F5F1), pure white rounded cards (#FFFFFF),
 * vibrant tangerine-orange hero & primary accent (#EC6619),
 * and deep obsidian bottom navigation bar (#111113).
 *
 * Warna Novu RH Tech: navy #0A2540 + biru muda #DCE9F7 + kobalt #2D7FF9.
 * Setiap token membaca museDarkTheme — nilai gelap = Midnight Orbit.
 */
object MuseColors {
    // Clean airy light surfaces (inspired by SBANK / Cards reference)
    val CanvasBg: Color get() = if (museDarkTheme) Color(0xFF0B1220) else Color(0xFFF4F6FA)
    val SurfaceWhite: Color get() = if (museDarkTheme) Color(0xFF111827) else Color(0xFFFFFFFF)
    val SurfaceSoft: Color get() = if (museDarkTheme) Color(0xFF1B2436) else Color(0xFFEEF1F7)
    val SurfaceMuted: Color get() = if (museDarkTheme) Color(0xFF232F45) else Color(0xFFE1E6F0)

    // Warna Novu RH Tech
    val Navy: Color get() = Color(0xFF0A2540)
    val LightBlue: Color get() = if (museDarkTheme) Color(0xFF1B2B45) else Color(0xFFDCE9F7)

    // Borders
    val BorderSubtle: Color get() = if (museDarkTheme) Color(0xFF26314A) else Color(0xFFE7EBF3)
    val BorderStrong: Color get() = if (museDarkTheme) Color(0xFF3A4763) else Color(0xFFD2D8E4)

    // Text hierarchy (WCAG AA+ on White & Ice Canvas)
    val TextPrimary: Color get() = if (museDarkTheme) Color(0xFFF5F6F8) else Color(0xFF141519)
    val TextSecondary: Color get() = if (museDarkTheme) Color(0xFFA8B0BC) else Color(0xFF565C6B)
    val TextMuted: Color get() = if (museDarkTheme) Color(0xFF7D8592) else Color(0xFF6B7282)

    // Primary Cobalt Accent (matching reference Cards / Overview blue)
    val Accent: Color get() = Color(0xFF2D7FF9)
    val AccentSoft: Color get() = if (museDarkTheme) Color(0xFF16273F) else Color(0xFFEAF2FF)
    val AccentBorder: Color get() = if (museDarkTheme) Color(0xFF2B4A75) else Color(0xFFC2DAFE)
    val AccentText: Color get() = if (museDarkTheme) Color(0xFF8FBFFF) else Color(0xFF1657B8)
    val InkOnAccent: Color get() = Color(0xFFFFFFFF)

    // Clean light bottom nav bar
    val NavBarBg: Color get() = if (museDarkTheme) Color(0xFF111827) else Color(0xFFFFFFFF)
    val NavIconActive: Color get() = if (museDarkTheme) Color(0xFFF5F6F8) else Color(0xFF141519)
    val NavIconInactive: Color get() = if (museDarkTheme) Color(0xFF6B7282) else Color(0xFF8C93A4)

    // Semantic status tokens
    val StatusLive: Color get() = Color(0xFF189E68)
    val StatusLiveBg: Color get() = if (museDarkTheme) Color(0xFF0F2E22) else Color(0xFFE6F7F0)
    val StatusLiveText: Color get() = if (museDarkTheme) Color(0xFF5ED3A0) else Color(0xFF0E6E47)

    val StatusInfo: Color get() = Color(0xFF2D7FF9)
    val StatusInfoBg: Color get() = if (museDarkTheme) Color(0xFF16273F) else Color(0xFFEAF2FF)
    val StatusInfoText: Color get() = if (museDarkTheme) Color(0xFF8FBFFF) else Color(0xFF1657B8)

    val StatusDanger: Color get() = Color(0xFFE03E59)
    val StatusDangerBg: Color get() = if (museDarkTheme) Color(0xFF3A1620) else Color(0xFFFDECEF)
    val StatusDangerText: Color get() = if (museDarkTheme) Color(0xFFF08AA0) else Color(0xFFA31B33)

    // Chart capsule accents
    val BarViolet: Color get() = Color(0xFF8B6CF6)
    val BarBlue: Color get() = Color(0xFF2D7FF9)
    val BarOlive: Color get() = Color(0xFF22B07D)
    val BarOchre: Color get() = Color(0xFFF2994A)
    val BarOrange: Color get() = Color(0xFF2D7FF9)

    // Dark WebView workspace overlay tokens
    val ObsidianBg: Color get() = Color(0xFF0B0D0F)
    val SurfaceGlass: Color get() = Color(0xF0141619)
    val SurfaceElevated: Color get() = Color(0xFF1C1F24)
    val SurfaceHigh: Color get() = Color(0xFF242830)
    val WorkspaceBorder: Color get() = Color(0xFF313742)
    val WorkspaceTextPrimary: Color get() = Color(0xFFF5F6F8)
    val WorkspaceTextSecondary: Color get() = Color(0xFFA8B0BC)
    val WorkspaceTextMuted: Color get() = Color(0xFF7D8592)
}

private val MuseEditorialColorScheme = lightColorScheme(
    primary = MuseColors.Accent,
    onPrimary = Color.White,
    primaryContainer = MuseColors.AccentSoft,
    onPrimaryContainer = MuseColors.AccentText,
    secondary = MuseColors.StatusLive,
    onSecondary = Color.White,
    background = MuseColors.CanvasBg,
    onBackground = MuseColors.TextPrimary,
    surface = MuseColors.SurfaceWhite,
    onSurface = MuseColors.TextPrimary,
    surfaceVariant = MuseColors.SurfaceSoft,
    onSurfaceVariant = MuseColors.TextSecondary,
    outline = MuseColors.BorderSubtle,
    error = MuseColors.StatusDanger,
    onError = Color.White
)

val MuseTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = Poppins,
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        lineHeight = 38.sp,
        letterSpacing = (-1.0).sp,
        fontFeatureSettings = "tnum"
    ),
    headlineSmall = TextStyle(
        fontFamily = Poppins,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 27.sp,
        letterSpacing = (-0.5).sp
    ),
    titleMedium = TextStyle(
        fontFamily = Poppins,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontFeatureSettings = "tnum"
    ),
    titleSmall = TextStyle(
        fontFamily = Poppins,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontFeatureSettings = "tnum"
    ),
    bodyMedium = TextStyle(
        fontFamily = Poppins,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontFamily = Poppins,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp,
        fontFeatureSettings = "tnum"
    ),
    labelLarge = TextStyle(
        fontFamily = Poppins,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = Poppins,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontFeatureSettings = "tnum"
    )
)

private val MuseEditorialDarkColorScheme = darkColorScheme(
    primary = MuseColors.Accent,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF16273F),
    onPrimaryContainer = Color(0xFF8FBFFF),
    secondary = MuseColors.StatusLive,
    onSecondary = Color.White,
    background = Color(0xFF0B1220),
    onBackground = Color(0xFFF5F6F8),
    surface = Color(0xFF111827),
    onSurface = Color(0xFFF5F6F8),
    surfaceVariant = Color(0xFF1B2436),
    onSurfaceVariant = Color(0xFFA8B0BC),
    outline = Color(0xFF26314A),
    error = MuseColors.StatusDanger,
    onError = Color.White
)

@Composable
fun MuseVaultTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    setMuseDarkTheme(darkTheme)
    MaterialTheme(
        colorScheme = if (darkTheme) MuseEditorialDarkColorScheme else MuseEditorialColorScheme,
        typography = MuseTypography,
        content = content
    )
}

@Composable
fun MonitorCanvasBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MuseColors.CanvasBg),
        content = content
    )
}

@Composable
fun EditorialCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    containerColor: Color = MuseColors.SurfaceWhite,
    borderColor: Color = MuseColors.BorderSubtle,
    borderWidth: Dp = 1.dp,
    shadowElevation: Dp = 0.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier,
            shape = shape,
            color = containerColor,
            border = BorderStroke(borderWidth, borderColor),
            shadowElevation = shadowElevation,
            content = content
        )
    } else {
        Surface(
            modifier = modifier,
            shape = shape,
            color = containerColor,
            border = BorderStroke(borderWidth, borderColor),
            shadowElevation = shadowElevation,
            content = content
        )
    }
}

fun avatarPresetVector(preset: AvatarIconPreset): ImageVector? = when (preset) {
    AvatarIconPreset.INITIALS -> null
    AvatarIconPreset.PERSON -> Icons.Rounded.Person
    AvatarIconPreset.HEADPHONES -> Icons.Rounded.Headphones
    AvatarIconPreset.WORK -> Icons.Rounded.WorkOutline
    AvatarIconPreset.CODE -> Icons.Rounded.Code
    AvatarIconPreset.FACE -> Icons.Rounded.Face
    AvatarIconPreset.BOLT -> Icons.Rounded.Bolt
}

@Composable
fun AccountAvatar(
    account: MuseAccount,
    size: Dp = 46.dp,
    showLiveDot: Boolean = false,
    modifier: Modifier = Modifier
) {
    val bitmap = remember(account.avatarPath) {
        account.avatarPath?.takeIf { File(it).exists() }?.let { path ->
            runCatching { BitmapFactory.decodeFile(path)?.asImageBitmap() }.getOrNull()
        }
    }
    val iconVector = avatarPresetVector(AvatarIconPreset.fromId(account.avatarIconId))

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = "Avatar ${account.label}",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .border(1.5.dp, account.accentColor.copy(alpha = 0.45f), CircleShape)
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(account.accentColor.copy(alpha = 0.14f))
                    .border(1.dp, account.accentColor.copy(alpha = 0.30f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (iconVector != null) {
                    Icon(
                        imageVector = iconVector,
                        contentDescription = "Avatar ${account.label}",
                        tint = account.accentColor,
                        modifier = Modifier.size(size * 0.48f)
                    )
                } else {
                    Text(
                        text = account.initials,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = (size.value * 0.33f).sp
                        ),
                        color = account.accentColor
                    )
                }
            }
        }

        if (showLiveDot) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(13.dp)
                    .clip(CircleShape)
                    .background(MuseColors.SurfaceWhite)
                    .padding(2.dp)
                    .clip(CircleShape)
                    .background(MuseColors.StatusLive)
            )
        }
    }
}
