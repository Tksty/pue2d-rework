package com.funzio.pure2D.gl.es2;

import android.opengl.GLES20;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Custom GLSL ES 3.00 fragment shader effect with cached uniform locations
 * and built-in 2D game presets.
 */
public class ShaderEffect {
    private static final String HEADER =
            "#version 300 es\n#define texture2D texture\n"
            + "precision mediump float; uniform sampler2D uSampler; uniform bool uTextured; uniform float uAlphaRef;"
            + "in vec2 vTex; in vec4 vColor; out vec4 fragColor;"
            + "vec4 src(vec2 uv) { return uTextured ? vColor * texture(uSampler, uv) : vColor; }";

    final String fragment;
    Es2GL owner;
    int program;
    boolean uniformsDirty = true;

    private final Map<String, float[]> mFloatUniforms = new LinkedHashMap<String, float[]>();
    private final Map<String, Integer> mIntUniforms = new LinkedHashMap<String, Integer>();
    private final Map<String, float[]> mMatrixUniforms = new LinkedHashMap<String, float[]>();
    private final Map<String, Integer> mLocations = new HashMap<String, Integer>();
    private int mCachedProgramId;

    public ShaderEffect(String effectSource) {
        this.fragment = HEADER + effectSource
                + " void main() { vec4 c = effect(vTex); if (c.a <= uAlphaRef) discard; fragColor = c; }";
    }

    public static ShaderEffect grayscale() {
        return new ShaderEffect(
                "vec4 effect(vec2 uv) { vec4 c = src(uv); return vec4(vec3(dot(c.rgb, vec3(0.299, 0.587, 0.114))), c.a); }");
    }

    public static ShaderEffect blur() {
        return new ShaderEffect(
                "uniform vec2 uStep; vec4 effect(vec2 uv) { vec4 s = vec4(0.0);"
                + "for (int x = -1; x <= 1; x++) for (int y = -1; y <= 1; y++) s += src(uv + uStep * vec2(float(x), float(y)));"
                + "return s / 9.0; }");
    }

    public static ShaderEffect sepia() {
        return new ShaderEffect(
                "vec4 effect(vec2 uv) { vec4 c = src(uv);"
                + "vec3 s = vec3(dot(c.rgb, vec3(0.393, 0.769, 0.189)),"
                + "dot(c.rgb, vec3(0.349, 0.686, 0.168)),"
                + "dot(c.rgb, vec3(0.272, 0.534, 0.131)));"
                + "return vec4(clamp(s, 0.0, 1.0), c.a); }");
    }

    /**
     * Tints sprite RGB toward {@code uTintColor} (vec3/vec4) by {@code uTintStrength} (0..1).
     */
    public static ShaderEffect tint() {
        return new ShaderEffect(
                "uniform vec4 uTintColor; uniform float uTintStrength;"
                + "vec4 effect(vec2 uv) { vec4 c = src(uv);"
                + "return vec4(mix(c.rgb, uTintColor.rgb, clamp(uTintStrength, 0.0, 1.0)), c.a); }");
    }

    /**
     * Classic hit-flash effect: mixes visible pixels toward {@code uFlashColor} by {@code uFlashAmount} (0..1).
     */
    public static ShaderEffect flash() {
        return new ShaderEffect(
                "uniform vec4 uFlashColor; uniform float uFlashAmount;"
                + "vec4 effect(vec2 uv) { vec4 c = src(uv);"
                + "return vec4(mix(c.rgb, uFlashColor.rgb, clamp(uFlashAmount, 0.0, 1.0) * c.a), c.a); }");
    }

    /**
     * 4-neighbor 2D sprite outline using texel step {@code uStep} (vec2) and {@code uOutlineColor} (vec4).
     */
    public static ShaderEffect outline() {
        return new ShaderEffect(
                "uniform vec2 uStep; uniform vec4 uOutlineColor;"
                + "vec4 effect(vec2 uv) { vec4 c = src(uv);"
                + "if (c.a > 0.01) return c;"
                + "float a = max(max(src(uv + vec2(uStep.x, 0.0)).a, src(uv - vec2(uStep.x, 0.0)).a),"
                + "max(src(uv + vec2(0.0, uStep.y)).a, src(uv - vec2(0.0, uStep.y)).a));"
                + "return vec4(uOutlineColor.rgb, uOutlineColor.a * a); }");
    }

    /**
     * Adjusts {@code uBrightness} (-1..1) and {@code uContrast} (0..2, 1 = neutral).
     */
    public static ShaderEffect brightnessContrast() {
        return new ShaderEffect(
                "uniform float uBrightness; uniform float uContrast;"
                + "vec4 effect(vec2 uv) { vec4 c = src(uv);"
                + "vec3 rgb = (c.rgb - 0.5) * uContrast + 0.5 + uBrightness;"
                + "return vec4(clamp(rgb, 0.0, 1.0), c.a); }");
    }

    /**
     * Smooth radial vignette using {@code uVignetteRadius} and {@code uVignetteSoftness}.
     */
    public static ShaderEffect vignette() {
        return new ShaderEffect(
                "uniform float uVignetteRadius; uniform float uVignetteSoftness;"
                + "vec4 effect(vec2 uv) { vec4 c = src(uv);"
                + "float d = distance(uv, vec2(0.5, 0.5));"
                + "float v = smoothstep(uVignetteRadius, uVignetteRadius - max(uVignetteSoftness, 0.001), d);"
                + "return vec4(c.rgb * v, c.a); }");
    }

    /**
     * Animated UV wave distortion using {@code uTime}, {@code uAmplitude}, and {@code uFrequency}.
     */
    public static ShaderEffect wave() {
        return new ShaderEffect(
                "uniform float uTime; uniform float uAmplitude; uniform float uFrequency;"
                + "vec4 effect(vec2 uv) { vec2 wuv = uv;"
                + "wuv.x += sin(uv.y * uFrequency + uTime) * uAmplitude;"
                + "return src(clamp(wuv, 0.0, 1.0)); }");
    }

    /**
     * Retro pixelation filter using {@code uPixelSize} (float) and {@code uResolution} (vec2).
     */
    public static ShaderEffect pixelate() {
        return new ShaderEffect(
                "uniform float uPixelSize; uniform vec2 uResolution;"
                + "vec4 effect(vec2 uv) { vec2 res = max(uResolution, vec2(1.0));"
                + "vec2 d = max(vec2(uPixelSize), vec2(1.0)) / res;"
                + "vec2 puv = floor(uv / d) * d + d * 0.5;"
                + "return src(clamp(puv, 0.0, 1.0)); }");
    }

    public void set(String name, float... values) {
        if (values == null || values.length == 0 || values.length > 4) {
            throw new IllegalArgumentException("Expected 1 to 4 float components for uniform: " + name);
        }
        float[] existing = mFloatUniforms.get(name);
        if (existing != null && existing.length == values.length) {
            boolean same = true;
            for (int i = 0; i < values.length; i++) {
                if (existing[i] != values[i]) {
                    same = false;
                    break;
                }
            }
            if (same) {
                return;
            }
            flushIfActive();
            System.arraycopy(values, 0, existing, 0, values.length);
        } else {
            flushIfActive();
            mFloatUniforms.put(name, values.clone());
        }
        uniformsDirty = true;
    }

    public void setInt(String name, int value) {
        Integer existing = mIntUniforms.get(name);
        if (existing != null && existing.intValue() == value) {
            return;
        }
        flushIfActive();
        mIntUniforms.put(name, value);
        uniformsDirty = true;
    }

    public void setMatrix4(String name, float[] matrix16) {
        if (matrix16 == null || matrix16.length != 16) {
            throw new IllegalArgumentException("Expected 16 floats for mat4 uniform: " + name);
        }
        float[] existing = mMatrixUniforms.get(name);
        if (existing != null) {
            boolean same = true;
            for (int i = 0; i < 16; i++) {
                if (existing[i] != matrix16[i]) {
                    same = false;
                    break;
                }
            }
            if (same) {
                return;
            }
            flushIfActive();
            System.arraycopy(matrix16, 0, existing, 0, 16);
        } else {
            flushIfActive();
            mMatrixUniforms.put(name, matrix16.clone());
        }
        uniformsDirty = true;
    }

    public void clearUniforms() {
        if (mFloatUniforms.isEmpty() && mIntUniforms.isEmpty() && mMatrixUniforms.isEmpty()) {
            return;
        }
        flushIfActive();
        mFloatUniforms.clear();
        mIntUniforms.clear();
        mMatrixUniforms.clear();
        uniformsDirty = true;
    }

    private void flushIfActive() {
        if (Es2GL.current != null && Es2GL.current.isEffectActive(this)) {
            Es2GL.current.flush();
        }
    }

    public void begin() {
        if (Es2GL.current != null) {
            Es2GL.current.setEffect(this);
        }
    }

    public void end() {
        if (Es2GL.current != null) {
            Es2GL.current.setEffect(null);
        }
    }

    /**
     * Releases the compiled GL shader program owned by this effect (call on the GL thread).
     */
    public void dispose() {
        if (owner != null && program != 0) {
            owner.releaseEffect(this);
        }
        owner = null;
        program = 0;
        mCachedProgramId = 0;
        mLocations.clear();
        uniformsDirty = true;
    }

    private int getLocation(int programId, String name) {
        if (mCachedProgramId != programId) {
            mLocations.clear();
            mCachedProgramId = programId;
        }
        Integer cached = mLocations.get(name);
        if (cached != null) {
            return cached;
        }
        int loc = GLES20.glGetUniformLocation(programId, name);
        mLocations.put(name, loc);
        return loc;
    }

    void upload(int programId) {
        for (Map.Entry<String, float[]> entry : mFloatUniforms.entrySet()) {
            int loc = getLocation(programId, entry.getKey());
            if (loc < 0) {
                continue;
            }
            float[] v = entry.getValue();
            switch (v.length) {
                case 1:
                    GLES20.glUniform1f(loc, v[0]);
                    break;
                case 2:
                    GLES20.glUniform2f(loc, v[0], v[1]);
                    break;
                case 3:
                    GLES20.glUniform3f(loc, v[0], v[1], v[2]);
                    break;
                case 4:
                    GLES20.glUniform4f(loc, v[0], v[1], v[2], v[3]);
                    break;
                default:
                    break;
            }
        }
        for (Map.Entry<String, Integer> entry : mIntUniforms.entrySet()) {
            int loc = getLocation(programId, entry.getKey());
            if (loc >= 0) {
                GLES20.glUniform1i(loc, entry.getValue());
            }
        }
        for (Map.Entry<String, float[]> entry : mMatrixUniforms.entrySet()) {
            int loc = getLocation(programId, entry.getKey());
            if (loc >= 0) {
                GLES20.glUniformMatrix4fv(loc, 1, false, entry.getValue(), 0);
            }
        }
        uniformsDirty = false;
    }
}
