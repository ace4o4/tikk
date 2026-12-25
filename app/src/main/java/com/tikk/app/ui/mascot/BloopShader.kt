package com.tikk.app.ui.mascot

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
internal object BloopShader {

    private const val AGSL_SOURCE = """
        uniform float2 uSize;
        uniform float2 uCenter;
        uniform float uRadius;
        uniform float uTime;
        uniform float2 uTilt;
        uniform float uSlosh;
        uniform float uNightTint;
        uniform float4 uHighlight;
        uniform float4 uMid;
        uniform float4 uShadow;
        uniform float4 uRim;

        float hash12(float2 p) {
            float3 p3 = fract(float3(p.xyx) * 0.1031);
            p3 += dot(p3, p3.yzx + 33.33);
            return fract((p3.x + p3.y) * p3.z);
        }

        half4 main(float2 fragCoord) {
            float2 rel = (fragCoord - uCenter) / max(uRadius, 1.0);
            float dist = length(rel);

            // Matte clay diffuse lighting from top-left
            float2 lightPos = float2(-0.34, -0.42) + uTilt * 0.05;
            float lightDist = clamp(length(rel - lightPos) / 1.48, 0.0, 1.0);
            half4 base = mix(uHighlight, uMid, smoothstep(0.0, 0.56, lightDist));
            base = mix(base, uShadow, smoothstep(0.48, 1.0, lightDist));

            // Very broad, dim clay specular (no glossy shine)
            float2 specPos = float2(-0.28, -0.36) - uTilt * 0.04;
            float broadSpec = smoothstep(0.68, 0.0, length(rel - specPos));
            base.rgb = mix(base.rgb, uHighlight.rgb, broadSpec * 0.22);

            // Gentle ambient occlusion near bottom & foot dip
            float bottomAo = smoothstep(0.32, 0.96, rel.y);
            base.rgb = mix(base.rgb, uRim.rgb, bottomAo * 0.28);

            // Subtle soft rim on lit edge
            float edge = smoothstep(0.68, 0.98, dist) * clamp(-rel.x * 0.5 - rel.y * 0.5 + 0.5, 0.0, 1.0);
            base.rgb = mix(base.rgb, uHighlight.rgb, edge * 0.14);

            // Fine clay grain (2.5% contrast)
            float grain = (hash12(floor(fragCoord * 0.75)) - 0.5) * 0.028;
            base.rgb += half3(grain, grain, grain);

            return base;
        }
    """

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    fun createRuntimeShader(): RuntimeShader = RuntimeShader(AGSL_SOURCE)

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    fun updateAndGetBrush(
        shader: RuntimeShader,
        width: Float,
        height: Float,
        centerX: Float,
        centerY: Float,
        radius: Float,
        timeSec: Float,
        tiltX: Float,
        tiltY: Float,
        slosh: Float,
        nightTint: Float,
        highlight: Color,
        mid: Color,
        shadow: Color,
        rim: Color
    ): ShaderBrush {
        shader.setFloatUniform("uSize", width, height)
        shader.setFloatUniform("uCenter", centerX, centerY)
        shader.setFloatUniform("uRadius", radius)
        shader.setFloatUniform("uTime", timeSec)
        shader.setFloatUniform("uTilt", tiltX, tiltY)
        shader.setFloatUniform("uSlosh", slosh)
        shader.setFloatUniform("uNightTint", nightTint)
        shader.setFloatUniform("uHighlight", highlight.red, highlight.green, highlight.blue, 1f)
        shader.setFloatUniform("uMid", mid.red, mid.green, mid.blue, 1f)
        shader.setFloatUniform("uShadow", shadow.red, shadow.green, shadow.blue, 1f)
        shader.setFloatUniform("uRim", rim.red, rim.green, rim.blue, 1f)
        return ShaderBrush(shader)
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
internal class AgslBloopRenderer : BloopShaderRenderer {
    private val shader: RuntimeShader = BloopShader.createRuntimeShader()

    override fun brush(
        width: Float,
        height: Float,
        centerX: Float,
        centerY: Float,
        radius: Float,
        timeSec: Float,
        tiltX: Float,
        tiltY: Float,
        slosh: Float,
        nightTint: Float,
        highlight: Color,
        mid: Color,
        shadow: Color,
        rim: Color
    ): Brush = BloopShader.updateAndGetBrush(
        shader = shader,
        width = width,
        height = height,
        centerX = centerX,
        centerY = centerY,
        radius = radius,
        timeSec = timeSec,
        tiltX = tiltX,
        tiltY = tiltY,
        slosh = slosh,
        nightTint = nightTint,
        highlight = highlight,
        mid = mid,
        shadow = shadow,
        rim = rim
    )
}

