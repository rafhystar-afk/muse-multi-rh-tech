package id.rhtech.musemulti

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material3.Icon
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
 * Sistem desain v3 (dari awal, referensi Novu Interface Co.):
 * latar abu-abu sangat muda, kartu putih bersudut besar + bayangan
 * lembut, navy #0A2540 untuk kartu hero / tombol utama / tab aktif,
 * biru muda #DCE9F7 untuk kartu ringkasan dan lingkaran ikon, teks
 * hitam + abu-abu. Font Poppins (OFL) — padanan terdekat font di
 * gambar referensi (nama persisnya tidak dapat dikenali dari gambar).
 * Tidak ada lagi gaya Sticker Pop / alpha.12 / alpha.13-22 di sini.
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
    modifier: Modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
) {
    val colors = palette(dark)
    Column(
        modifier.then(Modifier.fillMaxWidth())
    ) {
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

/** Kartu hero navy (gaya kartu "Your Next Appointment" di referensi):
 *  isi putih / biru muda di atas navy. */
@Composable
fun NavyHeroCard(
    dark: Boolean,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val colors = palette(dark)
    Surface(
        modifier = modifier.then(
            if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
        ),
        shape = RoundedCornerShape(24.dp),
        color = colors.navyCard,
        contentColor = Color.White,
        shadowElevation = 6.dp
    ) {
        Box(Modifier.padding(18.dp)) { content() }
    }
}

/** Kartu ringkasan biru muda (gaya "Health Overview" di referensi). */
@Composable
fun LightBlueCard(
    dark: Boolean,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val colors = palette(dark)
    Surface(
        modifier = modifier.then(
            if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
        ),
        shape = RoundedCornerShape(24.dp),
        color = colors.lightBlue,
        contentColor = colors.ink,
        shadowElevation = 2.dp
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

/** Indikator dot-matrix RAM (ide umum dari referensi; digambar bersih):
 *  15 titik; yang terisi = persen terpakai. */
@Composable
fun DotMatrixIndicator(dark: Boolean, percent: Int, dots: Int = 15) {
    val colors = palette(dark)
    val filled = ((percent.coerceIn(0, 100)) * dots + 50) / 100
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        repeat(dots) { index ->
            Box(
                Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(if (index < filled) colors.navy else colors.line)
            )
        }
    }
}

/** Campur warna dengan warna lain (0 = warna asal, 1 = warna campur). */
private fun Color.mixed(with: Color, fraction: Float): Color = Color(
    red = red + (with.red - red) * fraction,
    green = green + (with.green - green) * fraction,
    blue = blue + (with.blue - blue) * fraction,
    alpha = alpha
)

/** Gradien kartu deck per warna agent (ide umum dari referensi;
 *  digambar bersih): terang -> warna agent -> gelap, diagonal. */
fun accentGradient(accentId: String): List<Color> {
    val base = accentColor(accentId)
    return listOf(
        base.mixed(Color.White, 0.22f),
        base,
        base.mixed(Color.Black, 0.25f)
    )
}

/** Grid dot-matrix 5 kolom x 3 baris (gaya kolom "Performa &
 *  Koneksi" di referensi): terisi dari kiri atas, persen terpakai. */
@Composable
fun DotMatrixGrid(
    dark: Boolean,
    percent: Int,
    columns: Int = 5,
    rows: Int = 3
) {
    val colors = palette(dark)
    val total = columns * rows
    val filled = ((percent.coerceIn(0, 100)) * total + 50) / 100
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(rows) { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                repeat(columns) { col ->
                    val index = row * columns + col
                    Box(
                        Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(
                                if (index < filled) colors.cobalt else colors.line
                            )
                    )
                }
            }
        }
    }
}

/** Grafik batang kapsul 7 hari (gaya referensi): semua batang sama
 *  tinggi, nilai tampil sebagai pil di dalam bawah batang; hari ini
 *  biru kobalt, hari lain abu-abu terang, label hari di bawah. */
@Composable
fun CapsuleBarChart(
    dark: Boolean,
    values: List<Pair<String, Int>>,
    todayIndex: Int
) {
    val colors = palette(dark)
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.Bottom
    ) {
        values.forEachIndexed { index, (label, count) ->
            val today = index == todayIndex
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    Modifier
                        .width(30.dp)
                        .height(140.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (today) colors.cobalt else colors.line),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Box(
                        Modifier
                            .padding(bottom = 6.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(
                                if (today) Color.White.copy(alpha = 0.28f)
                                else colors.card
                            )
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            count.toString(),
                            color = if (today) Color.White else colors.muted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            style = tabularStyle
                        )
                    }
                }
                Text(
                    label,
                    color = if (today) colors.ink else colors.muted,
                    fontSize = 11.sp,
                    fontWeight = if (today) FontWeight.Bold else FontWeight.Normal
                )
            }
        }
    }
}

/** Ubin angka ringkas (gaya "Tab RAM n/N" di referensi): label kecil
 *  di atas, angka besar berwarna di bawah, ikon opsional. */
@Composable
fun StatTile(
    dark: Boolean,
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color? = null,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null
) {
    val colors = palette(dark)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = colors.lightBlue
    ) {
        Column(
            Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(label, color = colors.muted, fontSize = 11.sp, maxLines = 1)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (icon != null) {
                    Icon(
                        icon,
                        contentDescription = null,
                        tint = valueColor ?: colors.ink,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    value,
                    color = valueColor ?: colors.ink,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    style = tabularStyle
                )
            }
        }
    }
}
