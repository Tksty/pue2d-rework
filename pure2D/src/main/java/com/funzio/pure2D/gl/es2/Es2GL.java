package com.funzio.pure2D.gl.es2;

import android.opengl.GLES20;
import android.opengl.GLES30;
import android.opengl.Matrix;
import java.nio.Buffer;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.nio.ShortBuffer;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import javax.microedition.khronos.opengles.GL10;
import javax.microedition.khronos.opengles.GL11;

/**
 * High-performance OpenGL ES 3.0 backend for Pure2D featuring:
 * <ul>
 *   <li>Multi-texture sprite batching (up to 8 texture units, plus untextured geometry in the same batch)</li>
 *   <li>GPU VBO/IBO streaming with buffer orphaning to prevent pipeline stalls</li>
 *   <li>Bitmask capability tracking, zero-allocation transforms, and full GL state caching</li>
 *   <li>Per-frame {@link RenderStats} telemetry</li>
 * </ul>
 */
final class Es2GL extends GLStubs {
    static Es2GL current;

    private static final int MAX_TEX_SLOTS = 8;
    private static final int MAX_STACK_DEPTH = 64;

    // Interleaved batch vertex layout: vec3 pos (12) + vec2 uv (8) + rgba8 color (4) + float texSlot (4) = 28 bytes
    private static final int STRIDE = 7;
    private static final int STRIDE_BYTES = STRIDE * 4;
    private static final int MAX_VERTICES = 16384;
    private static final int MAX_QUADS = MAX_VERTICES / 4;
    private static final int MAX_INDICES = 49152;
    private static final int QUAD_INDEX_COUNT = MAX_QUADS * 6;
    private static final int VERTEX_BUFFER_BYTES = MAX_VERTICES * STRIDE_BYTES;
    private static final int INDEX_BUFFER_BYTES = MAX_INDICES * 2;
    private static final int VBO_RING_SIZE = 3;

    // Bitmask slots for tracked GL capabilities (avoids HashSet<Integer> boxing)
    private static final int CAP_ALPHA_TEST = 1 << 0;
    private static final int CAP_BLEND = 1 << 1;
    private static final int CAP_DEPTH_TEST = 1 << 2;
    private static final int CAP_STENCIL_TEST = 1 << 3;
    private static final int CAP_SCISSOR_TEST = 1 << 4;
    private static final int CAP_CULL_FACE = 1 << 5;
    private static final int CAP_DITHER = 1 << 6;
    private static final int CAP_POLYGON_OFFSET_FILL = 1 << 7;

    private static final String BATCH_VERTEX =
            "#version 300 es\n"
            + "uniform mat4 uMatrix;"
            + "in vec4 aPos; in vec2 aTex; in vec4 aColor; in float aTexIndex;"
            + "out vec2 vTex; out vec4 vColor; out float vTexIndex;"
            + "void main() { vTex = aTex; vColor = aColor; vTexIndex = aTexIndex; gl_Position = uMatrix * aPos; }";

    private static final String DIRECT_VERTEX =
            "#version 300 es\n"
            + "uniform mat4 uMatrix;"
            + "in vec4 aPos; in vec2 aTex; in vec4 aColor;"
            + "out vec2 vTex; out vec4 vColor;"
            + "void main() { vTex = aTex; vColor = aColor; gl_Position = uMatrix * aPos; }";

    static final String FRAGMENT =
            "#version 300 es\n"
            + "precision mediump float; uniform sampler2D uSampler; uniform bool uTextured; uniform float uAlphaRef;"
            + "in vec2 vTex; in vec4 vColor; out vec4 fragColor;"
            + "void main() { vec4 c = vColor; if (uTextured) c *= texture(uSampler, vTex);"
            + "if (c.a <= uAlphaRef) discard; fragColor = c; }";

    private static String buildMultiTexFragment(int slots) {
        StringBuilder sb = new StringBuilder(512);
        sb.append("#version 300 es\nprecision mediump float;");
        for (int i = 0; i < slots; i++) {
            sb.append(" uniform sampler2D uTex").append(i).append(';');
        }
        sb.append(" uniform float uAlphaRef;");
        sb.append(" in vec2 vTex; in vec4 vColor; in float vTexIndex; out vec4 fragColor;");
        sb.append(" void main() { vec4 c = vColor;");
        sb.append(" if (vTexIndex >= 0.0) {");
        for (int i = 0; i < slots; i++) {
            if (i == 0) {
                sb.append(" if (vTexIndex < 0.5) c *= texture(uTex0, vTex);");
            } else if (i == slots - 1) {
                sb.append(" else c *= texture(uTex").append(i).append(", vTex);");
            } else {
                sb.append(" else if (vTexIndex < ").append(i).append(".5) c *= texture(uTex").append(i).append(", vTex);");
            }
        }
        sb.append(" } if (c.a <= uAlphaRef) discard; fragColor = c; }");
        return sb.toString();
    }

    // Matrix stacks
    private final float[][][] mStack = new float[3][MAX_STACK_DEPTH][16];
    private final int[] mTop = new int[3];
    private int mMode;
    private final float[] mMvp = new float[16];
    private final float[] mTemp = new float[16];
    private final float[] mOrthoTemp = new float[16];

    // Vertex pointer / color state
    private final float[] mColor = new float[] { 1.0f, 1.0f, 1.0f, 1.0f };
    private final Pointer mPos = new Pointer();
    private final Pointer mTex = new Pointer();
    private final Pointer mCol = new Pointer();

    // Capability & render state cache
    private boolean mTexturing;
    private boolean mAlphaTest;
    private int mCapMask = CAP_DITHER; // GL_DITHER is enabled by default in OpenGL ES
    private float mAlphaRef;
    private int mBlendSrcRGB = GLES20.GL_ONE;
    private int mBlendDstRGB = GLES20.GL_ZERO;
    private int mBlendSrcAlpha = GLES20.GL_ONE;
    private int mBlendDstAlpha = GLES20.GL_ZERO;
    private int mBlendEqRGB = GLES20.GL_FUNC_ADD;
    private int mBlendEqAlpha = GLES20.GL_FUNC_ADD;
    private int mDepthFunc = GLES20.GL_LESS;
    private boolean mDepthMask = true;
    private int mColorMask = 0xF;
    private int mFrontFace = GLES20.GL_CCW;
    private int mCullFace = GLES20.GL_BACK;
    private float mLineWidth = 1.0f;
    private int mStencilFunc = GLES20.GL_ALWAYS;
    private int mStencilRef = 0;
    private int mStencilFuncMask = ~0;
    private int mStencilWriteMask = ~0;
    private int mStencilFail = GLES20.GL_KEEP;
    private int mStencilZFail = GLES20.GL_KEEP;
    private int mStencilZPass = GLES20.GL_KEEP;
    private int mViewportX, mViewportY, mViewportW = -1, mViewportH = -1;
    private int mScissorX, mScissorY, mScissorW = -1, mScissorH = -1;
    private float mClearR, mClearG, mClearB, mClearA;
    private float mClearDepth = 1.0f;
    private int mClearStencil = 0;
    private int mAttribMask = 0;

    // Texture unit cache
    private final int mMaxTextureSlots;
    private int mActiveUnit = 0;
    private int mTexture = 0;
    private final int[] mBoundTextures;
    private final HashSet<Integer> mMipmapped = new HashSet<Integer>();

    // Buffer bindings & triple-buffered streaming VBO ring + static quad IBO
    private int mArrayBuffer;
    private int mElementBuffer;
    private final int[] mBatchVbos = new int[VBO_RING_SIZE];
    private final int[] mBatchIbos = new int[VBO_RING_SIZE];
    private final int[] mBatchQuadVaos = new int[VBO_RING_SIZE];
    private final int[] mBatchGenericVaos = new int[VBO_RING_SIZE];
    private final boolean[] mRingUsedThisFrame = new boolean[VBO_RING_SIZE];
    private int mStaticQuadIbo;
    private int mRingIndex;
    private StatsHud mHud;
    private boolean mVboInitialized;
    private boolean mUseVboStreaming = true;
    private final int[] mTempIds = new int[2];

    // Dynamic batch storage
    private final int[] mData = new int[MAX_VERTICES * STRIDE];
    private final short[] mIndexData = new short[MAX_INDICES];
    private final ByteBuffer mBatch = ByteBuffer.allocateDirect(VERTEX_BUFFER_BYTES).order(ByteOrder.nativeOrder());
    private final IntBuffer mBatchInts = mBatch.asIntBuffer();
    private final ShortBuffer mIndices = ByteBuffer.allocateDirect(INDEX_BUFFER_BYTES).order(ByteOrder.nativeOrder()).asShortBuffer();
    private final int[] mBatchSlots;
    private int mBatchSlotCount;
    private int mCount;
    private int mIndexCount;
    private boolean mBatchIsPureQuads = true;

    // Programs & effects
    private final HashMap<Integer, Program> mEffectPrograms = new HashMap<Integer, Program>();
    private Program mBatchProgram;
    private Program mDefaultDirect;
    private ShaderEffect mEffect;
    private int mActiveProgramId;
    private float mActiveAlphaRef = Float.NaN;
    private int mActiveTextured = -1;
    private int mProjectionVersion = 1;
    private int mActiveMatrixVersion = 0;
    private boolean mActiveMatrixIsMvp = false;
    private final float[] mActiveMatrix = new float[16];
    private boolean mActiveMatrixValid;

    // Telemetry
    final RenderStats stats = new RenderStats();

    Es2GL() {
        for (int i = 0; i < 3; i++) {
            Matrix.setIdentityM(mStack[i][0], 0);
        }
        int[] query = new int[1];
        GLES20.glGetIntegerv(GLES20.GL_MAX_TEXTURE_IMAGE_UNITS, query, 0);
        int units = query[0];
        if (units < 1) {
            units = 1;
        } else if (units > MAX_TEX_SLOTS) {
            units = MAX_TEX_SLOTS;
        }
        mMaxTextureSlots = units;
        mBoundTextures = new int[mMaxTextureSlots];
        mBatchSlots = new int[mMaxTextureSlots];
    }

    int getMaxTextureSlots() {
        return mMaxTextureSlots;
    }

    void setVboStreamingEnabled(boolean enabled) {
        if (mUseVboStreaming != enabled) {
            flush();
            mUseVboStreaming = enabled;
        }
    }

    void beginFrame() {
        Arrays.fill(mRingUsedThisFrame, false);
        stats.beginFrame();
    }

    void endFrame() {
        flush();
        stats.endFrame();
    }

    /**
     * Draws the stats overlay after endFrame(), so it is not counted in the numbers it shows.
     */
    void drawStatsHud(int surfaceWidth, int surfaceHeight) {
        if (mHud == null) {
            mHud = new StatsHud();
        }
        boolean depth = (mCapMask & CAP_DEPTH_TEST) != 0;
        boolean blend = (mCapMask & CAP_BLEND) != 0;
        boolean scissor = (mCapMask & CAP_SCISSOR_TEST) != 0;
        boolean stencil = (mCapMask & CAP_STENCIL_TEST) != 0;
        boolean cull = (mCapMask & CAP_CULL_FACE) != 0;
        GLES20.glDisable(GLES20.GL_DEPTH_TEST);
        GLES20.glDisable(GLES20.GL_BLEND);
        GLES20.glDisable(GLES20.GL_SCISSOR_TEST);
        GLES20.glDisable(GLES20.GL_STENCIL_TEST);
        GLES20.glDisable(GLES20.GL_CULL_FACE);
        GLES20.glColorMask(true, true, true, true);
        GLES20.glViewport(0, 0, surfaceWidth, surfaceHeight);
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0);

        mHud.draw(stats, surfaceWidth, surfaceHeight);

        // Put back everything the state cache believes is current
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, mBoundTextures[0]);
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0 + mActiveUnit);
        if (mViewportW >= 0) {
            GLES20.glViewport(mViewportX, mViewportY, mViewportW, mViewportH);
        }
        GLES20.glColorMask((mColorMask & 1) != 0, (mColorMask & 2) != 0,
                (mColorMask & 4) != 0, (mColorMask & 8) != 0);
        if (depth) GLES20.glEnable(GLES20.GL_DEPTH_TEST);
        if (blend) GLES20.glEnable(GLES20.GL_BLEND);
        if (scissor) GLES20.glEnable(GLES20.GL_SCISSOR_TEST);
        if (stencil) GLES20.glEnable(GLES20.GL_STENCIL_TEST);
        if (cull) GLES20.glEnable(GLES20.GL_CULL_FACE);
        mActiveProgramId = 0;
        mActiveMatrixValid = false;
    }

    static int buildProgram(String vertexSource, String fragmentSource) {
        return new Program(vertexSource, fragmentSource, false, 1).id;
    }

    RenderStats getStats() {
        return stats;
    }

    /**
     * Releases all GPU programs and streaming buffers owned by this GL wrapper.
     */
    void dispose() {
        if (mHud != null) {
            mHud.dispose();
            mHud = null;
        }
        if (mBatchProgram != null) {
            GLES20.glDeleteProgram(mBatchProgram.id);
            mBatchProgram = null;
        }
        if (mDefaultDirect != null) {
            GLES20.glDeleteProgram(mDefaultDirect.id);
            mDefaultDirect = null;
        }
        for (Program p : mEffectPrograms.values()) {
            GLES20.glDeleteProgram(p.id);
        }
        mEffectPrograms.clear();
        if (mVboInitialized) {
            GLES20.glDeleteBuffers(VBO_RING_SIZE, mBatchVbos, 0);
            GLES20.glDeleteBuffers(VBO_RING_SIZE, mBatchIbos, 0);
            mTempIds[0] = mStaticQuadIbo;
            GLES20.glDeleteBuffers(1, mTempIds, 0);
            GLES30.glDeleteVertexArrays(VBO_RING_SIZE, mBatchQuadVaos, 0);
            GLES30.glDeleteVertexArrays(VBO_RING_SIZE, mBatchGenericVaos, 0);
            Arrays.fill(mBatchVbos, 0);
            Arrays.fill(mBatchIbos, 0);
            Arrays.fill(mBatchQuadVaos, 0);
            Arrays.fill(mBatchGenericVaos, 0);
            Arrays.fill(mRingUsedThisFrame, false);
            mStaticQuadIbo = 0;
            mRingIndex = 0;
            mVboInitialized = false;
        }
        mActiveProgramId = 0;
        mActiveMatrixValid = false;
        mCount = 0;
        mIndexCount = 0;
        mBatchSlotCount = 0;
        mBatchIsPureQuads = true;
        if (current == this) {
            current = null;
        }
    }

    private static int compile(int type, String source) {
        int shader = GLES20.glCreateShader(type);
        GLES20.glShaderSource(shader, source);
        GLES20.glCompileShader(shader);
        int[] status = new int[1];
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, status, 0);
        if (status[0] == 0) {
            String log = GLES20.glGetShaderInfoLog(shader);
            GLES20.glDeleteShader(shader);
            throw new RuntimeException(log);
        }
        return shader;
    }

    boolean isEffectActive(ShaderEffect effect) {
        return mEffect == effect;
    }

    void setEffect(ShaderEffect effect) {
        if (effect != mEffect) {
            flush();
            mEffect = effect;
        }
    }

    void releaseEffect(ShaderEffect effect) {
        if (mEffect == effect) {
            flush();
            mEffect = null;
        }
        Program removed = mEffectPrograms.remove(effect.program);
        if (removed != null) {
            if (mActiveProgramId == removed.id) {
                mActiveProgramId = 0;
                mActiveMatrixValid = false;
            }
            GLES20.glDeleteProgram(removed.id);
        }
    }

    private Program ensureBatchProgram() {
        if (mBatchProgram == null) {
            mBatchProgram = new Program(BATCH_VERTEX, buildMultiTexFragment(mMaxTextureSlots), true, mMaxTextureSlots);
            // Program constructor binds the new program to upload static sampler bindings
            mActiveProgramId = mBatchProgram.id;
            mActiveMatrixValid = false;
            mActiveTextured = -1;
            mActiveAlphaRef = Float.NaN;
        }
        return mBatchProgram;
    }

    private Program ensureDirectProgram() {
        if (mEffect == null) {
            if (mDefaultDirect == null) {
                mDefaultDirect = new Program(DIRECT_VERTEX, FRAGMENT, false, 1);
            }
            return mDefaultDirect;
        }
        if (mEffect.owner != this || mEffect.program == 0) {
            Program p = new Program(DIRECT_VERTEX, mEffect.fragment, false, 1);
            mEffect.program = p.id;
            mEffect.owner = this;
            mEffect.uniformsDirty = true;
            mEffectPrograms.put(p.id, p);
        }
        return mEffectPrograms.get(mEffect.program);
    }

    private void useProgram(Program program, float[] matrix, int texturedFlag, boolean isProjectionOnly) {
        boolean switched = (mActiveProgramId != program.id);
        if (switched) {
            GLES20.glUseProgram(program.id);
            mActiveProgramId = program.id;
            mActiveMatrixValid = false;
            mActiveTextured = -1;
            mActiveAlphaRef = Float.NaN;
            stats.shaderSwitches++;
        }
        boolean matrixChanged;
        if (isProjectionOnly) {
            matrixChanged = !mActiveMatrixValid || mActiveMatrixIsMvp || mActiveMatrixVersion != mProjectionVersion;
        } else {
            matrixChanged = !mActiveMatrixValid || !mActiveMatrixIsMvp || !Arrays.equals(mActiveMatrix, matrix);
        }
        if (matrixChanged) {
            GLES20.glUniformMatrix4fv(program.matrix, 1, false, matrix, 0);
            if (!isProjectionOnly) {
                System.arraycopy(matrix, 0, mActiveMatrix, 0, 16);
            }
            mActiveMatrixVersion = mProjectionVersion;
            mActiveMatrixIsMvp = !isProjectionOnly;
            mActiveMatrixValid = true;
        }
        if (program.textured >= 0 && mActiveTextured != texturedFlag) {
            GLES20.glUniform1i(program.textured, texturedFlag);
            mActiveTextured = texturedFlag;
        }
        float targetAlphaRef = mAlphaTest ? mAlphaRef : -1.0f;
        if (mActiveAlphaRef != targetAlphaRef) {
            GLES20.glUniform1f(program.alphaRef, targetAlphaRef);
            mActiveAlphaRef = targetAlphaRef;
        }
        if (!program.multiTex && mEffect != null && (switched || mEffect.uniformsDirty)) {
            mEffect.upload(program.id);
        }
    }

    private void recordBatchVertexLayout() {
        for (int i = 0; i < 4; i++) {
            GLES20.glEnableVertexAttribArray(i);
        }
        GLES20.glVertexAttribPointer(0, 3, GLES20.GL_FLOAT, false, STRIDE_BYTES, 0);
        GLES20.glVertexAttribPointer(1, 2, GLES20.GL_FLOAT, false, STRIDE_BYTES, 12);
        GLES20.glVertexAttribPointer(2, 4, GLES20.GL_UNSIGNED_BYTE, true, STRIDE_BYTES, 20);
        GLES20.glVertexAttribPointer(3, 1, GLES20.GL_FLOAT, false, STRIDE_BYTES, 24);
    }

    private void ensureBatchVbos() {
        if (mVboInitialized) {
            return;
        }
        GLES20.glGenBuffers(VBO_RING_SIZE, mBatchVbos, 0);
        GLES20.glGenBuffers(VBO_RING_SIZE, mBatchIbos, 0);
        mTempIds[0] = 0;
        GLES20.glGenBuffers(1, mTempIds, 0);
        mStaticQuadIbo = mTempIds[0];
        GLES30.glGenVertexArrays(VBO_RING_SIZE, mBatchQuadVaos, 0);
        GLES30.glGenVertexArrays(VBO_RING_SIZE, mBatchGenericVaos, 0);

        boolean ok = (mStaticQuadIbo != 0);
        for (int i = 0; i < VBO_RING_SIZE && ok; i++) {
            ok = (mBatchVbos[i] != 0 && mBatchIbos[i] != 0 && mBatchQuadVaos[i] != 0 && mBatchGenericVaos[i] != 0);
        }
        if (!ok) {
            GLES20.glDeleteBuffers(VBO_RING_SIZE, mBatchVbos, 0);
            GLES20.glDeleteBuffers(VBO_RING_SIZE, mBatchIbos, 0);
            if (mStaticQuadIbo != 0) {
                mTempIds[0] = mStaticQuadIbo;
                GLES20.glDeleteBuffers(1, mTempIds, 0);
            }
            GLES30.glDeleteVertexArrays(VBO_RING_SIZE, mBatchQuadVaos, 0);
            GLES30.glDeleteVertexArrays(VBO_RING_SIZE, mBatchGenericVaos, 0);
            Arrays.fill(mBatchVbos, 0);
            Arrays.fill(mBatchIbos, 0);
            Arrays.fill(mBatchQuadVaos, 0);
            Arrays.fill(mBatchGenericVaos, 0);
            mStaticQuadIbo = 0;
            mUseVboStreaming = false;
            return;
        }

        // Populate shared static quad index buffer once: (0,1,2, 2,1,3, ...)
        short[] quadIdx = new short[QUAD_INDEX_COUNT];
        for (int q = 0, v = 0, idx = 0; q < MAX_QUADS; q++, v += 4) {
            quadIdx[idx++] = (short) v;
            quadIdx[idx++] = (short) (v + 1);
            quadIdx[idx++] = (short) (v + 2);
            quadIdx[idx++] = (short) (v + 2);
            quadIdx[idx++] = (short) (v + 1);
            quadIdx[idx++] = (short) (v + 3);
        }
        mIndices.clear();
        mIndices.put(quadIdx, 0, QUAD_INDEX_COUNT);
        mIndices.position(0);
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, mStaticQuadIbo);
        GLES20.glBufferData(GLES20.GL_ELEMENT_ARRAY_BUFFER, QUAD_INDEX_COUNT * 2, mIndices, GLES20.GL_STATIC_DRAW);

        // Pre-allocate ring VBOs/IBOs and record VAO layouts once
        for (int i = 0; i < VBO_RING_SIZE; i++) {
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, mBatchVbos[i]);
            GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, VERTEX_BUFFER_BYTES, null, GLES20.GL_STREAM_DRAW);
            GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, mBatchIbos[i]);
            GLES20.glBufferData(GLES20.GL_ELEMENT_ARRAY_BUFFER, INDEX_BUFFER_BYTES, null, GLES20.GL_STREAM_DRAW);

            GLES30.glBindVertexArray(mBatchQuadVaos[i]);
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, mBatchVbos[i]);
            GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, mStaticQuadIbo);
            recordBatchVertexLayout();

            GLES30.glBindVertexArray(mBatchGenericVaos[i]);
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, mBatchVbos[i]);
            GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, mBatchIbos[i]);
            recordBatchVertexLayout();
        }
        GLES30.glBindVertexArray(0);
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, mArrayBuffer);
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, mElementBuffer);
        mVboInitialized = true;
    }

    private void setAttribEnabled(int index, boolean enabled) {
        int bit = 1 << index;
        if (enabled && (mAttribMask & bit) == 0) {
            GLES20.glEnableVertexAttribArray(index);
            mAttribMask |= bit;
        } else if (!enabled && (mAttribMask & bit) != 0) {
            GLES20.glDisableVertexAttribArray(index);
            mAttribMask &= ~bit;
        }
    }

    private void bindTextureOnUnit(int unit, int texId) {
        if (mBoundTextures[unit] == texId) {
            return;
        }
        if (mActiveUnit != unit) {
            GLES20.glActiveTexture(GLES20.GL_TEXTURE0 + unit);
            mActiveUnit = unit;
        }
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId);
        mBoundTextures[unit] = texId;
        stats.textureBinds++;
    }

    private boolean isTextureInBatch(int texId) {
        for (int i = 0; i < mBatchSlotCount; i++) {
            if (mBatchSlots[i] == texId) {
                return true;
            }
        }
        return false;
    }

    private int acquireTextureSlot(int texId) {
        for (int i = 0; i < mBatchSlotCount; i++) {
            if (mBatchSlots[i] == texId) {
                return i;
            }
        }
        if (mBatchSlotCount >= mMaxTextureSlots) {
            flush();
        }
        int slot = mBatchSlotCount++;
        mBatchSlots[slot] = texId;
        return slot;
    }

    private void materializeQuadIndices() {
        int quads = mCount >> 2;
        for (int q = 0, v = 0, out = 0; q < quads; q++, v += 4) {
            mIndexData[out++] = (short) v;
            mIndexData[out++] = (short) (v + 1);
            mIndexData[out++] = (short) (v + 2);
            mIndexData[out++] = (short) (v + 2);
            mIndexData[out++] = (short) (v + 1);
            mIndexData[out++] = (short) (v + 3);
        }
        mBatchIsPureQuads = false;
    }

    void flush() {
        if (mCount == 0) {
            return;
        }
        Program program = ensureBatchProgram();
        useProgram(program, top(1), 1, true);

        // Bind each texture assigned to this batch
        int prevUnit = mActiveUnit;
        for (int i = 0; i < mBatchSlotCount; i++) {
            bindTextureOnUnit(i, mBatchSlots[i]);
        }
        if (mActiveUnit != prevUnit) {
            GLES20.glActiveTexture(GLES20.GL_TEXTURE0 + prevUnit);
            mActiveUnit = prevUnit;
        }
        if (mBatchSlotCount > stats.maxBatchSlotsUsed) {
            stats.maxBatchSlotsUsed = mBatchSlotCount;
        }
        if (mCount > stats.peakBatchVertices) {
            stats.peakBatchVertices = mCount;
        }

        // Copy packed vertices into direct buffer once per flush
        mBatchInts.clear();
        mBatchInts.put(mData, 0, mCount * STRIDE);
        mBatch.position(0);

        if (mUseVboStreaming) {
            ensureBatchVbos();
        }
        if (mUseVboStreaming && mVboInitialized) {
            int slot = mRingIndex;
            mRingIndex = (slot + 1) % VBO_RING_SIZE;
            boolean orphan = mRingUsedThisFrame[slot];
            mRingUsedThisFrame[slot] = true;
            if (orphan) {
                stats.ringWraps++;
            }

            int vertBytes = mCount * STRIDE_BYTES;
            if (mBatchIsPureQuads) {
                GLES30.glBindVertexArray(mBatchQuadVaos[slot]);
                GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, mBatchVbos[slot]);
                if (orphan) {
                    GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, VERTEX_BUFFER_BYTES, null, GLES20.GL_STREAM_DRAW);
                }
                GLES20.glBufferSubData(GLES20.GL_ARRAY_BUFFER, 0, vertBytes, mBatch);
                stats.staticIboFlushes++;
            } else {
                mIndices.clear();
                mIndices.put(mIndexData, 0, mIndexCount);
                mIndices.position(0);
                int idxBytes = mIndexCount * 2;
                GLES30.glBindVertexArray(mBatchGenericVaos[slot]);
                GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, mBatchVbos[slot]);
                if (orphan) {
                    GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, VERTEX_BUFFER_BYTES, null, GLES20.GL_STREAM_DRAW);
                }
                GLES20.glBufferSubData(GLES20.GL_ARRAY_BUFFER, 0, vertBytes, mBatch);

                GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, mBatchIbos[slot]);
                if (orphan) {
                    GLES20.glBufferData(GLES20.GL_ELEMENT_ARRAY_BUFFER, INDEX_BUFFER_BYTES, null, GLES20.GL_STREAM_DRAW);
                }
                GLES20.glBufferSubData(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0, idxBytes, mIndices);
            }

            GLES20.glDrawElements(GLES20.GL_TRIANGLES, mIndexCount, GLES20.GL_UNSIGNED_SHORT, 0);

            GLES30.glBindVertexArray(0);
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, mArrayBuffer);
        } else {
            if (mBatchIsPureQuads) {
                materializeQuadIndices();
            }
            mIndices.clear();
            mIndices.put(mIndexData, 0, mIndexCount);
            mIndices.position(0);
            if (mArrayBuffer != 0) {
                GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0);
            }
            if (mElementBuffer != 0) {
                GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0);
            }
            for (int i = 0; i < 4; i++) {
                setAttribEnabled(i, true);
            }
            attributeClient(0, 3, GLES20.GL_FLOAT, false, 0);
            attributeClient(1, 2, GLES20.GL_FLOAT, false, 12);
            attributeClient(2, 4, GLES20.GL_UNSIGNED_BYTE, true, 20);
            attributeClient(3, 1, GLES20.GL_FLOAT, false, 24);
            GLES20.glDrawElements(GLES20.GL_TRIANGLES, mIndexCount, GLES20.GL_UNSIGNED_SHORT, mIndices);
            if (mArrayBuffer != 0) {
                GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, mArrayBuffer);
            }
            if (mElementBuffer != 0) {
                GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, mElementBuffer);
            }
        }

        stats.flushes++;
        stats.drawCalls++;
        stats.vertices += mCount;
        stats.triangles += mIndexCount / 3;

        mCount = 0;
        mIndexCount = 0;
        mBatchSlotCount = 0;
        mBatchIsPureQuads = true;
    }

    private void attributeClient(int index, int size, int type, boolean normalized, int offset) {
        mBatch.position(offset);
        GLES20.glVertexAttribPointer(index, size, type, normalized, STRIDE_BYTES, mBatch);
    }

    private float[] mvp() {
        Matrix.multiplyMM(mMvp, 0, top(1), 0, top(0), 0);
        return mMvp;
    }

    private static int channel(float value) {
        return value <= 0.0f ? 0 : (value >= 1.0f ? 255 : (int) (value * 255.0f + 0.5f));
    }

    private int color(int vertexIndex) {
        float r = mColor[0];
        float g = mColor[1];
        float b = mColor[2];
        float a = mColor[3];
        if (mCol.enabled) {
            r = mCol.size > 0 ? mCol.get(vertexIndex, 0) : 1.0f;
            g = mCol.size > 1 ? mCol.get(vertexIndex, 1) : 1.0f;
            b = mCol.size > 2 ? mCol.get(vertexIndex, 2) : 1.0f;
            a = mCol.size > 3 ? mCol.get(vertexIndex, 3) : 1.0f;
        }
        return channel(a) << 24 | channel(b) << 16 | channel(g) << 8 | channel(r);
    }

    private void add(float[] mv, int vertexIndex, int packedColor, int texSlotBits) {
        int out = mCount++ * STRIDE;
        float x = mPos.get(vertexIndex, 0);
        float y = mPos.get(vertexIndex, 1);
        float z = mPos.size > 2 ? mPos.get(vertexIndex, 2) : 0.0f;
        mData[out] = Float.floatToRawIntBits(mv[0] * x + mv[4] * y + mv[8] * z + mv[12]);
        mData[out + 1] = Float.floatToRawIntBits(mv[1] * x + mv[5] * y + mv[9] * z + mv[13]);
        mData[out + 2] = Float.floatToRawIntBits(mv[2] * x + mv[6] * y + mv[10] * z + mv[14]);
        if (texSlotBits != TEX_SLOT_NONE_BITS) {
            mData[out + 3] = Float.floatToRawIntBits(mTex.get(vertexIndex, 0));
            mData[out + 4] = Float.floatToRawIntBits(mTex.get(vertexIndex, 1));
        } else {
            mData[out + 3] = 0;
            mData[out + 4] = 0;
        }
        mData[out + 5] = packedColor;
        mData[out + 6] = texSlotBits;
    }

    private static final int TEX_SLOT_NONE_BITS = Float.floatToRawIntBits(-1.0f);

    private boolean batch(int mode, int first, int count, Buffer indices, int indexType) {
        // Custom ShaderEffects use single-texture direct path so user GLSL sees uSampler directly
        if (mEffect != null) {
            return false;
        }
        if (mode < GLES20.GL_TRIANGLES || mode > GLES20.GL_TRIANGLE_FAN
                || !mPos.enabled || !mPos.readable() || mPos.size > 3) {
            return false;
        }
        if ((mTex.enabled && !mTex.readable()) || (mCol.enabled && !mCol.readable())) {
            return false;
        }
        int vertexCount = mode == GLES20.GL_TRIANGLES ? (count / 3) * 3 : (count < 3 ? 0 : count);
        if (vertexCount > MAX_VERTICES) {
            return false;
        }
        float[] mv = top(0);
        if (mv[3] != 0.0f || mv[7] != 0.0f || mv[11] != 0.0f || mv[15] != 1.0f) {
            return false;
        }
        if (vertexCount == 0) {
            return true;
        }
        int indexCount = mode == GLES20.GL_TRIANGLES ? vertexCount : (vertexCount - 2) * 3;
        if (mCount > 0 && (mCount + vertexCount > MAX_VERTICES || mIndexCount + indexCount > MAX_INDICES)) {
            flush();
        }
        boolean textured = mTexturing && mTex.enabled && mTexture != 0;
        int texSlotBits = TEX_SLOT_NONE_BITS;
        if (textured) {
            int slot = acquireTextureSlot(mTexture);
            texSlotBits = Float.floatToRawIntBits((float) slot);
        }

        // Fast path for the dominant 2D sprite/rect case: unindexed 4-vertex GL_TRIANGLE_STRIP with FloatBuffer pos & solid color
        if (mode == GLES20.GL_TRIANGLE_STRIP && vertexCount == 4 && indices == null
                && !mCol.enabled && mPos.size == 2 && mPos.type == GLES20.GL_FLOAT
                && mPos.stride == 0 && mPos.data instanceof FloatBuffer
                && (!textured || (mTex.size == 2 && mTex.type == GLES20.GL_FLOAT
                && mTex.stride == 0 && mTex.data instanceof FloatBuffer))) {
            int solidColor = channel(mColor[3]) << 24 | channel(mColor[2]) << 16 | channel(mColor[1]) << 8 | channel(mColor[0]);
            FloatBuffer posBuf = (FloatBuffer) mPos.data;
            int pBase = posBuf.position() + first * 2;
            float m0 = mv[0], m1 = mv[1], m2 = mv[2];
            float m4 = mv[4], m5 = mv[5], m6 = mv[6];
            float m12 = mv[12], m13 = mv[13], m14 = mv[14];
            int out = mCount * STRIDE;
            if (textured) {
                FloatBuffer texBuf = (FloatBuffer) mTex.data;
                int tBase = texBuf.position() + first * 2;
                for (int i = 0; i < 4; i++, out += STRIDE) {
                    float x = posBuf.get(pBase + i * 2);
                    float y = posBuf.get(pBase + i * 2 + 1);
                    mData[out] = Float.floatToRawIntBits(m0 * x + m4 * y + m12);
                    mData[out + 1] = Float.floatToRawIntBits(m1 * x + m5 * y + m13);
                    mData[out + 2] = Float.floatToRawIntBits(m2 * x + m6 * y + m14);
                    mData[out + 3] = Float.floatToRawIntBits(texBuf.get(tBase + i * 2));
                    mData[out + 4] = Float.floatToRawIntBits(texBuf.get(tBase + i * 2 + 1));
                    mData[out + 5] = solidColor;
                    mData[out + 6] = texSlotBits;
                }
            } else {
                for (int i = 0; i < 4; i++, out += STRIDE) {
                    float x = posBuf.get(pBase + i * 2);
                    float y = posBuf.get(pBase + i * 2 + 1);
                    mData[out] = Float.floatToRawIntBits(m0 * x + m4 * y + m12);
                    mData[out + 1] = Float.floatToRawIntBits(m1 * x + m5 * y + m13);
                    mData[out + 2] = Float.floatToRawIntBits(m2 * x + m6 * y + m14);
                    mData[out + 3] = 0;
                    mData[out + 4] = 0;
                    mData[out + 5] = solidColor;
                    mData[out + 6] = texSlotBits;
                }
            }
            if (!mBatchIsPureQuads) {
                int base = mCount;
                int iOut = mIndexCount;
                mIndexData[iOut++] = (short) base;
                mIndexData[iOut++] = (short) (base + 1);
                mIndexData[iOut++] = (short) (base + 2);
                mIndexData[iOut++] = (short) (base + 2);
                mIndexData[iOut++] = (short) (base + 1);
                mIndexData[iOut++] = (short) (base + 3);
            }
            mCount += 4;
            mIndexCount += 6;
            stats.batchedDrawCalls++;
            stats.quadFastPathCalls++;
            return true;
        }

        // Generic batch path (materialize static quad indices once if mixing primitives)
        if (mBatchIsPureQuads) {
            if (mCount > 0) {
                materializeQuadIndices();
            } else {
                mBatchIsPureQuads = false;
            }
        }
        int base = mCount;
        int solidColor = mCol.enabled ? 0 : color(0);
        for (int i = 0; i < vertexCount; i++) {
            int idx = first + i;
            if (indices != null) {
                int pos = indices.position() + i;
                if (indices instanceof ShortBuffer) {
                    idx = first + (((ShortBuffer) indices).get(pos) & 0xFFFF);
                } else if (indexType == GLES20.GL_UNSIGNED_SHORT) {
                    idx = first + (((ByteBuffer) indices).getShort(indices.position() + i * 2) & 0xFFFF);
                } else {
                    idx = first + (((ByteBuffer) indices).get(pos) & 0xFF);
                }
            }
            add(mv, idx, mCol.enabled ? color(idx) : solidColor, texSlotBits);
        }
        int out = mIndexCount;
        if (mode == GLES20.GL_TRIANGLES) {
            for (int i = 0; i < vertexCount; i++) {
                mIndexData[out++] = (short) (base + i);
            }
        } else {
            for (int i = 0; i < vertexCount - 2; i++) {
                mIndexData[out++] = (short) (mode == GLES20.GL_TRIANGLE_FAN ? base : base + i + (i & 1));
                mIndexData[out++] = (short) (mode == GLES20.GL_TRIANGLE_FAN ? base + i + 1 : base + i + 1 - (i & 1));
                mIndexData[out++] = (short) (base + i + 2);
            }
        }
        mIndexCount = out;
        stats.batchedDrawCalls++;
        return true;
    }

    private void direct(int mode, int count) {
        flush();
        boolean textured = mTexturing && mTex.enabled && mTexture != 0;
        if (textured) {
            int prevUnit = mActiveUnit;
            bindTextureOnUnit(0, mTexture);
            if (mActiveUnit != prevUnit) {
                GLES20.glActiveTexture(GLES20.GL_TEXTURE0 + prevUnit);
                mActiveUnit = prevUnit;
            }
        }
        Program program = ensureDirectProgram();
        useProgram(program, mvp(), textured ? 1 : 0, false);
        setAttribEnabled(3, false);
        point(0, mPos);
        point(1, mTex);
        point(2, mCol);
        if (!mCol.enabled) {
            GLES20.glVertexAttrib4f(2, mColor[0], mColor[1], mColor[2], mColor[3]);
        }
        stats.directDrawCalls++;
        stats.drawCalls++;
        stats.vertices += count;
        if (mode == GLES20.GL_TRIANGLES) {
            stats.triangles += count / 3;
        } else if ((mode == GLES20.GL_TRIANGLE_STRIP || mode == GLES20.GL_TRIANGLE_FAN) && count >= 3) {
            stats.triangles += count - 2;
        }
    }

    private void point(int index, Pointer pointer) {
        if (!pointer.enabled) {
            setAttribEnabled(index, false);
            return;
        }
        setAttribEnabled(index, true);
        if (pointer.data == null) {
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, pointer.vbo);
            GLES20.glVertexAttribPointer(index, pointer.size, pointer.type, false, pointer.stride, pointer.offset);
        } else {
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0);
            GLES20.glVertexAttribPointer(index, pointer.size, pointer.type,
                    pointer.type == GLES20.GL_UNSIGNED_BYTE, pointer.stride, pointer.data);
        }
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, mArrayBuffer);
    }

    @Override
    public void glDrawArrays(int mode, int first, int count) {
        if (batch(mode, first, count, null, 0)) {
            return;
        }
        direct(mode, count);
        GLES20.glDrawArrays(mode, first, count);
    }

    @Override
    public void glDrawElements(int mode, int count, int type, Buffer indices) {
        if (mElementBuffer == 0 && batch(mode, 0, count, indices, type)) {
            return;
        }
        direct(mode, count);
        GLES20.glDrawElements(mode, count, type, indices);
    }

    void drawOffset(int mode, int count, int type, int offset) {
        direct(mode, count);
        GLES20.glDrawElements(mode, count, type, offset);
    }

    void vertexOffset(int size, int type, int stride, int offset) {
        mPos.set(size, type, stride, null);
        mPos.vbo = mArrayBuffer;
        mPos.offset = offset;
    }

    void bindBuffer(int target, int buffer) {
        if (target == GLES20.GL_ARRAY_BUFFER) {
            if (mArrayBuffer == buffer) {
                return;
            }
            mArrayBuffer = buffer;
        } else {
            if (mElementBuffer == buffer) {
                return;
            }
            mElementBuffer = buffer;
        }
        GLES20.glBindBuffer(target, buffer);
    }

    @Override
    public void glBufferSubData(int target, int offset, int size, Buffer data) {
        flush();
        GLES20.glBufferSubData(target, offset, size, data);
    }

    @Override
    public void glVertexPointer(int size, int type, int stride, Buffer pointer) {
        mPos.set(size, type, stride, pointer);
    }

    @Override
    public void glTexCoordPointer(int size, int type, int stride, Buffer pointer) {
        mTex.set(size, type, stride, pointer);
    }

    @Override
    public void glColorPointer(int size, int type, int stride, Buffer pointer) {
        mCol.set(size, type, stride, pointer);
    }

    @Override
    public void glColor4f(float red, float green, float blue, float alpha) {
        mColor[0] = red;
        mColor[1] = green;
        mColor[2] = blue;
        mColor[3] = alpha;
    }

    @Override
    public void glColor4ub(byte red, byte green, byte blue, byte alpha) {
        mColor[0] = (red & 0xFF) / 255.0f;
        mColor[1] = (green & 0xFF) / 255.0f;
        mColor[2] = (blue & 0xFF) / 255.0f;
        mColor[3] = (alpha & 0xFF) / 255.0f;
    }

    private void clientState(int array, boolean enabled) {
        if (array == GL10.GL_VERTEX_ARRAY) {
            mPos.enabled = enabled;
        } else if (array == GL10.GL_TEXTURE_COORD_ARRAY) {
            mTex.enabled = enabled;
        } else if (array == GL10.GL_COLOR_ARRAY) {
            mCol.enabled = enabled;
        }
    }

    @Override
    public void glEnableClientState(int array) {
        clientState(array, true);
    }

    @Override
    public void glDisableClientState(int array) {
        clientState(array, false);
    }

    private static int capBit(int cap) {
        switch (cap) {
            case GL10.GL_ALPHA_TEST:
                return CAP_ALPHA_TEST;
            case GLES20.GL_BLEND:
                return CAP_BLEND;
            case GLES20.GL_DEPTH_TEST:
                return CAP_DEPTH_TEST;
            case GLES20.GL_STENCIL_TEST:
                return CAP_STENCIL_TEST;
            case GLES20.GL_SCISSOR_TEST:
                return CAP_SCISSOR_TEST;
            case GLES20.GL_CULL_FACE:
                return CAP_CULL_FACE;
            case GLES20.GL_DITHER:
                return CAP_DITHER;
            case GLES20.GL_POLYGON_OFFSET_FILL:
                return CAP_POLYGON_OFFSET_FILL;
            default:
                return 0;
        }
    }

    private void capability(int cap, boolean enabled) {
        if (cap == GLES20.GL_TEXTURE_2D) {
            mTexturing = enabled;
            return;
        }
        int bit = capBit(cap);
        if (bit == 0) {
            return;
        }
        boolean currentlyEnabled = (mCapMask & bit) != 0;
        if (currentlyEnabled == enabled) {
            return;
        }
        if (enabled) {
            mCapMask |= bit;
        } else {
            mCapMask &= ~bit;
        }
        flush();
        if (bit == CAP_ALPHA_TEST) {
            mAlphaTest = enabled;
        } else if (enabled) {
            GLES20.glEnable(cap);
        } else {
            GLES20.glDisable(cap);
        }
    }

    @Override
    public void glEnable(int cap) {
        capability(cap, true);
    }

    @Override
    public void glDisable(int cap) {
        capability(cap, false);
    }

    @Override
    public boolean glIsEnabled(int cap) {
        if (cap == GLES20.GL_TEXTURE_2D) {
            return mTexturing;
        }
        int bit = capBit(cap);
        return bit != 0 ? (mCapMask & bit) != 0 : GLES20.glIsEnabled(cap);
    }

    @Override
    public void glAlphaFunc(int func, float ref) {
        if (ref != mAlphaRef) {
            flush();
            mAlphaRef = ref;
        }
    }

    @Override
    public void glHint(int target, int mode) {
    }

    @Override
    public void glShadeModel(int mode) {
    }

    @Override
    public void glFlush() {
        flush();
        GLES20.glFlush();
    }

    @Override
    public void glFinish() {
        flush();
        GLES20.glFinish();
    }

    private float[] top(int mode) {
        return mStack[mode][mTop[mode]];
    }

    private float[] top() {
        return top(mMode);
    }

    @Override
    public void glMatrixMode(int mode) {
        mMode = mode == GL10.GL_PROJECTION ? 1 : (mode == GL10.GL_TEXTURE ? 2 : 0);
    }

    private void beforeMatrixChange() {
        if (mMode == 1) {
            flush();
            mProjectionVersion++;
        }
    }

    @Override
    public void glLoadIdentity() {
        beforeMatrixChange();
        Matrix.setIdentityM(top(), 0);
    }

    @Override
    public void glLoadMatrixf(float[] m, int offset) {
        beforeMatrixChange();
        System.arraycopy(m, offset, top(), 0, 16);
    }

    @Override
    public void glPushMatrix() {
        int currentTop = mTop[mMode];
        if (currentTop + 1 >= MAX_STACK_DEPTH) {
            return;
        }
        System.arraycopy(mStack[mMode][currentTop], 0, mStack[mMode][currentTop + 1], 0, 16);
        mTop[mMode] = currentTop + 1;
    }

    @Override
    public void glPopMatrix() {
        beforeMatrixChange();
        if (mTop[mMode] > 0) {
            mTop[mMode]--;
        }
    }

    private void multiply(float[] m, int offset) {
        beforeMatrixChange();
        Matrix.multiplyMM(mTemp, 0, top(), 0, m, offset);
        System.arraycopy(mTemp, 0, top(), 0, 16);
    }

    @Override
    public void glMultMatrixf(float[] m, int offset) {
        multiply(m, offset);
    }

    @Override
    public void glTranslatef(float x, float y, float z) {
        if (x == 0.0f && y == 0.0f && z == 0.0f) {
            return;
        }
        beforeMatrixChange();
        float[] m = top();
        if (z == 0.0f) {
            m[12] += m[0] * x + m[4] * y;
            m[13] += m[1] * x + m[5] * y;
            m[14] += m[2] * x + m[6] * y;
            m[15] += m[3] * x + m[7] * y;
        } else {
            m[12] += m[0] * x + m[4] * y + m[8] * z;
            m[13] += m[1] * x + m[5] * y + m[9] * z;
            m[14] += m[2] * x + m[6] * y + m[10] * z;
            m[15] += m[3] * x + m[7] * y + m[11] * z;
        }
    }

    @Override
    public void glScalef(float x, float y, float z) {
        if (x == 1.0f && y == 1.0f && z == 1.0f) {
            return;
        }
        beforeMatrixChange();
        float[] m = top();
        if (x != 1.0f) {
            m[0] *= x; m[1] *= x; m[2] *= x; m[3] *= x;
        }
        if (y != 1.0f) {
            m[4] *= y; m[5] *= y; m[6] *= y; m[7] *= y;
        }
        if (z != 1.0f) {
            m[8] *= z; m[9] *= z; m[10] *= z; m[11] *= z;
        }
    }

    @Override
    public void glRotatef(float angle, float x, float y, float z) {
        if (angle == 0.0f) {
            return;
        }
        beforeMatrixChange();
        float[] m = top();
        if (x == 0.0f && y == 0.0f && z != 0.0f) {
            double rad = angle * (Math.PI / 180.0);
            float c = (float) Math.cos(rad);
            float s = (float) Math.sin(rad);
            if (z < 0.0f) {
                s = -s;
            }
            for (int i = 0; i < 4; i++) {
                float a = m[i];
                float b = m[4 + i];
                m[i] = a * c + b * s;
                m[4 + i] = b * c - a * s;
            }
        } else {
            Matrix.rotateM(m, 0, angle, x, y, z);
        }
    }

    @Override
    public void glOrthof(float left, float right, float bottom, float top, float zNear, float zFar) {
        Matrix.orthoM(mOrthoTemp, 0, left, right, bottom, top, zNear, zFar);
        multiply(mOrthoTemp, 0);
    }

    @Override
    public void glFrustumf(float left, float right, float bottom, float top, float zNear, float zFar) {
        Matrix.frustumM(mOrthoTemp, 0, left, right, bottom, top, zNear, zFar);
        multiply(mOrthoTemp, 0);
    }

    @Override
    public void glActiveTexture(int texture) {
        int unit = texture - GLES20.GL_TEXTURE0;
        if (unit >= 0 && unit < mMaxTextureSlots && unit != mActiveUnit) {
            mActiveUnit = unit;
            GLES20.glActiveTexture(texture);
        }
    }

    void prepareTextureUpload() {
        int targetTex = (mActiveUnit == 0) ? mTexture : mBoundTextures[mActiveUnit];
        if (isTextureInBatch(targetTex)) {
            flush();
        }
        if (mActiveUnit == 0 && mBoundTextures[0] != mTexture) {
            bindTextureOnUnit(0, mTexture);
        }
    }

    @Override
    public void glBindTexture(int target, int texture) {
        if (mActiveUnit == 0) {
            if (mTexture == texture) {
                return;
            }
            if (mEffect != null) {
                flush();
            }
            mTexture = texture;
            // Defer the actual GL bind in multi-texture batch mode; flush()/direct()/prepareTextureUpload() bind lazily.
            if (mEffect == null) {
                return;
            }
        }
        if (mBoundTextures[mActiveUnit] == texture) {
            return;
        }
        GLES20.glBindTexture(target, texture);
        mBoundTextures[mActiveUnit] = texture;
        stats.textureBinds++;
    }

    @Override
    public void glDeleteTextures(int n, int[] textures, int offset) {
        boolean needsFlush = false;
        for (int i = 0; i < n; i++) {
            int tex = textures[offset + i];
            if (isTextureInBatch(tex)) {
                needsFlush = true;
                break;
            }
        }
        if (needsFlush) {
            flush();
        }
        for (int i = 0; i < n; i++) {
            int tex = textures[offset + i];
            mMipmapped.remove(tex);
            if (tex == mTexture) {
                mTexture = 0;
            }
            for (int u = 0; u < mBoundTextures.length; u++) {
                if (mBoundTextures[u] == tex) {
                    mBoundTextures[u] = 0;
                }
            }
        }
        GLES20.glDeleteTextures(n, textures, offset);
    }

    @Override
    public void glTexParameterf(int target, int pname, float param) {
        if (pname == GL11.GL_GENERATE_MIPMAP) {
            if (param != 0.0f) {
                mMipmapped.add(mTexture);
            } else {
                mMipmapped.remove(mTexture);
            }
            return;
        }
        prepareTextureUpload();
        GLES20.glTexParameterf(target, pname, param);
    }

    @Override
    public void glTexParameteri(int target, int pname, int param) {
        if (pname == GL11.GL_GENERATE_MIPMAP) {
            if (param != 0) {
                mMipmapped.add(mTexture);
            } else {
                mMipmapped.remove(mTexture);
            }
            return;
        }
        prepareTextureUpload();
        GLES20.glTexParameteri(target, pname, param);
    }

    void mipmap(int target) {
        if (!mMipmapped.isEmpty() && mMipmapped.contains(mTexture)) {
            GLES20.glGenerateMipmap(target);
        }
    }

    @Override
    public void glGenerateMipmapOES(int target) {
        prepareTextureUpload();
        GLES20.glGenerateMipmap(target);
    }

    @Override
    public void glTexImage2D(int target, int level, int internalformat, int width, int height,
                             int border, int format, int type, Buffer pixels) {
        prepareTextureUpload();
        GLES20.glTexImage2D(target, level, internalformat, width, height, border, format, type, pixels);
        if (level == 0) {
            mipmap(target);
        }
    }

    @Override
    public void glTexSubImage2D(int target, int level, int xoffset, int yoffset, int width, int height,
                                int format, int type, Buffer pixels) {
        prepareTextureUpload();
        GLES20.glTexSubImage2D(target, level, xoffset, yoffset, width, height, format, type, pixels);
    }

    @Override
    public void glCompressedTexImage2D(int target, int level, int internalformat, int width, int height,
                                       int border, int imageSize, Buffer data) {
        prepareTextureUpload();
        GLES20.glCompressedTexImage2D(target, level, internalformat, width, height, border, imageSize, data);
    }

    @Override
    public void glCopyTexImage2D(int target, int level, int internalformat, int x, int y,
                                 int width, int height, int border) {
        flush();
        if (mBoundTextures[mActiveUnit] != (mActiveUnit == 0 ? mTexture : mBoundTextures[mActiveUnit])) {
            bindTextureOnUnit(mActiveUnit, mTexture);
        }
        GLES20.glCopyTexImage2D(target, level, internalformat, x, y, width, height, border);
    }

    @Override
    public void glCopyTexSubImage2D(int target, int level, int xoffset, int yoffset,
                                    int x, int y, int width, int height) {
        flush();
        if (mBoundTextures[mActiveUnit] != (mActiveUnit == 0 ? mTexture : mBoundTextures[mActiveUnit])) {
            bindTextureOnUnit(mActiveUnit, mTexture);
        }
        GLES20.glCopyTexSubImage2D(target, level, xoffset, yoffset, x, y, width, height);
    }

    @Override
    public void glPixelStorei(int pname, int param) {
        GLES20.glPixelStorei(pname, param);
    }

    @Override
    public String glGetString(int name) {
        String str = GLES20.glGetString(name);
        if (str == null) {
            str = "";
        }
        if (name == GLES20.GL_EXTENSIONS) {
            str = str + " GL_OES_texture_npot GL_OES_framebuffer_object GL_ARB_vertex_buffer_object GL_OES_stencil8 GL_OES_depth24";
        }
        return str;
    }

    @Override
    public void glGetIntegerv(int pname, int[] params, int offset) {
        if (pname == GL10.GL_MAX_TEXTURE_UNITS) {
            params[offset] = mMaxTextureSlots;
        } else if (pname == GL10.GL_MAX_MODELVIEW_STACK_DEPTH) {
            params[offset] = MAX_STACK_DEPTH;
        } else {
            GLES20.glGetIntegerv(pname, params, offset);
        }
    }

    @Override
    public void glGetIntegerv(int pname, IntBuffer params) {
        GLES20.glGetIntegerv(pname, params);
    }

    @Override
    public int glGetError() {
        return GLES20.glGetError();
    }

    @Override
    public int glCheckFramebufferStatusOES(int target) {
        return GLES20.glCheckFramebufferStatus(target);
    }

    @Override
    public void glClear(int mask) {
        flush();
        GLES20.glClear(mask);
    }

    @Override
    public void glClearColor(float red, float green, float blue, float alpha) {
        if (red == mClearR && green == mClearG && blue == mClearB && alpha == mClearA) {
            return;
        }
        mClearR = red;
        mClearG = green;
        mClearB = blue;
        mClearA = alpha;
        GLES20.glClearColor(red, green, blue, alpha);
    }

    @Override
    public void glClearDepthf(float depth) {
        if (depth == mClearDepth) {
            return;
        }
        mClearDepth = depth;
        GLES20.glClearDepthf(depth);
    }

    @Override
    public void glClearStencil(int s) {
        if (s == mClearStencil) {
            return;
        }
        mClearStencil = s;
        GLES20.glClearStencil(s);
    }

    @Override
    public void glColorMask(boolean red, boolean green, boolean blue, boolean alpha) {
        int mask = (red ? 1 : 0) | (green ? 2 : 0) | (blue ? 4 : 0) | (alpha ? 8 : 0);
        if (mask == mColorMask) {
            return;
        }
        flush();
        mColorMask = mask;
        GLES20.glColorMask(red, green, blue, alpha);
    }

    @Override
    public void glDepthFunc(int func) {
        if (func == mDepthFunc) {
            return;
        }
        flush();
        mDepthFunc = func;
        GLES20.glDepthFunc(func);
    }

    @Override
    public void glDepthMask(boolean flag) {
        if (flag == mDepthMask) {
            return;
        }
        flush();
        mDepthMask = flag;
        GLES20.glDepthMask(flag);
    }

    @Override
    public void glDepthRangef(float zNear, float zFar) {
        flush();
        GLES20.glDepthRangef(zNear, zFar);
    }

    @Override
    public void glCullFace(int mode) {
        if (mode == mCullFace) {
            return;
        }
        flush();
        mCullFace = mode;
        GLES20.glCullFace(mode);
    }

    @Override
    public void glFrontFace(int mode) {
        if (mode == mFrontFace) {
            return;
        }
        flush();
        mFrontFace = mode;
        GLES20.glFrontFace(mode);
    }

    @Override
    public void glLineWidth(float width) {
        if (width == mLineWidth) {
            return;
        }
        flush();
        mLineWidth = width;
        GLES20.glLineWidth(width);
    }

    @Override
    public void glPolygonOffset(float factor, float units) {
        flush();
        GLES20.glPolygonOffset(factor, units);
    }

    @Override
    public void glSampleCoverage(float value, boolean invert) {
        flush();
        GLES20.glSampleCoverage(value, invert);
    }

    @Override
    public void glReadPixels(int x, int y, int width, int height, int format, int type, Buffer pixels) {
        flush();
        GLES20.glReadPixels(x, y, width, height, format, type, pixels);
    }

    @Override
    public void glScissor(int x, int y, int width, int height) {
        if (x == mScissorX && y == mScissorY && width == mScissorW && height == mScissorH) {
            return;
        }
        flush();
        mScissorX = x;
        mScissorY = y;
        mScissorW = width;
        mScissorH = height;
        GLES20.glScissor(x, y, width, height);
    }

    @Override
    public void glViewport(int x, int y, int width, int height) {
        if (x == mViewportX && y == mViewportY && width == mViewportW && height == mViewportH) {
            return;
        }
        flush();
        mViewportX = x;
        mViewportY = y;
        mViewportW = width;
        mViewportH = height;
        GLES20.glViewport(x, y, width, height);
    }

    @Override
    public void glStencilFunc(int func, int ref, int mask) {
        if (func == mStencilFunc && ref == mStencilRef && mask == mStencilFuncMask) {
            return;
        }
        flush();
        mStencilFunc = func;
        mStencilRef = ref;
        mStencilFuncMask = mask;
        GLES20.glStencilFunc(func, ref, mask);
    }

    @Override
    public void glStencilMask(int mask) {
        if (mask == mStencilWriteMask) {
            return;
        }
        flush();
        mStencilWriteMask = mask;
        GLES20.glStencilMask(mask);
    }

    @Override
    public void glStencilOp(int fail, int zfail, int zpass) {
        if (fail == mStencilFail && zfail == mStencilZFail && zpass == mStencilZPass) {
            return;
        }
        flush();
        mStencilFail = fail;
        mStencilZFail = zfail;
        mStencilZPass = zpass;
        GLES20.glStencilOp(fail, zfail, zpass);
    }

    @Override
    public void glBlendFunc(int sfactor, int dfactor) {
        if (sfactor == mBlendSrcRGB && dfactor == mBlendDstRGB
                && sfactor == mBlendSrcAlpha && dfactor == mBlendDstAlpha) {
            return;
        }
        flush();
        mBlendSrcRGB = sfactor;
        mBlendDstRGB = dfactor;
        mBlendSrcAlpha = sfactor;
        mBlendDstAlpha = dfactor;
        GLES20.glBlendFunc(sfactor, dfactor);
    }

    @Override
    public void glBlendFuncSeparate(int srcRGB, int dstRGB, int srcAlpha, int dstAlpha) {
        if (srcRGB == mBlendSrcRGB && dstRGB == mBlendDstRGB
                && srcAlpha == mBlendSrcAlpha && dstAlpha == mBlendDstAlpha) {
            return;
        }
        flush();
        mBlendSrcRGB = srcRGB;
        mBlendDstRGB = dstRGB;
        mBlendSrcAlpha = srcAlpha;
        mBlendDstAlpha = dstAlpha;
        GLES20.glBlendFuncSeparate(srcRGB, dstRGB, srcAlpha, dstAlpha);
    }

    @Override
    public void glBlendEquation(int mode) {
        if (mode == mBlendEqRGB && mode == mBlendEqAlpha) {
            return;
        }
        flush();
        mBlendEqRGB = mode;
        mBlendEqAlpha = mode;
        GLES20.glBlendEquation(mode);
    }

    @Override
    public void glBlendEquationSeparate(int modeRGB, int modeAlpha) {
        if (modeRGB == mBlendEqRGB && modeAlpha == mBlendEqAlpha) {
            return;
        }
        flush();
        mBlendEqRGB = modeRGB;
        mBlendEqAlpha = modeAlpha;
        GLES20.glBlendEquationSeparate(modeRGB, modeAlpha);
    }

    @Override
    public void glGenTextures(int n, int[] textures, int offset) {
        GLES20.glGenTextures(n, textures, offset);
    }

    @Override
    public void glBindFramebufferOES(int target, int framebuffer) {
        flush();
        GLES20.glBindFramebuffer(target, framebuffer);
    }

    @Override
    public void glBindRenderbufferOES(int target, int renderbuffer) {
        flush();
        GLES20.glBindRenderbuffer(target, renderbuffer);
    }

    @Override
    public void glDeleteFramebuffersOES(int n, int[] framebuffers, int offset) {
        flush();
        GLES20.glDeleteFramebuffers(n, framebuffers, offset);
    }

    @Override
    public void glDeleteRenderbuffersOES(int n, int[] renderbuffers, int offset) {
        flush();
        GLES20.glDeleteRenderbuffers(n, renderbuffers, offset);
    }

    @Override
    public void glGenFramebuffersOES(int n, int[] framebuffers, int offset) {
        flush();
        GLES20.glGenFramebuffers(n, framebuffers, offset);
    }

    @Override
    public void glGenRenderbuffersOES(int n, int[] renderbuffers, int offset) {
        flush();
        GLES20.glGenRenderbuffers(n, renderbuffers, offset);
    }

    @Override
    public void glFramebufferRenderbufferOES(int target, int attachment, int renderbuffertarget, int renderbuffer) {
        flush();
        GLES20.glFramebufferRenderbuffer(target, attachment, renderbuffertarget, renderbuffer);
    }

    @Override
    public void glFramebufferTexture2DOES(int target, int attachment, int textarget, int texture, int level) {
        flush();
        GLES20.glFramebufferTexture2D(target, attachment, textarget, texture, level);
    }

    @Override
    public void glRenderbufferStorageOES(int target, int internalformat, int width, int height) {
        flush();
        GLES20.glRenderbufferStorage(target, internalformat, width, height);
    }

    private static final class Pointer {
        int size;
        int type;
        int stride;
        int vbo;
        int offset;
        Buffer data;
        boolean enabled;

        private Pointer() {
        }

        void set(int size, int type, int stride, Buffer data) {
            this.size = size;
            this.type = type;
            this.stride = stride;
            this.data = data;
        }

        boolean readable() {
            return data instanceof FloatBuffer || data instanceof ByteBuffer;
        }

        float get(int index, int component) {
            boolean isByte = type == GLES20.GL_UNSIGNED_BYTE;
            int step = stride != 0 ? stride : size * (isByte ? 1 : 4);
            if (data instanceof FloatBuffer) {
                return ((FloatBuffer) data).get(data.position() + index * step / 4 + component);
            }
            ByteBuffer bb = (ByteBuffer) data;
            int off = bb.position() + index * step + component * (isByte ? 1 : 4);
            return isByte ? (bb.get(off) & 0xFF) / 255.0f : bb.getFloat(off);
        }
    }

    private static final class Program {
        final int id = GLES20.glCreateProgram();
        final int matrix;
        final int textured;
        final int alphaRef;
        final boolean multiTex;

        Program(String vertexSource, String fragmentSource, boolean multiTex, int texSlots) {
            this.multiTex = multiTex;
            int vs = compile(GLES20.GL_VERTEX_SHADER, vertexSource);
            int fs = compile(GLES20.GL_FRAGMENT_SHADER, fragmentSource);
            GLES20.glAttachShader(id, vs);
            GLES20.glAttachShader(id, fs);
            GLES20.glBindAttribLocation(id, 0, "aPos");
            GLES20.glBindAttribLocation(id, 1, "aTex");
            GLES20.glBindAttribLocation(id, 2, "aColor");
            if (multiTex) {
                GLES20.glBindAttribLocation(id, 3, "aTexIndex");
            }
            GLES20.glLinkProgram(id);
            GLES20.glDeleteShader(vs);
            GLES20.glDeleteShader(fs);
            int[] status = new int[1];
            GLES20.glGetProgramiv(id, GLES20.GL_LINK_STATUS, status, 0);
            if (status[0] == 0) {
                String log = GLES20.glGetProgramInfoLog(id);
                GLES20.glDeleteProgram(id);
                throw new RuntimeException(log);
            }
            matrix = GLES20.glGetUniformLocation(id, "uMatrix");
            textured = multiTex ? -1 : GLES20.glGetUniformLocation(id, "uTextured");
            alphaRef = GLES20.glGetUniformLocation(id, "uAlphaRef");
            if (multiTex) {
                GLES20.glUseProgram(id);
                for (int i = 0; i < texSlots; i++) {
                    int loc = GLES20.glGetUniformLocation(id, "uTex" + i);
                    if (loc >= 0) {
                        GLES20.glUniform1i(loc, i);
                    }
                }
            }
        }
    }
}
