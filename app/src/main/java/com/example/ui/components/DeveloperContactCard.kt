package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.ui.theme.InstagramPink
import com.example.ui.theme.InstagramViolet
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.TextMuted
import com.example.ui.theme.WhatsAppGreen
import com.example.util.BarcodeActionHelper

@Composable
fun DeveloperContactCard(modifier: Modifier = Modifier) {
    val context = LocalContext.current

    LiquidGlassCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        contentPadding = PaddingValues(18.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // RTL top-right sky-blue header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Start
            ) {
                Text(
                    text = "للتواصل مع المطور",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = SkyCyan
                )
            }

            Spacer(Modifier.height(16.dp))

            // Visual Left = WhatsApp (green border/glow), Visual Right = Instagram (pink/violet border/glow)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left Button: WhatsApp
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .minimumInteractiveComponentSize()
                                .drawBehind {
                                    drawCircle(
                                        brush = Brush.radialGradient(
                                            colors = listOf(
                                                WhatsAppGreen.copy(alpha = 0.28f),
                                                Color.Transparent
                                            )
                                        ),
                                        radius = size.maxDimension * 0.72f
                                    )
                                }
                                .clip(RoundedCornerShape(18.dp))
                                .background(Color(0xFF0E2320).copy(alpha = 0.65f))
                                .border(
                                    width = 1.2.dp,
                                    color = WhatsAppGreen.copy(alpha = 0.70f),
                                    shape = RoundedCornerShape(18.dp)
                                )
                                .clickable {
                                    BarcodeActionHelper.openUrl(context, "https://wa.me/9647746088000")
                                }
                                .testTag("developer_whatsapp_button")
                                .semantics { contentDescription = "WhatsApp +9647746088000" },
                            contentAlignment = Alignment.Center
                        ) {
                            WhatsAppGlyph(modifier = Modifier.size(30.dp))
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "واتساب",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }

                    Spacer(Modifier.width(24.dp))

                    // Right Button: Instagram
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .minimumInteractiveComponentSize()
                                .drawBehind {
                                    drawCircle(
                                        brush = Brush.radialGradient(
                                            colors = listOf(
                                                InstagramPink.copy(alpha = 0.28f),
                                                InstagramViolet.copy(alpha = 0.14f),
                                                Color.Transparent
                                            )
                                        ),
                                        radius = size.maxDimension * 0.72f
                                    )
                                }
                                .clip(RoundedCornerShape(18.dp))
                                .background(Color(0xFF231126).copy(alpha = 0.65f))
                                .border(
                                    width = 1.2.dp,
                                    brush = Brush.linearGradient(
                                        listOf(
                                            InstagramPink.copy(alpha = 0.80f),
                                            InstagramViolet.copy(alpha = 0.70f)
                                        )
                                    ),
                                    shape = RoundedCornerShape(18.dp)
                                )
                                .clickable {
                                    BarcodeActionHelper.openUrl(context, "https://instagram.com/0nusn")
                                }
                                .testTag("developer_instagram_button")
                                .semantics { contentDescription = "Instagram 0nusn" },
                            contentAlignment = Alignment.Center
                        ) {
                            InstagramGlyph(modifier = Modifier.size(28.dp))
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "إنستغرام",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WhatsAppGlyph(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = w * 0.085f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        // Outer chat bubble circle with tail
        val path = Path().apply {
            addOval(androidx.compose.ui.geometry.Rect(w * 0.10f, h * 0.10f, w * 0.90f, h * 0.86f))
        }
        drawPath(path, color = WhatsAppGreen, style = stroke)
        // Tail
        drawLine(
            color = WhatsAppGreen,
            start = Offset(w * 0.24f, h * 0.77f),
            end = Offset(w * 0.12f, h * 0.92f),
            strokeWidth = w * 0.085f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = WhatsAppGreen,
            start = Offset(w * 0.12f, h * 0.92f),
            end = Offset(w * 0.34f, h * 0.84f),
            strokeWidth = w * 0.085f,
            cap = StrokeCap.Round
        )
        // Phone receiver curve inside
        val phonePath = Path().apply {
            moveTo(w * 0.36f, h * 0.34f)
            quadraticTo(w * 0.38f, h * 0.58f, w * 0.64f, h * 0.62f)
        }
        drawPath(phonePath, color = WhatsAppGreen, style = Stroke(width = w * 0.095f, cap = StrokeCap.Round))
    }
}

@Composable
private fun InstagramGlyph(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val brush = Brush.linearGradient(listOf(InstagramPink, InstagramViolet, Color(0xFFF58529)))
        drawRoundRect(
            brush = brush,
            topLeft = Offset(w * 0.10f, h * 0.10f),
            size = Size(w * 0.80f, h * 0.80f),
            cornerRadius = CornerRadius(w * 0.24f, h * 0.24f),
            style = Stroke(width = w * 0.085f)
        )
        drawCircle(
            brush = brush,
            radius = w * 0.19f,
            center = Offset(w * 0.50f, h * 0.50f),
            style = Stroke(width = w * 0.085f)
        )
        drawCircle(
            color = InstagramPink,
            radius = w * 0.055f,
            center = Offset(w * 0.72f, h * 0.28f)
        )
    }
}
