package id.rhtech.musemulti

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Sistem desain v3 (dari awal, referensi Novu Interface Co.) — port dari
 * Design.kt kode bersih (v3.0.0-alpha.1-5): latar abu-abu sangat muda,
 * kartu putih bersudut besar + bayangan lembut, navy #0A2540 untuk kartu
 * hero / tombol utama / tab aktif, biru muda #DCE9F7 untuk kartu
 * ringkasan dan lingkaran ikon, teks hitam + abu-abu. Font Poppins
 * (OFL). Dipakai halaman tim (Ruang Kerja, Tugas, Profil Owner,
 * Peserta, detail agent); Beranda/Monitor/Sesi memakai tema peraja
 * (MuseColors) yang paletnya sudah sepadan.
 */

val Poppins = FontFamily(
    Font(R.font.poppins_regular, FontWeight.Normal),
    Font(R.font.poppins_medium, FontWeight.Medium),
    Font(R.font.poppins_semibold, FontWeight.SemiBold),
    Font(R.font.poppins_bold, FontWeight.Bold)
)

/** Token kerapihan v3.0.0-alpha.4 (prinsip editorial peraja; warna dan
 *  font tetap v3): gutter halaman 16dp, jarak antar seksi 16dp,
 *  jarak antar kartu 12dp. Dipakai seragam di semua halaman. */
val PageGutter = 16.dp
val SectionSpace = 16.dp
val CardSpace = 12.dp

/** Angka tabular: semua digit sama lebar, jadi angka kuota dan
 *  statistik tidak bergeser saat nilainya berubah. */
val tabularStyle = TextStyle(fontFeatureSettings = "tnum")

data class Palette(
    val canvas: Color,
    val card: Color,
    val ink: Color,
    val muted: Color,
    val line: Color,
    val navy: Color,
    val navyCard: Color,
    val lightBlue: Color,
    val accentBlue: Color,
    val cobalt: Color,
    val green: Color,
    val red: Color,
    val amber: Color,
    val softGreen: Color,
    val softRed: Color,
    val softAmber: Color,
    val yellow: Color
)

fun palette(dark: Boolean): Palette = if (dark) {
    Palette(
        canvas = Color(0xFF0A1626),
        card = Color(0xFF122238),
        ink = Color(0xFFF8FAFC),
        muted = Color(0xFF9DB0C4),
        line = Color(0xFF22344E),
        navy = Color(0xFF2A5A8A),
        navyCard = Color(0xFF14324F),
        lightBlue = Color(0xFF182C46),
        accentBlue = Color(0xFF8FBCEA),
        cobalt = Color(0xFF5B9BF5),
        green = Color(0xFF34D399),
        red = Color(0xFFFB7185),
        amber = Color(0xFFFBBF24),
        softGreen = Color(0xFF0C2E21),
        softRed = Color(0xFF3B1116),
        softAmber = Color(0xFF3A2E10),
        yellow = Color(0xFFEAB308)
    )
} else {
    Palette(
        canvas = Color(0xFFF2F5F8),
        card = Color.White,
        ink = Color(0xFF101828),
        muted = Color(0xFF667085),
        line = Color(0xFFE4E9F0),
        navy = Color(0xFF0A2540),
        navyCard = Color(0xFF0A2540),
        lightBlue = Color(0xFFDCE9F7),
        accentBlue = Color(0xFF8FBCEA),
        cobalt = Color(0xFF2D7FF9),
        green = Color(0xFF059669),
        red = Color(0xFFDC2626),
        amber = Color(0xFFB45309),
        softGreen = Color(0xFFD1FAE5),
        softRed = Color(0xFFFEE2E2),
        softAmber = Color(0xFFFEF3C7),
        yellow = Color(0xFFEAB308)
    )
}

private fun novuTypography(): Typography {
    val base = Typography()
    return Typography(
        displayLarge = base.displayLarge.copy(fontFamily = Poppins),
        displayMedium = base.displayMedium.copy(fontFamily = Poppins),
        displaySmall = base.displaySmall.copy(fontFamily = Poppins),
        headlineLarge = base.headlineLarge.copy(fontFamily = Poppins),
        headlineMedium = base.headlineMedium.copy(fontFamily = Poppins),
        headlineSmall = base.headlineSmall.copy(fontFamily = Poppins),
        titleLarge = base.titleLarge.copy(fontFamily = Poppins),
        titleMedium = base.titleMedium.copy(fontFamily = Poppins),
        titleSmall = base.titleSmall.copy(fontFamily = Poppins),
        bodyLarge = base.bodyLarge.copy(fontFamily = Poppins),
        bodyMedium = base.bodyMedium.copy(fontFamily = Poppins),
        bodySmall = base.bodySmall.copy(fontFamily = Poppins),
        labelLarge = base.labelLarge.copy(fontFamily = Poppins),
        labelMedium = base.labelMedium.copy(fontFamily = Poppins),
        labelSmall = base.labelSmall.copy(fontFamily = Poppins)
    )
}

@Composable
fun RhTheme(dark: Boolean, content: @Composable () -> Unit) {
    val colors = palette(dark)
    MaterialTheme(
        colorScheme = if (dark) {
            darkColorScheme(
                primary = colors.navy,
                background = colors.canvas,
                surface = colors.card,
                onBackground = colors.ink,
                onSurface = colors.ink
            )
        } else {
            lightColorScheme(
                primary = colors.navy,
                background = colors.canvas,
                surface = colors.card,
                onBackground = colors.ink,
                onSurface = colors.ink
            )
        },
        typography = novuTypography(),
        content = content
    )
}

/** Judul halaman gaya referensi: judul besar tebal + subtitle abu-abu,
 *  tanpa logo dan tanpa tombol header. Padding horizontal mengikuti
 *  gutter halaman (16dp); bila dipakai di dalam LazyColumn yang
 *  sudah punya gutter, pemanggil mengoper modifier tanpa padding
 *  horizontal agar judul tidak menjorok dua kali. */
@Composable
fun PageTitle(
    dark: Boolean,
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
    // Slot aksi di kanan judul (v3.0.0-alpha.11): mis. gerigi kecil
    // "Pengaturan Ruang Kerja". Kosong = tampilan lama, judul penuh.
    actions: @Composable RowScope.() -> Unit = {}
) {
    val colors = palette(dark)
    Row(
        modifier.then(Modifier.fillMaxWidth()),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                title,
                color = colors.ink,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, color = colors.muted, fontSize = 13.sp, maxLines = 1)
            }
        }
        actions()
    }
}

/** Kartu putih bersudut besar + bayangan lembut (gaya referensi).
 *  Tanpa bingkai hitam tebal dan tanpa bayangan offset stiker. */
@Composable
fun NovuCard(
    dark: Boolean,
    modifier: Modifier = Modifier,
    fill: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val colors = palette(dark)
    Surface(
        modifier = modifier.then(
            if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
        ),
        shape = RoundedCornerShape(24.dp),
        color = fill ?: colors.card,
        contentColor = colors.ink,
        shadowElevation = 4.dp
    ) {
        Box(Modifier.padding(16.dp)) { content() }
    }
}

/** Pil status kecil (teks tebal di atas isi berwarna lembut). */
@Composable
fun Pill(dark: Boolean, text: String, fill: Color, ink: Color) {
    Text(
        text,
        color = ink,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        modifier = Modifier
            .background(fill, RoundedCornerShape(999.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    )
}

/** Bilah kuota: label + persen + bilah membulat. Warna: >=90% merah,
 *  >=70% oranye, selebihnya hijau/navy. */
@Composable
fun QuotaBar(
    dark: Boolean,
    label: String,
    percent: Int,
    resetText: String? = null
) {
    val colors = palette(dark)
    val barColor = when {
        percent >= 90 -> colors.red
        percent >= 70 -> colors.amber
        else -> colors.green
    }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                label,
                color = colors.muted,
                fontSize = 12.sp,
                modifier = Modifier.weight(1f)
            )
            Text(
                "$percent% terpakai",
                color = colors.ink,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                style = tabularStyle
            )
        }
        LinearProgressIndicator(
            progress = { (percent.coerceIn(0, 100)) / 100f },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(999.dp)),
            color = barColor,
            trackColor = colors.line
        )
        if (!resetText.isNullOrBlank()) {
            Text(resetText, color = colors.muted, fontSize = 11.sp)
        }
    }
}

/** Tombol utama navy (gaya "Book Consultation" di referensi):
 *  penuh lebar, 52dp, sudut 16dp, teks putih tebal. */
@Composable
fun NavyButton(
    dark: Boolean,
    text: String,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val colors = palette(dark)
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth().height(52.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.navy,
            contentColor = Color.White,
            disabledContainerColor = colors.muted.copy(alpha = 0.35f)
        )
    ) {
        Text(text, fontWeight = FontWeight.Bold, fontSize = 16.sp)
    }
}

/** Tombol sekunder: kartu putih dengan bingkai lembut. */
@Composable
fun GhostButton(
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
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.card,
            contentColor = colors.ink,
            disabledContainerColor = colors.muted.copy(alpha = 0.25f)
        ),
        border = BorderStroke(1.dp, colors.line)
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
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = colors.ink,
            unfocusedTextColor = colors.ink,
            focusedBorderColor = colors.navy,
            unfocusedBorderColor = colors.line,
            focusedLabelColor = colors.navy,
            unfocusedLabelColor = colors.muted,
            cursorColor = colors.navy,
            focusedContainerColor = colors.card,
            unfocusedContainerColor = colors.card
        )
    )
}

@Composable
fun SectionTitle(dark: Boolean, text: String, note: String? = null) {
    val colors = palette(dark)
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(text, color = colors.ink, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        if (!note.isNullOrBlank()) {
            Text(note, color = colors.muted, fontSize = 13.sp)
        }
    }
}

/** Avatar lingkaran inisial warna agent (tanpa bingkai hitam). */
@Composable
fun AvatarBadge(text: String, color: Color, size: Int = 46) {
    Box(
        Modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(color)
            .border(2.dp, Color.White.copy(alpha = 0.65f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text.ifBlank { "M" },
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = (size / 3).sp
        )
    }
}

/** Lencana merah kecil berisi angka (pesan belum dibaca / persetujuan). */
@Composable
fun CountBadge(count: Int) {
    if (count <= 0) return
    Box(
        Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(Color(0xFFDC2626))
            .padding(horizontal = 6.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            if (count > 99) "99+" else count.toString(),
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

/** Warna agent dari ID aksen. ID mengikuti AccentPreset basis peraja
 *  (emerald/oranye, mint/teal, cyan, lavender, coral, amber) agar
 *  warna anggota Ruang Kerja sama dengan warna kartu deck Beranda. */
fun accentColor(accentId: String): Color = when (accentId) {
    "emerald" -> Color(0xFFEC6619)
    "mint" -> Color(0xFF1F9D55)
    "cyan" -> Color(0xFF2F7CF6)
    "lavender" -> Color(0xFF7C5CFC)
    "coral" -> Color(0xFFD9538F)
    "amber" -> Color(0xFFB87314)
    "sky" -> Color(0xFF0EA5E9)
    "amber_dark" -> Color(0xFFF59E0B)
    "gold" -> Color(0xFFEAB308)
    "orange" -> Color(0xFFF59A5B)
    "abu" -> Color(0xFF6B7280)
    "cokelat" -> Color(0xFF8A5D3B)
    "zaitun" -> Color(0xFF687A3D)
    "merah" -> Color(0xFFDC2626)
    else -> Color(0xFF2A7566)
}

fun accentHex(accentId: String): String = when (accentId) {
    "emerald" -> "#EC6619"
    "mint" -> "#1F9D55"
    "cyan" -> "#2F7CF6"
    "lavender" -> "#7C5CFC"
    "coral" -> "#D9538F"
    "amber" -> "#B87314"
    "sky" -> "#0EA5E9"
    "amber_dark" -> "#F59E0B"
    "gold" -> "#EAB308"
    "orange" -> "#F59A5B"
    "abu" -> "#6B7280"
    "cokelat" -> "#8A5D3B"
    "zaitun" -> "#687A3D"
    "merah" -> "#DC2626"
    else -> "#2A7566"
}

val accentChoices = listOf(
    "emerald" to "Oranye",
    "mint" to "Teal",
    "cyan" to "Biru",
    "lavender" to "Ungu",
    "coral" to "Merah muda",
    "amber" to "Ochre",
    "sky" to "Langit",
    "amber_dark" to "Amber",
    "gold" to "Emas",
    "orange" to "Oranye terang",
    "merah" to "Merah",
    "abu" to "Abu-abu"
)

fun parseHexColor(value: String, fallback: Color): Color {
    val clean = value.trim().removePrefix("#")
    if (clean.length != 6) return fallback
    return runCatching { Color(("FF$clean").toLong(16)) }.getOrDefault(fallback)
}

/** Format durasi sesi total, contoh: "2j 15m", "45m", "30d". */
fun formatSessionDuration(totalSeconds: Long): String {
    val minutes = totalSeconds / 60
    return when {
        minutes < 1 -> "baru saja"
        minutes < 60 -> "${minutes}m"
        minutes < 60 * 24 -> "${minutes / 60}j ${minutes % 60}m"
        else -> "${minutes / (60 * 24)}h"
    }
}

fun formatMb(mb: Long): String = if (mb >= 1024) {
    String.format("%.1f GB", mb / 1024.0)
} else {
    "$mb MB"
}
