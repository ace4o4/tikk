package com.tikk.app.ui.mascot

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush

object BloopShader {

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

        half4 main(float2 fragCoord) {
            float2 rel = (fragCoord - uCenter) / max(uRadius, 1.0);
            float dist = length(rel);

            // Base subsurface radial gradient (upper-left lit -> deep lower-right)
            float2 lightPos = float2(-0.32, -0.40) + uTilt * 0.08;
            float lightDist = clamp(length(rel - lightPos) / 1.45, 0.0, 1.0);
            half4 base = mix(uHighlight, uMid, smoothstep(0.0, 0.55, lightDist));
            base = mix(base, uShadow, smoothstep(0.45, 1.0, lightDist));

            // Subsurface top glow (#EAF2FF at 35%)
            float subGlow = smoothstep(0.75, 0.0, length(rel - float2(-0.15, -0.38)));
            base.rgb = mix(base.rgb, uHighlight.rgb, subGlow * 0.35);

            // Inner sloshing liquid (2 slow sine waves, slightly darker)
            float wave1 = sin(rel.x * 4.5 + uTime * 2.1) * 0.055;
            float wave2 = sin(rel.x * 7.2 - uTime * 1.4) * 0.030;
            float liquidLine = 0.06 + rel.x * uSlosh * 0.25 + wave1 + wave2;
            float inLiquid = smoothstep(liquidLine - 0.04, liquidLine + 0.04, rel.y);
            base.rgb = mix(base.rgb, uShadow.rgb * 0.88, inLiquid * 0.24);

            // Caustic shimmer on lower body (10% opacity)
            float caustic = sin(rel.x * 11.0 + uTime * 1.8) * cos(rel.y * 9.0 - uTime * 1.3);
            float lowerMask = smoothstep(0.05, 0.65, rel.y);
            base.rgb += half3(0.18, 0.24, 0.35) * clamp(caustic, 0.0, 1.0) * lowerMask * 0.10;

            // Tiny rising internal bubbles (20% opacity)
            for (int i = 0; i < 4; i++) {
                float fi = float(i);
                float bx = -0.35 + fi * 0.23 + sin(uTime * 0.9 + fi) * 0.05;
                float by = 0.65 - fract(uTime * 0.14 + fi * 0.27) * 1.15;
                float bDist = length(rel - float2(bx, by));
                float bMask = smoothstep(0.065, 0.025, bDist);
                base.rgb = mix(base.rgb, half3(1.0, 1.0, 1.0), bMask * 0.20);
            }

            // Fresnel lavender rim light
            float fresnel = smoothstep(0.58, 0.98, dist);
            base.rgb = mix(base.rgb, uRim.rgb, fresnel * (0.42 + uNightTint * 0.15));

            // Glossy primary specular highlight (upper-left, 85% -> 0%)
            float2 specPos = float2(-0.34, -0.44) - uTilt * 0.12;
            float2 specRel = (rel - specPos) * float2(1.15, 1.65);
            float spec = smoothstep(0.28, 0.02, length(specRel));
            base.rgb = mix(base.rgb, half3(1.0, 1.0, 1.0), spec * 0.85);

            // Secondary specular highlight (bottom-right)
            float2 spec2Pos = float2(0.38, 0.48) - uTilt * 0.08;
            float spec2 = smoothstep(0.18, 0.02, length(rel - spec2Pos));
            base.rgb = mix(base.rgb, half3(1.0, 1.0, 1.0), spec2 * 0.35);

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

