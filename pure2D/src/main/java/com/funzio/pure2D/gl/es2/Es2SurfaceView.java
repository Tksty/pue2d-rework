package com.funzio.pure2D.gl.es2;

import android.content.Context;
import android.opengl.GLSurfaceView;
import android.util.AttributeSet;
import javax.microedition.khronos.egl.EGL10;
import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.egl.EGLContext;
import javax.microedition.khronos.opengles.GL;
import javax.microedition.khronos.opengles.GL10;

public class Es2SurfaceView extends GLSurfaceView {
    private Es2GL mEs2GL;
    private volatile boolean mVboStreamingEnabled = true;
    private volatile boolean mDisplayStats = true;

    public Es2SurfaceView(Context context) {
        super(context);
        init();
    }

    public Es2SurfaceView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        setEGLContextClientVersion(3);
        setGLWrapper(new GLSurfaceView.GLWrapper() {
            private EGLContext mContext;
            private Es2GL mGL;

            @Override
            public GL wrap(GL gl) {
                EGLContext ctx = ((EGL10) EGLContext.getEGL()).eglGetCurrentContext();
                if (mGL == null || !ctx.equals(mContext)) {
                    if (mGL != null) {
                        mGL.dispose();
                    }
                    mContext = ctx;
                    mGL = new Es2GL();
                    mGL.setVboStreamingEnabled(mVboStreamingEnabled);
                    mEs2GL = mGL;
                }
                Es2GL.current = mGL;
                return mGL;
            }
        });
    }

    /**
     * Returns per-frame rendering telemetry for the active ES 3.0 renderer, or {@code null} before surface creation.
     */
    public RenderStats getRenderStats() {
        return mEs2GL != null ? mEs2GL.getStats() : null;
    }

    /**
     * Enables or disables GPU VBO/IBO streaming (with buffer orphaning) for the dynamic sprite batch.
     */
    public void setVboStreamingEnabled(boolean enabled) {
        mVboStreamingEnabled = enabled;
        if (mEs2GL != null) {
            mEs2GL.setVboStreamingEnabled(enabled);
        }
    }

    public boolean isVboStreamingEnabled() {
        return mVboStreamingEnabled;
    }

    /**
     * Returns the number of texture units available for multi-texture sprite batching, or 0 before surface creation.
     */
    public int getMaxBatchTextureSlots() {
        return mEs2GL != null ? mEs2GL.getMaxTextureSlots() : 0;
    }

    /**
     * Shows or hides the on-screen FPS / draw call overlay (shown by default).
     */
    public void setDisplayStats(boolean display) {
        mDisplayStats = display;
    }

    public boolean isDisplayStats() {
        return mDisplayStats;
    }

    @Override
    public void setRenderer(final GLSurfaceView.Renderer renderer) {
        super.setRenderer(new GLSurfaceView.Renderer() {
            private int mWidth;
            private int mHeight;

            @Override
            public void onSurfaceCreated(GL10 gl, EGLConfig config) {
                renderer.onSurfaceCreated(gl, config);
            }

            @Override
            public void onSurfaceChanged(GL10 gl, int width, int height) {
                mWidth = width;
                mHeight = height;
                renderer.onSurfaceChanged(gl, width, height);
            }

            @Override
            public void onDrawFrame(GL10 gl) {
                if (Es2GL.current != null) {
                    Es2GL.current.beginFrame();
                }
                renderer.onDrawFrame(gl);
                if (Es2GL.current != null) {
                    Es2GL.current.endFrame();
                    if (mDisplayStats) {
                        Es2GL.current.drawStatsHud(mWidth, mHeight);
                    }
                }
            }
        });
    }
}
