package com.funzio.pure2D.gl.es2;

import android.graphics.Bitmap;
import android.opengl.GLUtils;

public final class CompatUtils {
    public static void texImage2D(int target, int level, Bitmap bitmap, int border) {
        if (Es2GL.current != null) {
            Es2GL.current.prepareTextureUpload();
        }
        GLUtils.texImage2D(target, level, bitmap, border);
        if (Es2GL.current != null) {
            Es2GL.current.mipmap(target);
        }
    }
}
