package com.funzio.pure2D.gl.es2;

import android.opengl.GLES20;
import java.nio.Buffer;

public final class Compat11 {
    public static void glBindBuffer(int target, int buffer) {
        Es2GL.current.bindBuffer(target, buffer);
    }

    public static void glBufferData(int target, int size, Buffer data, int usage) {
        Es2GL.current.flush();
        GLES20.glBufferData(target, size, data, usage);
    }

    public static void glDeleteBuffers(int n, int[] buffers, int offset) {
        Es2GL.current.flush();
        GLES20.glDeleteBuffers(n, buffers, offset);
    }

    public static void glGenBuffers(int n, int[] buffers, int offset) {
        GLES20.glGenBuffers(n, buffers, offset);
    }

    public static void glBlendFuncSeparateOES(int srcRGB, int dstRGB, int srcAlpha, int dstAlpha) {
        Es2GL.current.glBlendFuncSeparate(srcRGB, dstRGB, srcAlpha, dstAlpha);
    }

    public static void glVertexPointer(int size, int type, int stride, int offset) {
        Es2GL.current.vertexOffset(size, type, stride, offset);
    }

    public static void glDrawArrays(int mode, int first, int count) {
        Es2GL.current.glDrawArrays(mode, first, count);
    }

    public static void glDrawElements(int mode, int count, int type, int offset) {
        Es2GL.current.drawOffset(mode, count, type, offset);
    }
}
