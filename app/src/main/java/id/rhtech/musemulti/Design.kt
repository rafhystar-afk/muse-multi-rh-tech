package id.rhtech.musemulti

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class Palette(
    val canvas: Color,
    val card: Color,
    val ink: Color,
    val muted: Color,
    val line: Color,
    val blue: Color,
    val yellow: Color,
    val green: Color,
    val red: Color,
    val softBlue: Color,
    val softYellow: Color,
    val softGreen: Color,
    val softRed: Color,
    val amberText: Color
)

fun palette(dark: Boolean): Palette = if (dark) {
    Palette(
        canvas = Color(0xFF06101E),
        card = Color(0xFF0D1B2E),
        ink = Color(0xFFF8FAFC),
        muted = Color(0xFFA8B3C7),
        line = Color(0xFF334155),
        blue = Color(0xFF38BDF8),
        yellow = Color(0xFFFACC15),
        green = Color(0xFF34D399),
        red = Color(0xFFFB7185),
        softBlue = Color(0xFF12314D),
        softYellow = Color(0xFF3A3212),
        softGreen = Color(0xFF0C2E21),
        softRed = Color(0xFF3B1116),
        amberText = Color(0xFFFBBF24)
    )
} else {
    Palette(
        canvas = Color.White,
        card = Color.White,
        ink = Color(0xFF111827),
        muted = Color(0xFF64748B),
        line = Color(0xFF111827),
        blue = Color(0xFF0284C7),
        yellow = Color(0xFFFACC15),
        green = Color(0xFF059669),
        red = Color(0xFFDC2626),
        softBlue = Color(0xFFE0F2FE),
        softYellow = Color(0xFFFEF9C3),
        softGreen = Color(0xFFD1FAE5),
        softRed = Color(0xFFFEE2E2),
        amberText = Color(0xFF92400E)
    )
}

@Composable
fun RhTheme(dark: Boolean, content: @Composable () -> Unit) {
    val colors = palette(dark)
    MaterialTheme(
        colorScheme = if (dark) {
            darkColorScheme(
                primary = colors.blue,
                background = colors.canvas,
                surface = colors.card,
                onBackground = colors.ink,
                onSurface = colors.ink
            )
        } else {
            lightColorScheme(
                primary = colors.blue,
                background = colors.canvas,
                surface = colors.card,
                onBackground = colors.ink,
                onSurface = colors.ink
            )
        },
        content = content
    )
}

/** Header alpha.12/alpha.21: judul selalu "MULTI MUSE.AI" di SEMUA halaman,
 *  subtitle "by RH TECH • N akun" di Akun dan nama halaman di halaman lain.
 *  Logo 42dp, judul 19sp, tombol refresh & tema 38dp, tanpa baris LIVE. */
@Composable
fun AppHeader(
    dark: Boolean,
    title: String,
    subtitle: String,
    onToggleTheme: () -> Unit,
    onRefresh: (() -> Unit)? = null
) {
    val colors = palette(dark)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.canvas)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            painter = painterResource(R.drawable.logo_multi_muse_ai),
            contentDescription = "Logo Muse Multi RH Tech",
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(10.dp))
                .border(1.5.dp, colors.line, RoundedCornerShape(10.dp))
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                title,
                color = colors.ink,
                fontSize = 19.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1
            )
            if (subtitle.isNotBlank()) {
                Text(subtitle, color = colors.muted, fontSize = 12.sp, maxLines = 1)
            }
        }
        if (onRefresh != null) {
            RoundIconButton(dark, "Muat ulang", onRefresh) {
                Icon(Icons.Filled.Refresh, contentDescription = "Muat ulang")
            }
            Spacer(Modifier.width(8.dp))
        }
        RoundIconButton(dark, "Ganti tema", onToggleTheme) {
            Icon(
                if (dark) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                contentDescription = if (dark) "Mode terang" else "Mode gelap"
            )
        }
    }
}

@Composable
fun RoundIconButton(
    dark: Boolean,
    description: String,
    onClick: () -> Unit,
    icon: @Composable () -> Unit
) {
    val colors = palette(dark)
    Surface(
        modifier = Modifier.size(38.dp),
        shape = CircleShape,
        color = colors.card,
        contentColor = colors.ink,
        border = BorderStroke(1.5.dp, colors.line),
        shadowElevation = 2.dp
    ) {
        IconButton(onClick = onClick, modifier = Modifier.size(38.dp)) { icon() }
    }
}

@Composable
fun StickerCard(
    dark: Boolean,
    modifier: Modifier = Modifier,
    fill: Color? = null,
    borderColor: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val colors = palette(dark)
    Box(modifier = modifier) {
        Box(
            Modifier
                .matchParentSize()
                .offset(x = 3.dp, y = 3.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(colors.line.copy(alpha = if (dark) 0.55f else 0.16f))
        )
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
            shape = RoundedCornerShape(18.dp),
            color = fill ?: colors.card,
            contentColor = colors.ink,
            border = BorderStroke(1.5.dp, borderColor ?: colors.line)
        ) {
            Box(Modifier.padding(14.dp)) { content() }
        }
    }
}

/** Kartu StickerCard dengan strip tepi kiri 4dp warna agent (alpha.12):
 *  dipakai kartu akun di halaman Akun dan kartu agent di halaman Peserta. */
@Composable
fun AccentStripeCard(
    dark: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Row(modifier.height(IntrinsicSize.Max)) {
        Box(
            Modifier
                .width(4.dp)
                .fillMaxHeight()
                .clip(RoundedCornerShape(topStart = 18.dp, bottomStart = 18.dp))
                .background(accent)
        )
        StickerCard(dark, modifier = Modifier.weight(1f), onClick = onClick) {
            content()
        }
    }
}

@Composable
fun SectionBanner(
    dark: Boolean,
    fill: Color,
    text: String,
    onClick: (() -> Unit)? = null
) {
    StickerCard(dark, fill = fill, onClick = onClick) {
        Text(
            text,
            color = palette(dark).ink,
            fontWeight = FontWeight.Black,
            fontSize = 15.sp
        )
    }
}

@Composable
fun PrimaryAction(
    dark: Boolean,
    text: String,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val colors = palette(dark)
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth().height(48.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.blue,
            contentColor = Color.White,
            disabledContainerColor = colors.muted.copy(alpha = 0.35f)
        ),
        border = BorderStroke(1.5.dp, colors.line)
    ) {
        Text(text, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun SecondaryAction(
    dark: Boolean,
    text: String,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val colors = palette(dark)
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth().height(46.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.card,
            contentColor = colors.ink,
            disabledContainerColor = colors.muted.copy(alpha = 0.25f)
        ),
        border = BorderStroke(1.5.dp, colors.line)
    ) {
        Text(text, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun TextFieldBox(
    dark: Boolean,
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    password: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
    supporting: String? = null
) {
    val colors = palette(dark)
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        supportingText = supporting?.let { { Text(it) } },
        modifier = modifier.fillMaxWidth(),
        singleLine = singleLine,
        minLines = if (singleLine) 1 else 3,
        visualTransformation = if (password) {
            PasswordVisualTransformation()
        } else {
            VisualTransformation.None
        },
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = colors.ink,
            unfocusedTextColor = colors.ink,
            focusedBorderColor = colors.blue,
            unfocusedBorderColor = colors.line,
            focusedLabelColor = colors.blue,
            unfocusedLabelColor = colors.muted,
            cursorColor = colors.blue,
            focusedContainerColor = colors.card,
            unfocusedContainerColor = colors.card
        )
    )
}

@Composable
fun SectionTitle(dark: Boolean, text: String, note: String? = null) {
    val colors = palette(dark)
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(text, color = colors.ink, fontSize = 17.sp, fontWeight = FontWeight.Black)
        if (!note.isNullOrBlank()) {
            Text(note, color = colors.muted, fontSize = 13.sp)
        }
    }
}

fun accentColor(accentId: String): Color = when (accentId) {
    "emerald" -> Color(0xFF10B981)
    "sky" -> Color(0xFF0EA5E9)
    "amber_dark" -> Color(0xFFF59E0B)
    "gold" -> Color(0xFFEAB308)
    "amber" -> Color(0xFFF6B531)
    "coral" -> Color(0xFFF4768B)
    "lavender" -> Color(0xFF4F49C4)
    "orange" -> Color(0xFFF59A5B)
    "cyan" -> Color(0xFF0284C7)
    "abu" -> Color(0xFF6B7280)
    "cokelat" -> Color(0xFF8A5D3B)
    "zaitun" -> Color(0xFF687A3D)
    "merah" -> Color(0xFFDC2626)
    else -> Color(0xFF2A7566)
}

fun accentHex(accentId: String): String = when (accentId) {
    "emerald" -> "#10B981"
    "sky" -> "#0EA5E9"
    "amber_dark" -> "#F59E0B"
    "gold" -> "#EAB308"
    "amber" -> "#F6B531"
    "coral" -> "#F4768B"
    "lavender" -> "#4F49C4"
    "orange" -> "#F59A5B"
    "cyan" -> "#0284C7"
    "abu" -> "#6B7280"
    "cokelat" -> "#8A5D3B"
    "zaitun" -> "#687A3D"
    "merah" -> "#DC2626"
    else -> "#2A7566"
}

val accentChoices = listOf(
    "mint" to "Teal",
    "emerald" to "Emerald",
    "sky" to "Langit",
    "amber_dark" to "Amber",
    "gold" to "Emas",
    "coral" to "Merah muda",
    "lavender" to "Ungu",
    "orange" to "Oranye",
    "cyan" to "Biru",
    "merah" to "Merah",
    "abu" to "Abu-abu"
)

fun parseHexColor(value: String, fallback: Color): Color {
    val clean = value.trim().removePrefix("#")
    if (clean.length != 6) return fallback
    return runCatching { Color(("FF$clean").toLong(16)) }.getOrDefault(fallback)
}
