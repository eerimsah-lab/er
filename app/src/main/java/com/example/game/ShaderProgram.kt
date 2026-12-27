package com.example.game

import android.opengl.GLES20

fun compileGlProgram(vertexSrc: String, fragmentSrc: String): Int {
    val vs = loadShader(GLES20.GL_VERTEX_SHADER, vertexSrc)
    val fs = loadShader(GLES20.GL_FRAGMENT_SHADER, fragmentSrc)
    val prog = GLES20.glCreateProgram()
    GLES20.glAttachShader(prog, vs)
    GLES20.glAttachShader(prog, fs)
    GLES20.glLinkProgram(prog)
    val linkStatus = IntArray(1)
    GLES20.glGetProgramiv(prog, GLES20.GL_LINK_STATUS, linkStatus, 0)
    if (linkStatus[0] == 0) {
        val log = GLES20.glGetProgramInfoLog(prog)
        GLES20.glDeleteProgram(prog)
        throw RuntimeException("GL program link failed: $log")
    }
    return prog
}

private fun loadShader(type: Int, src: String): Int {
    val shader = GLES20.glCreateShader(type)
    GLES20.glShaderSource(shader, src)
    GLES20.glCompileShader(shader)
    val status = IntArray(1)
    GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, status, 0)
    if (status[0] == 0) {
        val log = GLES20.glGetShaderInfoLog(shader)
        GLES20.glDeleteShader(shader)
        throw RuntimeException("GL shader compile failed: $log")
    }
    return shader
}

/**
 * Rich PBR-inspired world & viewmodel shader:
 * Hemisphere ambient + Sun directional diffuse & Blinn/GGX specular + 8 dynamic point lights
 * + Player tactical flashlight cone + Atmospheric distance fog + Emissive/liquid shimmer + ACES tone map.
 */
class WorldShaderProgram {
    val programId = compileGlProgram(WORLD_VS, WORLD_FS)

    val aPos = GLES20.glGetAttribLocation(programId, "aPos")
    val aNormal = GLES20.glGetAttribLocation(programId, "aNormal")
    val aUv = GLES20.glGetAttribLocation(programId, "aUv")
    val aColor = GLES20.glGetAttribLocation(programId, "aColor")

    val uMvp = GLES20.glGetUniformLocation(programId, "uMvp")
    val uModel = GLES20.glGetUniformLocation(programId, "uModel")
    val uCameraPos = GLES20.glGetUniformLocation(programId, "uCameraPos")
    val uCameraDir = GLES20.glGetUniformLocation(programId, "uCameraDir")
    val uTex = GLES20.glGetUniformLocation(programId, "uTex")
    val uUvOffset = GLES20.glGetUniformLocation(programId, "uUvOffset")
    val uTint = GLES20.glGetUniformLocation(programId, "uTint")
    val uEmissive = GLES20.glGetUniformLocation(programId, "uEmissive")
    val uSpecPower = GLES20.glGetUniformLocation(programId, "uSpecPower")
    val uSpecStrength = GLES20.glGetUniformLocation(programId, "uSpecStrength")
    val uFogColor = GLES20.glGetUniformLocation(programId, "uFogColor")
    val uFogStart = GLES20.glGetUniformLocation(programId, "uFogStart")
    val uFogEnd = GLES20.glGetUniformLocation(programId, "uFogEnd")
    val uSunDir = GLES20.glGetUniformLocation(programId, "uSunDir")
    val uSunColor = GLES20.glGetUniformLocation(programId, "uSunColor")
    val uAmbientSky = GLES20.glGetUniformLocation(programId, "uAmbientSky")
    val uAmbientGround = GLES20.glGetUniformLocation(programId, "uAmbientGround")
    val uFlashlight = GLES20.glGetUniformLocation(programId, "uFlashlight")
    val uLightCount = GLES20.glGetUniformLocation(programId, "uLightCount")
    val uLightPos = GLES20.glGetUniformLocation(programId, "uLightPos")
    val uLightColor = GLES20.glGetUniformLocation(programId, "uLightColor")

    fun use() {
        GLES20.glUseProgram(programId)
    }

    fun release() {
        GLES20.glDeleteProgram(programId)
    }

    companion object {
        const val MAX_LIGHTS = 8

        private const val WORLD_VS = """
            uniform mat4 uMvp;
            uniform mat4 uModel;
            attribute vec3 aPos;
            attribute vec3 aNormal;
            attribute vec2 aUv;
            attribute vec3 aColor;
            varying vec3 vWorldPos;
            varying vec3 vNormal;
            varying vec2 vUv;
            varying vec3 vColor;
            void main() {
                vec4 wp = uModel * vec4(aPos, 1.0);
                vWorldPos = wp.xyz;
                vNormal = normalize(mat3(uModel[0].xyz, uModel[1].xyz, uModel[2].xyz) * aNormal);
                vUv = aUv;
                vColor = aColor;
                gl_Position = uMvp * vec4(aPos, 1.0);
            }
        """

        private const val WORLD_FS = """
            precision mediump float;
            uniform sampler2D uTex;
            uniform vec3 uCameraPos;
            uniform vec3 uCameraDir;
            uniform vec2 uUvOffset;
            uniform vec4 uTint;
            uniform float uEmissive;
            uniform float uSpecPower;
            uniform float uSpecStrength;
            uniform vec3 uFogColor;
            uniform float uFogStart;
            uniform float uFogEnd;
            uniform vec3 uSunDir;
            uniform vec3 uSunColor;
            uniform vec3 uAmbientSky;
            uniform vec3 uAmbientGround;
            uniform float uFlashlight;
            uniform int uLightCount;
            uniform vec4 uLightPos[8];
            uniform vec3 uLightColor[8];

            varying vec3 vWorldPos;
            varying vec3 vNormal;
            varying vec2 vUv;
            varying vec3 vColor;

            void main() {
                vec4 texel = texture2D(uTex, vUv + uUvOffset);
                vec3 albedo = texel.rgb * vColor * uTint.rgb;
                vec3 N = normalize(vNormal);
                vec3 V = normalize(uCameraPos - vWorldPos);
                vec3 L = normalize(uSunDir);

                // Hemisphere ambient
                float hemi = N.y * 0.5 + 0.5;
                vec3 lit = albedo * mix(uAmbientGround, uAmbientSky, hemi);

                // Directional sun diffuse + Blinn-Phong crisp specular
                float ndl = max(dot(N, L), 0.0);
                vec3 H = normalize(L + V);
                float spec = pow(max(dot(N, H), 0.0), uSpecPower) * uSpecStrength * ndl;
                lit += albedo * uSunColor * ndl * 0.92 + uSunColor * spec;

                // Subtle rim fresnel for sculpted depth
                float fres = pow(1.0 - max(dot(N, V), 0.0), 3.0);
                lit += uAmbientSky * fres * 0.14;

                // Up to 8 dynamic real-time point lights (braziers, muzzle flash, pylons, explosions)
                for (int i = 0; i < 8; i++) {
                    if (i >= uLightCount) break;
                    vec3 toL = uLightPos[i].xyz - vWorldPos;
                    float dist = length(toL);
                    float range = max(uLightPos[i].w, 0.01);
                    if (dist < range) {
                        vec3 pL = toL / max(dist, 0.001);
                        float att = 1.0 - (dist / range);
                        att = att * att;
                        float pNdl = max(dot(N, pL), 0.0);
                        vec3 pH = normalize(pL + V);
                        float pSpec = pow(max(dot(N, pH), 0.0), uSpecPower) * uSpecStrength * 0.65;
                        lit += (albedo * pNdl + pSpec) * uLightColor[i] * att;
                    }
                }

                // Player tactical flashlight (dark vault chapters)
                if (uFlashlight > 0.01) {
                    vec3 toF = vWorldPos - uCameraPos;
                    float fDist = length(toF);
                    if (fDist < 28.0) {
                        vec3 fDir = toF / max(fDist, 0.001);
                        float cone = smoothstep(0.76, 0.94, dot(fDir, normalize(uCameraDir)));
                        float att = (1.0 - fDist / 28.0);
                        att = att * att * cone * uFlashlight;
                        float fNdl = max(dot(N, -fDir), 0.0);
                        lit += albedo * vec3(1.0, 0.93, 0.76) * (fNdl * 1.45 + 0.12) * att;
                    }
                }

                // Emissive contribution (for honey conduits, weak points, explosions)
                lit = mix(lit, albedo * 1.45, clamp(uEmissive, 0.0, 1.0));

                // Filmic-ish warm tone curve
                lit = lit / (lit + vec3(0.78));
                lit = pow(lit, vec3(0.92));

                // Atmospheric fog
                float distToCam = length(uCameraPos - vWorldPos);
                float fogF = clamp((distToCam - uFogStart) / max(uFogEnd - uFogStart, 1.0), 0.0, 1.0);
                vec3 finalCol = mix(lit, uFogColor, fogF * fogF);
                gl_FragColor = vec4(finalCol, uTint.a);
            }
        """
    }
}

/**
 * Atmospheric sky dome gradient shader with glowing solar disc.
 */
class SkyShaderProgram {
    val programId = compileGlProgram(SKY_VS, SKY_FS)
    val aPos = GLES20.glGetAttribLocation(programId, "aPos")
    val uVpNoTrans = GLES20.glGetUniformLocation(programId, "uVpNoTrans")
    val uSkyTop = GLES20.glGetUniformLocation(programId, "uSkyTop")
    val uSkyHorizon = GLES20.glGetUniformLocation(programId, "uSkyHorizon")
    val uSunDir = GLES20.glGetUniformLocation(programId, "uSunDir")
    val uSunColor = GLES20.glGetUniformLocation(programId, "uSunColor")

    fun use() = GLES20.glUseProgram(programId)
    fun release() = GLES20.glDeleteProgram(programId)

    companion object {
        private const val SKY_VS = """
            uniform mat4 uVpNoTrans;
            attribute vec3 aPos;
            varying vec3 vDir;
            void main() {
                vDir = aPos;
                gl_Position = uVpNoTrans * vec4(aPos * 40.0, 1.0);
            }
        """
        private const val SKY_FS = """
            precision mediump float;
            uniform vec3 uSkyTop;
            uniform vec3 uSkyHorizon;
            uniform vec3 uSunDir;
            uniform vec3 uSunColor;
            varying vec3 vDir;
            void main() {
                vec3 d = normalize(vDir);
                float h = clamp(d.y * 0.85 + 0.15, 0.0, 1.0);
                vec3 col = mix(uSkyHorizon, uSkyTop, pow(h, 0.65));
                float sunDot = max(dot(d, normalize(uSunDir)), 0.0);
                col += uSunColor * pow(sunDot, 220.0) * 1.4;
                col += uSunColor * pow(sunDot, 10.0) * 0.35;
                gl_FragColor = vec4(col, 1.0);
            }
        """
    }
}

/**
 * Untextured glowing color shader for tracers, plasma orbs, sparks, and explosion rings.
 */
class VfxShaderProgram {
    val programId = compileGlProgram(VFX_VS, VFX_FS)
    val aPos = GLES20.glGetAttribLocation(programId, "aPos")
    val uMvp = GLES20.glGetUniformLocation(programId, "uMvp")
    val uColor = GLES20.glGetUniformLocation(programId, "uColor")

    fun use() = GLES20.glUseProgram(programId)
    fun release() = GLES20.glDeleteProgram(programId)

    companion object {
        private const val VFX_VS = """
            uniform mat4 uMvp;
            attribute vec3 aPos;
            void main() {
                gl_Position = uMvp * vec4(aPos, 1.0);
            }
        """
        private const val VFX_FS = """
            precision mediump float;
            uniform vec4 uColor;
            void main() {
                gl_FragColor = uColor;
            }
        """
    }
}
