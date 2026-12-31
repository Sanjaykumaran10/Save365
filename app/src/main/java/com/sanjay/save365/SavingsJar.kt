package com.sanjay.save365

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.ceil

@Composable
internal fun SavingsJar(challenge: Challenge) {
    val progress = (challenge.saved.toDouble() / challenge.target).toFloat().coerceIn(0f, 1f)
    val fill by animateFloatAsState(progress, tween(650), label = "Jar progress")
    val percent = (challenge.saved.toDouble() / challenge.target * 100).toInt()
    Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Canvas(Modifier.width(116.dp).height(150.dp)
                .semantics { contentDescription = "Savings jar, $percent percent full" }) {
                val w = size.width
                val h = size.height
                val x0 = w * .15f; val x1 = w * .85f
                val y0 = h * .16f; val y1 = h * .90f
                val neckL = w * .24f; val neckR = w * .76f
                val body = Path().apply {
                    moveTo(neckL, y0); lineTo(neckR, y0)
                    cubicTo(neckR, y0 + h*.08f, x1, y0 + h*.07f, x1, y0 + h*.19f)
                    lineTo(x1, y1-h*.09f)
                    cubicTo(x1, y1, x1, y1, x1-w*.1f, y1)
                    lineTo(x0+w*.1f, y1)
                    cubicTo(x0, y1, x0, y1, x0, y1-h*.09f)
                    lineTo(x0, y0+h*.19f)
                    cubicTo(x0, y0+h*.07f, neckL, y0+h*.08f, neckL, y0)
                    close()
                }
                drawOval(Color.Black.copy(alpha=.17f), Offset(w*.12f,h*.89f), Size(w*.76f,h*.07f))
                drawPath(body, Brush.horizontalGradient(listOf(
                    Color(0x996F998B), Color(0x22D6EEE6), Color(0x11485E58), Color(0x887DAEA0)),
                    startX=x0,endX=x1))
                clipPath(body) {
                    val rows = 8; val columns = 5; val total = rows * columns
                    val visible = if(fill <= 0f) 0 else ceil(fill * total).toInt().coerceIn(1,total)
                    val coinW = w*.15f
                    val coinH = h*.065f
                    repeat(visible) { index ->
                        val row = index/columns; val col = index%columns
                        val cx = x0 + w*.075f + col*w*.137f + (if(row%2==0) 0f else w*.018f)
                        val cy = y1-h*.077f - row*h*.082f
                        val angle = ((index*23)%33-16).toFloat()
                        rotate(angle, Offset(cx,cy)) {
                            val top = Offset(cx-coinW/2, cy-coinH/2)
                            drawOval(Color(0xFF8D5617), Offset(top.x,top.y+h*.012f), Size(coinW,coinH))
                            drawOval(Brush.verticalGradient(listOf(Color(0xFFFFE5A0),Color(0xFFFFC75F),Color(0xFFC38026)),
                                startY=top.y,endY=top.y+coinH),top,Size(coinW,coinH))
                            drawOval(Color(0xFF9D681D),Offset(top.x+coinW*.12f,top.y+coinH*.16f),
                                Size(coinW*.76f,coinH*.68f),style=Stroke(w*.009f))
                            drawLine(Color.White.copy(alpha=.65f),Offset(cx-coinW*.2f,cy-coinH*.23f),
                                Offset(cx+coinW*.12f,cy-coinH*.23f),strokeWidth=w*.014f)
                        }
                    }
                    drawRoundRect(Brush.verticalGradient(listOf(Color.White.copy(alpha=.77f),Color.White.copy(alpha=.09f))),
                        topLeft=Offset(x0+w*.045f,y0+h*.21f),size=Size(w*.043f,h*.43f),cornerRadius=CornerRadius(w*.025f))
                    drawRoundRect(Color.White.copy(alpha=.22f),topLeft=Offset(x1-w*.075f,y0+h*.22f),
                        size=Size(w*.021f,h*.52f),cornerRadius=CornerRadius(w*.018f))
                }
                drawPath(body,Color(0xFF83A49A),style=Stroke(w*.012f))
                drawRoundRect(Brush.verticalGradient(listOf(Color(0xFF4B5652),Color(0xFF252D2B),Color(0xFF6F7D75)),
                    startY=h*.085f,endY=h*.20f),Offset(w*.19f,h*.085f),Size(w*.62f,h*.115f),CornerRadius(w*.045f))
                drawOval(Color(0xFF76847C), Offset(w*.19f,h*.055f),Size(w*.62f,h*.06f))
                repeat(13) { i ->
                    val x = w*.23f + i*w*.044f
                    drawLine(Color.White.copy(alpha=.18f),Offset(x,h*.12f),Offset(x,h*.19f),strokeWidth=w*.008f)
                }
                drawRoundRect(Color(0xFFADC5BA).copy(alpha=.55f),Offset(x0+w*.07f,y1-h*.035f),
                    Size(w*.56f,h*.02f),CornerRadius(w*.02f))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(6.dp)) {
                Text("Savings jar",fontWeight=FontWeight.SemiBold,fontSize=16.sp)
                Text(money(challenge.saved),fontSize=23.sp,fontWeight=FontWeight.Bold,
                    color=MaterialTheme.colorScheme.primary)
                Text("$percent% of ${money(challenge.target)}",fontSize=13.sp)
                Text(if(challenge.remaining==0) "Jar complete!" else if(challenge.saved==0L) "Your first deposit fills the jar."
                    else "${money(challenge.target-challenge.saved)} to fill it",
                    color=MaterialTheme.colorScheme.onSurfaceVariant,fontSize=12.sp)
            }
        }
    }
}
