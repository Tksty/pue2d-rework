package com.funzio.pure2D.gl.es2;

/**
 * Per-frame rendering telemetry for profiling draw calls, batching efficiency,
 * state changes, and frame timing.
 */
public final class RenderStats {
    public int drawCalls;
    public int batchedDrawCalls;
    public int directDrawCalls;
    public int flushes;
    public int vertices;
    public int triangles;
    public int textureBinds;
    public int maxBatchSlotsUsed;
    public int shaderSwitches;
    public int quadFastPathCalls;
    public int staticIboFlushes;
    public int ringWraps;
    public int peakBatchVertices;
    public float frameTimeMs;
    public float avgFps;

    // Last completed frame snapshot (safe to read between frames)
    private int mLastDrawCalls;
    private int mLastBatchedDrawCalls;
    private int mLastDirectDrawCalls;
    private int mLastFlushes;
    private int mLastVertices;
    private int mLastTriangles;
    private int mLastTextureBinds;
    private int mLastMaxBatchSlotsUsed;
    private int mLastShaderSwitches;
    private int mLastQuadFastPathCalls;
    private int mLastStaticIboFlushes;
    private int mLastRingWraps;
    private int mLastPeakBatchVertices;
    private float mLastFrameTimeMs;
    private float mLastAvgFps;

    private long mFrameStartNs;
    private long mFpsWindowStartNs;
    private int mFpsFrameCount;

    public void beginFrame() {
        drawCalls = 0;
        batchedDrawCalls = 0;
        directDrawCalls = 0;
        flushes = 0;
        vertices = 0;
        triangles = 0;
        textureBinds = 0;
        maxBatchSlotsUsed = 0;
        shaderSwitches = 0;
        quadFastPathCalls = 0;
        staticIboFlushes = 0;
        ringWraps = 0;
        peakBatchVertices = 0;
        mFrameStartNs = System.nanoTime();
        if (mFpsWindowStartNs == 0) {
            mFpsWindowStartNs = mFrameStartNs;
        }
    }

    public void endFrame() {
        long now = System.nanoTime();
        if (mFrameStartNs != 0) {
            frameTimeMs = (now - mFrameStartNs) / 1_000_000.0f;
        }
        mFpsFrameCount++;
        long elapsedNs = now - mFpsWindowStartNs;
        if (elapsedNs >= 500_000_000L) {
            avgFps = mFpsFrameCount * 1_000_000_000.0f / elapsedNs;
            mFpsFrameCount = 0;
            mFpsWindowStartNs = now;
        }

        mLastDrawCalls = drawCalls;
        mLastBatchedDrawCalls = batchedDrawCalls;
        mLastDirectDrawCalls = directDrawCalls;
        mLastFlushes = flushes;
        mLastVertices = vertices;
        mLastTriangles = triangles;
        mLastTextureBinds = textureBinds;
        mLastMaxBatchSlotsUsed = maxBatchSlotsUsed;
        mLastShaderSwitches = shaderSwitches;
        mLastQuadFastPathCalls = quadFastPathCalls;
        mLastStaticIboFlushes = staticIboFlushes;
        mLastRingWraps = ringWraps;
        mLastPeakBatchVertices = peakBatchVertices;
        mLastFrameTimeMs = frameTimeMs;
        mLastAvgFps = avgFps;
    }

    public int getLastDrawCalls() {
        return mLastDrawCalls;
    }

    public int getLastBatchedDrawCalls() {
        return mLastBatchedDrawCalls;
    }

    public int getLastDirectDrawCalls() {
        return mLastDirectDrawCalls;
    }

    public int getLastFlushes() {
        return mLastFlushes;
    }

    public int getLastVertices() {
        return mLastVertices;
    }

    public int getLastTriangles() {
        return mLastTriangles;
    }

    public int getLastTextureBinds() {
        return mLastTextureBinds;
    }

    public int getLastMaxBatchSlotsUsed() {
        return mLastMaxBatchSlotsUsed;
    }

    public int getLastShaderSwitches() {
        return mLastShaderSwitches;
    }

    public int getLastQuadFastPathCalls() {
        return mLastQuadFastPathCalls;
    }

    public int getLastStaticIboFlushes() {
        return mLastStaticIboFlushes;
    }

    public int getLastRingWraps() {
        return mLastRingWraps;
    }

    public int getLastPeakBatchVertices() {
        return mLastPeakBatchVertices;
    }

    public float getLastFrameTimeMs() {
        return mLastFrameTimeMs;
    }

    public float getLastAvgFps() {
        return mLastAvgFps;
    }

    public String toSummaryString() {
        return String.format(
                "FPS: %.1f (%.2f ms) | DC: %d (batch:%d quad:%d direct:%d) | Flushes: %d (staticIBO:%d wraps:%d) | Tris: %d | Verts: %d (peak:%d) | TexBinds: %d (slots:%d) | Shaders: %d",
                mLastAvgFps, mLastFrameTimeMs, mLastDrawCalls, mLastBatchedDrawCalls,
                mLastQuadFastPathCalls, mLastDirectDrawCalls, mLastFlushes,
                mLastStaticIboFlushes, mLastRingWraps, mLastTriangles, mLastVertices,
                mLastPeakBatchVertices, mLastTextureBinds, mLastMaxBatchSlotsUsed,
                mLastShaderSwitches);
    }
}
