package com.thoumar.cinqmille.ui

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import android.graphics.RenderEffect as PlatformRenderEffect
import android.graphics.Shader as PlatformShader

/**
 * Verre liquide pour Android, qui n'en propose pas nativement.
 *
 * Le contenu placé derrière est enregistré dans un calque par [glassSource]. Chaque
 * surface [liquidGlass] redessine la portion qu'elle recouvre, floutée puis déformée
 * près des bords par un shader. Rendu selon la version :
 *
 * - Android 13 et plus : flou, réfraction et légère dispersion des couleurs ;
 * - Android 12 : flou seul ;
 * - avant : aplat translucide, sans effet.
 */
@Stable
class GlassBackdrop internal constructor(internal val layer: GraphicsLayer) {
    internal var origin by mutableStateOf(Offset.Zero)
}

val LocalGlassBackdrop = compositionLocalOf<GlassBackdrop?> { null }

@Composable
fun rememberGlassBackdrop(): GlassBackdrop {
    val layer = rememberGraphicsLayer()
    return remember(layer) { GlassBackdrop(layer) }
}

/** À poser sur le contenu que le verre laisse voir. Aucune surface de verre ne doit être dedans. */
fun Modifier.glassSource(backdrop: GlassBackdrop): Modifier = this
    .onGloballyPositioned { backdrop.origin = it.positionInWindow() }
    .drawWithContent {
        backdrop.layer.record { this@drawWithContent.drawContent() }
        drawLayer(backdrop.layer)
    }

@Composable
fun Modifier.liquidGlass(cornerRadius: Dp = 26.dp, tint: Color = Color.Transparent): Modifier {
    val backdrop = LocalGlassBackdrop.current
    val glass = rememberGraphicsLayer()
    val shape = RoundedCornerShape(cornerRadius)
    var position by remember { mutableStateOf(Offset.Zero) }

    return this
        .onGloballyPositioned { position = it.positionInWindow() }
        .clip(shape)
        .drawWithCache {
            val radius = cornerRadius.toPx().coerceAtMost(size.minDimension / 2)
            glass.renderEffect = glassEffect(size, radius, density)
            val sheen = Brush.verticalGradient(
                listOf(Color.White.copy(alpha = 0.16f), Color.White.copy(alpha = 0.04f)),
            )

            onDrawBehind {
                if (backdrop != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val offset = backdrop.origin - position
                    glass.record {
                        translate(offset.x, offset.y) { drawLayer(backdrop.layer) }
                    }
                    drawLayer(glass)
                } else {
                    drawRect(Palette.Felt600.copy(alpha = 0.92f))
                }
                drawRect(tint)
                drawRect(sheen)
            }
        }
        .border(
            width = 1.dp,
            brush = Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = 0.55f),
                    Color.White.copy(alpha = 0.08f),
                    Color.White.copy(alpha = 0.30f),
                ),
            ),
            shape = shape,
        )
}

private fun glassEffect(size: Size, radius: Float, density: Float): RenderEffect? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || size.minDimension <= 0f) return null

    val blurRadius = 6f * density
    val blur = PlatformRenderEffect.createBlurEffect(blurRadius, blurRadius, PlatformShader.TileMode.CLAMP)
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return blur.asComposeRenderEffect()

    return PlatformRenderEffect
        .createChainEffect(lensEffect(size, radius, density), blur)
        .asComposeRenderEffect()
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun lensEffect(size: Size, radius: Float, density: Float): PlatformRenderEffect {
    val shader = RuntimeShader(LENS_SHADER).apply {
        setFloatUniform("size", size.width, size.height)
        setFloatUniform("radius", radius)
        setFloatUniform("bezel", 18f * density)
        setFloatUniform("strength", 22f * density)
    }
    return PlatformRenderEffect.createRuntimeShaderEffect(shader, "content")
}

private const val LENS_SHADER = """
uniform shader content;
uniform float2 size;
uniform float radius;
uniform float bezel;
uniform float strength;

float edgeDistance(float2 p) {
    float2 q = abs(p) - size * 0.5 + radius;
    return length(max(q, float2(0.0))) + min(max(q.x, q.y), 0.0) - radius;
}

half4 main(float2 coord) {
    float2 p = coord - size * 0.5;
    float depth = clamp(1.0 + edgeDistance(p) / bezel, 0.0, 1.0);
    if (depth <= 0.0) return content.eval(coord);

    float2 gradient = float2(
        edgeDistance(p + float2(1.0, 0.0)) - edgeDistance(p - float2(1.0, 0.0)),
        edgeDistance(p + float2(0.0, 1.0)) - edgeDistance(p - float2(0.0, 1.0))
    );
    float2 normal = gradient / max(length(gradient), 0.0001);
    float2 bend = normal * (1.0 - sqrt(1.0 - depth * depth)) * strength;

    half4 color = content.eval(coord - bend);
    color.r = content.eval(coord - bend * 0.92).r;
    color.b = content.eval(coord - bend * 1.08).b;
    return color;
}
"""
