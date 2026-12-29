package com.funzio.pure2D.gl.es2;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.opengl.GLES20;
import android.opengl.GLES30;
import android.opengl.GLUtils;
import java.util.Locale;

/**
 * Cocos2d-style stats overlay (vertices, draw calls, FPS / CPU ms) in the bottom-left corner.
 * The text is re-rasterized twice a second; other frames only draw one textured quad.
 * All methods must be called on the GL thread.
 */
final class StatsHud {
    private static final long REFRESH_NS = 500000000L;

    private static final String VERTEX =
            "#version 300 es\n"
            + "uniform vec2 uSize; out vec2 vTex;"
            + "void main() { vec2 p = vec2(float(gl_VertexID & 1), float(gl_VertexID >> 1));"
            + "vTex = vec2(p.x, 1.0 - p.y); gl_Position = vec4(p * uSize - 1.0, 0.0, 1.0); }";

    private static final String FRAGMENT =
            "#version 300 es\n"
            + "precision mediump float; uniform sampler2D uSampler; in vec2 vTex; out vec4 fragColor;"
            + "void main() { fragColor = texture(uSampler, vTex); }";

    private final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private Bitmap mBitmap;
    private Canvas mCanvas;
    private int mProgram;
    private int mSizeLocation;
    private int mTexture;
    private int mVao;
    private float mTextSize;
    private long mLastRefreshNs;

    StatsHud() {
        mPaint.setTypeface(Typeface.MONOSPACE);
        mPaint.setColor(Color.WHITE);
    }

    /** Expects texture unit 0 active and depth, blend, scissor, stencil and cull disabled. */
    void draw(RenderStats stats, int width, int height) {
        if (width <= 0 || height <= 0) {
            return;
        }
        if (mProgram == 0) {
            create();
        }
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, mTexture);

        float textSize = Math.max(14, Math.min(width, height) / 32);
        long now = System.nanoTime();
        if (textSize != mTextSize || now - mLastRefreshNs >= REFRESH_NS) {
            mTextSize = textSize;
            mLastRefreshNs = now;
            rasterize(stats);
        }

        GLES20.glUseProgram(mProgram);
        GLES20.glUniform2f(mSizeLocation, 2f * mBitmap.getWidth() / width, 2f * mBitmap.getHeight() / height);
        GLES30.glBindVertexArray(mVao);
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4);
        GLES30.glBindVertexArray(0);
    }

    private void create() {
        mProgram = Es2GL.buildProgram(VERTEX, FRAGMENT);
        mSizeLocation = GLES20.glGetUniformLocation(mProgram, "uSize");
        int[] id = new int[1];
        GLES30.glGenVertexArrays(1, id, 0);
        mVao = id[0];
        GLES20.glGenTextures(1, id, 0);
        mTexture = id[0];
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, mTexture);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_NEAREST);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_NEAREST);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE);
    }

    private void rasterize(RenderStats stats) {
        mPaint.setTextSize(mTextSize);
        String[] lines = {
                String.format(Locale.US, "GL verts: %7d", stats.getLastVertices()),
                String.format(Locale.US, "GL calls: %7d", stats.getLastDrawCalls()),
                String.format(Locale.US, "%5.1f / %5.1f ms", stats.getLastAvgFps(), stats.getLastFrameTimeMs()),
        };
        // Fixed size, so a shorter number never leaves old pixels behind
        int w = (int) Math.ceil(mPaint.measureText("GL verts: 0000000 "));
        int h = (int) Math.ceil(mTextSize * 1.2f * lines.length + mTextSize * 0.3f);
        if (mBitmap == null || mBitmap.getWidth() != w || mBitmap.getHeight() != h) {
            if (mBitmap != null) {
                mBitmap.recycle();
            }
            mBitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            mCanvas = new Canvas(mBitmap);
        }
        mBitmap.eraseColor(Color.BLACK);
        for (int i = 0; i < lines.length; i++) {
            mCanvas.drawText(lines[i], mTextSize * 0.3f, mTextSize * (1.1f + 1.2f * i), mPaint);
        }
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, mBitmap, 0);
    }

    void dispose() {
        if (mProgram != 0) {
            GLES20.glDeleteProgram(mProgram);
            GLES20.glDeleteTextures(1, new int[] { mTexture }, 0);
            GLES30.glDeleteVertexArrays(1, new int[] { mVao }, 0);
            mProgram = 0;
        }
        if (mBitmap != null) {
            mBitmap.recycle();
            mBitmap = null;
        }
    }
}
