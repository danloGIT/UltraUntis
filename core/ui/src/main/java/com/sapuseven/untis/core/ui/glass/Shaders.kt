package com.sapuseven.untis.core.ui.glass

private const val RoundedRectSDF = """
float radiusAt(float2 coord, float4 radii) {
    if (coord.x >= 0.0) {
        if (coord.y <= 0.0) return radii.y;
        else return radii.z;
    } else {
        if (coord.y <= 0.0) return radii.x;
        else return radii.w;
    }
}

float sdRoundedRect(float2 coord, float2 halfSize, float radius) {
    float2 cornerCoord = abs(coord) - (halfSize - float2(radius));
    float outside = length(max(cornerCoord, 0.0)) - radius;
    float inside = min(max(cornerCoord.x, cornerCoord.y), 0.0);
    return outside + inside;
}

float2 gradSdRoundedRect(float2 coord, float2 halfSize, float radius) {
    float2 cornerCoord = abs(coord) - (halfSize - float2(radius));
    if (cornerCoord.x >= 0.0 || cornerCoord.y >= 0.0) {
        float2 q = max(cornerCoord, 0.0);
        float len = length(q);
        if (len > 0.0001) {
            return sign(coord) * (q / len);
        }
    }
    float gradX = step(cornerCoord.y, cornerCoord.x);
    return sign(coord) * float2(gradX, 1.0 - gradX);
}"""

internal const val LiquidGlass3DShaderString = """
uniform shader content;

uniform float2 size;
uniform float2 offset;
uniform float2 layerSize;
uniform float4 cornerRadii;
uniform float bevelDepth;
uniform float thickness;
uniform float ior;
uniform float dispersion;
uniform float isDark;
uniform float surfaceTintAlpha;
uniform float2 pullOffset;
uniform float pressAmount;
uniform float liquidPhase;
uniform float liquidWobble;
layout(color) uniform half4 surfaceTint;

$RoundedRectSDF

float2 refractOffset(float3 N, float eta, float thick) {
    float3 I = float3(0.0, 0.0, -1.0);
    float3 R = refract(I, N, eta);
    return R.xy * (thick / max(-R.z, 0.28));
}

float3 safeRgb(half4 s, float3 fallbackRgb) {
    float a = clamp(float(s.a), 0.0, 1.0);
    return mix(fallbackRgb, float3(s.rgb) / max(a, 0.001), a);
}

half4 main(float2 coord) {
    float2 halfSize = max(size * 0.5, float2(1.0));
    float2 centeredCoord = (coord + offset) - halfSize;
    float radius = radiusAt(centeredCoord, cornerRadii);

    float sd = sdRoundedRect(centeredCoord, halfSize, radius);
    float gradRadius = min(radius * 1.35, min(halfSize.x, halfSize.y));
    float2 grad = gradSdRoundedRect(centeredCoord, halfSize, gradRadius);

    // Optional capillary liquid-meniscus waves when liquidWobble > 0
    float wobble = clamp(liquidWobble, 0.0, 1.5);
    float2 pNorm = centeredCoord / max(halfSize, float2(1.0));
    float2 rippleNormal = float2(0.0);
    float meniscusWave = 0.0;
    float sdLiquid = sd;
    if (wobble > 0.001) {
        float w1 = sin(pNorm.x * 3.8 + liquidPhase * 2.4) * cos(pNorm.y * 3.2 - liquidPhase * 1.9);
        float w2 = sin((pNorm.x * 2.1 - pNorm.y * 4.3) + liquidPhase * 3.1);
        float w3 = cos(length(pNorm) * 5.2 - liquidPhase * 2.8);
        float edgeProx = clamp(1.0 - max(-sd / max(bevelDepth * 1.4, 8.0), 0.0), 0.0, 1.0);
        meniscusWave = (w1 * 0.55 + w2 * 0.30 + w3 * 0.15) * wobble;
        sdLiquid = sd + meniscusWave * (3.2 * edgeProx);
        rippleNormal = float2(
            cos(pNorm.x * 4.0 + liquidPhase * 2.5) * 0.65 + cos(pNorm.y * 3.5 - liquidPhase * 2.1) * 0.35,
            sin(pNorm.y * 4.2 - liquidPhase * 2.7) * 0.65 + sin(pNorm.x * 3.1 + liquidPhase * 2.2) * 0.35
        ) * wobble * 0.16;
    }

    // Smooth 3D convex bevel + gentle pillow dome shifted subtly by elastic pull & capillary ripples
    float t = clamp(-sdLiquid / max(bevelDepth, 1.0), 0.0, 1.0);
    float u = 1.0 - t;
    float bevelSlope = u / max(sqrt(max(1.0 - u * u, 0.05)), 0.22);
    float bevelFade = (1.0 - t) * (1.0 - t * 0.40);
    float pullMag = length(pullOffset);
    float2 clampedPull = pullMag > 1.0 ? pullOffset * (1.0 / pullMag) : pullOffset;
    float2 domeVec = pNorm * (0.14 + 0.03 * wobble * sin(liquidPhase * 1.7)) + clampedPull * 0.22 + rippleNormal;
    float activeThickness = thickness * (1.0 + 0.12 * clamp(pressAmount, 0.0, 1.0) + 0.16 * min(pullMag, 1.0) + 0.05 * abs(meniscusWave));

    float3 N = normalize(float3(grad * bevelSlope * bevelFade * 1.05 + domeVec, 1.0));

    float2 minC = float2(0.5);
    float2 maxC = max(layerSize - float2(0.5), float2(1.0));
    float3 tintRgb = float3(surfaceTint.rgb);

    float3 refractedRgb;
    float baseAlpha;
    if (-sd >= bevelDepth && wobble <= 0.001) {
        // Fast-path flat interior pixels: skip SDF gradient & 3-tap chromatic dispersion
        float2 offG = refractOffset(N, 1.0 / max(ior, 1.01), activeThickness);
        half4 colG = content.eval(clamp(coord + offG, minC, maxC));
        refractedRgb = safeRgb(colG, tintRgb);
        baseAlpha = float(colG.a);
    } else if (dispersion > 0.001) {
        float2 offR = refractOffset(N, 1.0 / max(ior - dispersion, 1.01), activeThickness);
        float2 offG = refractOffset(N, 1.0 / max(ior, 1.01), activeThickness);
        float2 offB = refractOffset(N, 1.0 / max(ior + dispersion, 1.01), activeThickness);

        half4 colR = content.eval(clamp(coord + offR, minC, maxC));
        half4 colG = content.eval(clamp(coord + offG, minC, maxC));
        half4 colB = content.eval(clamp(coord + offB, minC, maxC));
        refractedRgb = float3(
            safeRgb(colR, tintRgb).r,
            safeRgb(colG, tintRgb).g,
            safeRgb(colB, tintRgb).b
        );
        baseAlpha = float(colG.a);
    } else {
        float2 offG = refractOffset(N, 1.0 / max(ior, 1.01), activeThickness);
        half4 colG = content.eval(clamp(coord + offG, minC, maxC));
        refractedRgb = safeRgb(colG, tintRgb);
        baseAlpha = float(colG.a);
    }

    float lumaR = dot(refractedRgb, float3(0.2126, 0.7152, 0.0722));
    float3 vibrantR = mix(float3(lumaR), refractedRgb, 1.38);
    float brightShift = (isDark > 0.5) ? 0.04 : 0.0;
    refractedRgb = clamp((vibrantR - 0.5) * 1.10 + 0.5 + brightShift, 0.0, 1.0);

    // Physical optical shininess: white highlights in dark mode; subtle black optical edge shading in light mode
    float3 glassColor = mix(refractedRgb, tintRgb, clamp(surfaceTintAlpha, 0.0, 1.0));
    float normY = clamp((coord.y + offset.y) / max(size.y, 1.0), 0.0, 1.0);
    float fresnel = pow(max(1.0 - clamp(N.z, 0.0, 1.0), 0.0001), 2.1);
    float2 radialDir = length(centeredCoord) > 0.001 ? normalize(centeredCoord) : float2(0.0);
    float2 pullDir = pullMag > 0.001 ? pullOffset / pullMag : float2(0.0);
    float stretchDot = smoothstep(0.1, 1.0, dot(radialDir, pullDir)) * min(pullMag, 1.0) * fresnel;
    float caustic = clamp(meniscusWave, 0.0, 1.2) * fresnel;
    if (isDark > 0.5) {
        float topGlaze = smoothstep(0.60, 0.0, normY) * 0.14;
        float bottomBounce = smoothstep(0.55, 1.0, normY) * fresnel * 0.12;
        float stretchSheen = stretchDot * 0.14;
        glassColor += float3(1.0) * (fresnel * 0.24 + topGlaze + bottomBounce + stretchSheen + caustic * 0.18);
    } else {
        float topShade = smoothstep(0.60, 0.0, normY) * 0.055;
        float bottomShade = smoothstep(0.55, 1.0, normY) * fresnel * 0.055;
        float stretchShade = stretchDot * 0.075;
        float darkLight = clamp(fresnel * 0.115 + topShade + bottomShade + stretchShade + caustic * 0.07, 0.0, 0.24);
        glassColor = mix(glassColor, float3(0.0), darkLight);
    }

    return half4(clamp(glassColor, 0.0, 1.0), max(baseAlpha, clamp(surfaceTintAlpha, 0.0, 1.0)));
}"""

internal const val ProgressiveFrostMaskShaderString = """
uniform shader content;

uniform float2 size;
uniform float2 offset;
uniform float2 layerSize;
uniform float frostedAtTop;

half4 main(float2 coord) {
    float t = clamp((coord.y + offset.y) / max(size.y, 1.0), 0.0, 1.0);
    float raw = (frostedAtTop > 0.5) ? (1.0 - t) : t;
    float u = clamp((raw - 0.02) / 0.86, 0.0, 1.0);
    float mask = u * u * u * (u * (u * 6.0 - 15.0) + 10.0);

    float2 minC = float2(0.5);
    float2 maxC = max(layerSize - float2(0.5), float2(1.0));
    half4 sampled = content.eval(clamp(coord, minC, maxC));
    if (mask <= 0.001) {
        return half4(0.0);
    }

    float a = clamp(float(sampled.a), 0.0, 1.0);
    float3 rgb = float3(sampled.rgb) / max(a, 0.001);
    float luma = dot(rgb, float3(0.2126, 0.7152, 0.0722));
    float3 vibrant = clamp(mix(float3(luma), rgb, 1.0 + 0.18 * mask), 0.0, 1.0);
    float outAlpha = a * mask;
    return half4(vibrant * outAlpha, outAlpha);
}"""

internal const val SubmenuEdgeBlurHShaderString = """
uniform shader content;

uniform float2 size;
uniform float topHeight;
uniform float bottomHeight;
uniform float leftWidth;
uniform float rightWidth;
uniform float maxRadius;

half4 safeSample(float2 p, float2 sz) {
    if (p.x < 0.0 || p.x > sz.x || p.y < 0.0 || p.y > sz.y) {
        return half4(0.0);
    }
    return content.eval(p);
}

float edgeFactor(float2 p, float2 sz, float topH, float botH, float leftW, float rightW) {
    float topT = (topH > 1.0) ? clamp(1.0 - p.y / topH, 0.0, 1.0) : 0.0;
    float botT = (botH > 1.0) ? clamp(1.0 - (sz.y - p.y) / botH, 0.0, 1.0) : 0.0;
    float leftT = (leftW > 1.0) ? clamp(1.0 - p.x / leftW, 0.0, 1.0) : 0.0;
    float rightT = (rightW > 1.0) ? clamp(1.0 - (sz.x - p.x) / rightW, 0.0, 1.0) : 0.0;
    float raw = max(max(topT, botT), max(leftT, rightT));
    return raw * raw * raw * (raw * (raw * 6.0 - 15.0) + 10.0);
}

half4 main(float2 coord) {
    if (coord.x < 0.0 || coord.x > size.x || coord.y < 0.0 || coord.y > size.y) {
        return half4(0.0);
    }
    float s = edgeFactor(coord, size, topHeight, bottomHeight, leftWidth, rightWidth);
    if (s <= 0.001) {
        return safeSample(coord, size);
    }

    float radius = maxRadius * s;
    float tapStep = radius / 6.0;

    // Precomputed normalized Gaussian weights for sigma = radius * 0.45, tapStep = radius / 6.0
    float4 acc = float4(safeSample(coord, size)) * 0.150079;
    acc += (float4(safeSample(coord + float2(tapStep, 0.0), size)) +
            float4(safeSample(coord - float2(tapStep, 0.0), size))) * 0.140130;
    acc += (float4(safeSample(coord + float2(tapStep * 2.0, 0.0), size)) +
            float4(safeSample(coord - float2(tapStep * 2.0, 0.0), size))) * 0.114070;
    acc += (float4(safeSample(coord + float2(tapStep * 3.0, 0.0), size)) +
            float4(safeSample(coord - float2(tapStep * 3.0, 0.0), size))) * 0.080954;
    acc += (float4(safeSample(coord + float2(tapStep * 4.0, 0.0), size)) +
            float4(safeSample(coord - float2(tapStep * 4.0, 0.0), size))) * 0.050087;
    acc += (float4(safeSample(coord + float2(tapStep * 5.0, 0.0), size)) +
            float4(safeSample(coord - float2(tapStep * 5.0, 0.0), size))) * 0.027014;
    acc += (float4(safeSample(coord + float2(tapStep * 6.0, 0.0), size)) +
            float4(safeSample(coord - float2(tapStep * 6.0, 0.0), size))) * 0.012705;
    return half4(acc);
}"""

internal const val SubmenuEdgeBlurVShaderString = """
uniform shader content;

uniform float2 size;
uniform float topHeight;
uniform float bottomHeight;
uniform float leftWidth;
uniform float rightWidth;
uniform float maxRadius;

half4 safeSample(float2 p, float2 sz) {
    if (p.x < 0.0 || p.x > sz.x || p.y < 0.0 || p.y > sz.y) {
        return half4(0.0);
    }
    return content.eval(p);
}

float edgeFactor(float2 p, float2 sz, float topH, float botH, float leftW, float rightW) {
    float topT = (topH > 1.0) ? clamp(1.0 - p.y / topH, 0.0, 1.0) : 0.0;
    float botT = (botH > 1.0) ? clamp(1.0 - (sz.y - p.y) / botH, 0.0, 1.0) : 0.0;
    float leftT = (leftW > 1.0) ? clamp(1.0 - p.x / leftW, 0.0, 1.0) : 0.0;
    float rightT = (rightW > 1.0) ? clamp(1.0 - (sz.x - p.x) / rightW, 0.0, 1.0) : 0.0;
    float raw = max(max(topT, botT), max(leftT, rightT));
    return raw * raw * raw * (raw * (raw * 6.0 - 15.0) + 10.0);
}

half4 main(float2 coord) {
    if (coord.x < 0.0 || coord.x > size.x || coord.y < 0.0 || coord.y > size.y) {
        return half4(0.0);
    }
    float s = edgeFactor(coord, size, topHeight, bottomHeight, leftWidth, rightWidth);
    if (s <= 0.001) {
        return safeSample(coord, size);
    }

    float radius = maxRadius * s;
    float tapStep = radius / 6.0;

    // Precomputed normalized Gaussian weights for sigma = radius * 0.45, tapStep = radius / 6.0
    float4 blurred = float4(safeSample(coord, size)) * 0.150079;
    blurred += (float4(safeSample(coord + float2(0.0, tapStep), size)) +
                float4(safeSample(coord - float2(0.0, tapStep), size))) * 0.140130;
    blurred += (float4(safeSample(coord + float2(0.0, tapStep * 2.0), size)) +
                float4(safeSample(coord - float2(0.0, tapStep * 2.0), size))) * 0.114070;
    blurred += (float4(safeSample(coord + float2(0.0, tapStep * 3.0), size)) +
                float4(safeSample(coord - float2(0.0, tapStep * 3.0), size))) * 0.080954;
    blurred += (float4(safeSample(coord + float2(0.0, tapStep * 4.0), size)) +
                float4(safeSample(coord - float2(0.0, tapStep * 4.0), size))) * 0.050087;
    blurred += (float4(safeSample(coord + float2(0.0, tapStep * 5.0), size)) +
                float4(safeSample(coord - float2(0.0, tapStep * 5.0), size))) * 0.027014;
    blurred += (float4(safeSample(coord + float2(0.0, tapStep * 6.0), size)) +
                float4(safeSample(coord - float2(0.0, tapStep * 6.0), size))) * 0.012705;
    float fade = 1.0 - smoothstep(0.62, 1.0, s);
    return half4(blurred.rgb * fade, blurred.a * fade);
}"""

internal const val RoundedRectRefractionShaderString = """
uniform shader content;

uniform float2 size;
uniform float2 offset;
uniform float4 cornerRadii;
uniform float refractionHeight;
uniform float refractionAmount;
uniform float depthEffect;

$RoundedRectSDF

float circleMap(float x) {
    return 1.0 - sqrt(1.0 - x * x);
}

half4 main(float2 coord) {
    float2 halfSize = size * 0.5;
    float2 centeredCoord = (coord + offset) - halfSize;
    float radius = radiusAt(centeredCoord, cornerRadii);

    float sd = sdRoundedRect(centeredCoord, halfSize, radius);
    if (-sd >= refractionHeight) {
        return content.eval(coord);
    }
    sd = min(sd, 0.0);

    float d = circleMap(clamp(1.0 - -sd / refractionHeight, 0.0, 1.0)) * refractionAmount;
    float gradRadius = min(radius * 1.5, min(halfSize.x, halfSize.y));
    float2 centerDir = length(centeredCoord) > 0.001 ? normalize(centeredCoord) : float2(0.0);
    float2 gradVec = gradSdRoundedRect(centeredCoord, halfSize, gradRadius) + depthEffect * centerDir;
    float2 grad = length(gradVec) > 0.001 ? normalize(gradVec) : float2(0.0);

    float2 refractedCoord = coord + d * grad;
    return content.eval(refractedCoord);
}"""

internal const val RoundedRectRefractionWithDispersionShaderString = """
uniform shader content;

uniform float2 size;
uniform float2 offset;
uniform float4 cornerRadii;
uniform float refractionHeight;
uniform float refractionAmount;
uniform float depthEffect;
uniform float chromaticAberration;

$RoundedRectSDF

float circleMap(float x) {
    return 1.0 - sqrt(1.0 - x * x);
}

half4 main(float2 coord) {
    float2 halfSize = size * 0.5;
    float2 centeredCoord = (coord + offset) - halfSize;
    float radius = radiusAt(centeredCoord, cornerRadii);

    float sd = sdRoundedRect(centeredCoord, halfSize, radius);
    if (-sd >= refractionHeight) {
        return content.eval(coord);
    }
    sd = min(sd, 0.0);

    float d = circleMap(clamp(1.0 - -sd / refractionHeight, 0.0, 1.0)) * refractionAmount;
    float gradRadius = min(radius * 1.5, min(halfSize.x, halfSize.y));
    float2 centerDir = length(centeredCoord) > 0.001 ? normalize(centeredCoord) : float2(0.0);
    float2 gradVec = gradSdRoundedRect(centeredCoord, halfSize, gradRadius) + depthEffect * centerDir;
    float2 grad = length(gradVec) > 0.001 ? normalize(gradVec) : float2(0.0);

    float2 refractedCoord = coord + d * grad;
    float denom = max(halfSize.x * halfSize.y, 1.0);
    float dispersionIntensity = chromaticAberration * ((centeredCoord.x * centeredCoord.y) / denom);
    float2 dispersedCoord = d * grad * dispersionIntensity;

    half4 color = half4(0.0);

    half4 red = content.eval(refractedCoord + dispersedCoord);
    color.r += red.r / 3.5;
    color.a += red.a / 7.0;

    half4 orange = content.eval(refractedCoord + dispersedCoord * (2.0 / 3.0));
    color.r += orange.r / 3.5;
    color.g += orange.g / 7.0;
    color.a += orange.a / 7.0;

    half4 yellow = content.eval(refractedCoord + dispersedCoord * (1.0 / 3.0));
    color.r += yellow.r / 3.5;
    color.g += yellow.g / 3.5;
    color.a += yellow.a / 7.0;

    half4 green = content.eval(refractedCoord);
    color.g += green.g / 3.5;
    color.a += green.a / 7.0;

    half4 cyan = content.eval(refractedCoord - dispersedCoord * (1.0 / 3.0));
    color.g += cyan.g / 3.5;
    color.b += cyan.b / 3.0;
    color.a += cyan.a / 7.0;

    half4 blue = content.eval(refractedCoord - dispersedCoord * (2.0 / 3.0));
    color.b += blue.b / 3.0;
    color.a += blue.a / 7.0;

    half4 purple = content.eval(refractedCoord - dispersedCoord);
    color.r += purple.r / 7.0;
    color.b += purple.b / 3.0;
    color.a += purple.a / 7.0;

    return color;
}"""

internal const val DefaultHighlightShaderString = """
uniform float2 size;
uniform float4 cornerRadii;
layout(color) uniform half4 color;
uniform float angle;
uniform float falloff;

$RoundedRectSDF

half4 main(float2 coord) {
    float2 halfSize = size * 0.5;
    float2 centeredCoord = coord - halfSize;
    float radius = radiusAt(centeredCoord, cornerRadii);

    float gradRadius = min(radius * 1.5, min(halfSize.x, halfSize.y));
    float2 grad = gradSdRoundedRect(centeredCoord, halfSize, gradRadius);
    float2 normal = float2(cos(angle), sin(angle));
    float d = dot(grad, normal);
    float intensity = pow(abs(d), falloff);
    return color * intensity;
}"""

internal const val AmbientHighlightShaderString = """
uniform float2 size;
uniform float4 cornerRadii;
uniform float angle;
uniform float falloff;

$RoundedRectSDF

half4 main(float2 coord) {
    float2 halfSize = size * 0.5;
    float2 centeredCoord = coord - halfSize;
    float radius = radiusAt(centeredCoord, cornerRadii);

    float gradRadius = min(radius * 1.5, min(halfSize.x, halfSize.y));
    float2 grad = gradSdRoundedRect(centeredCoord, halfSize, gradRadius);
    float2 normal = float2(cos(angle), sin(angle));
    float d = dot(grad, normal);
    float intensity = pow(abs(d), falloff);
    float t = step(0.0, d);
    return half4(t, t, t, 1.0) * intensity;
}"""
