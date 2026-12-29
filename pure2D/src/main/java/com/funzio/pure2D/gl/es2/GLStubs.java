package com.funzio.pure2D.gl.es2;

import android.util.Log;
import java.nio.Buffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import javax.microedition.khronos.opengles.GL11;
import javax.microedition.khronos.opengles.GL11ExtensionPack;

abstract class GLStubs implements GL11, GL11ExtensionPack {
    GLStubs() {
    }

    private static void missing(String string) {
        Log.w("Pure2D", "Not ported: " + string);
    }

    @Override
    public void glActiveTexture(int n) {
        missing("glActiveTexture");
    }

    @Override
    public void glAlphaFunc(int n, float f) {
        missing("glAlphaFunc");
    }

    @Override
    public void glAlphaFuncx(int n, int n2) {
        missing("glAlphaFuncx");
    }

    @Override
    public void glBindTexture(int n, int n2) {
        missing("glBindTexture");
    }

    @Override
    public void glBlendFunc(int n, int n2) {
        missing("glBlendFunc");
    }

    @Override
    public void glClear(int n) {
        missing("glClear");
    }

    @Override
    public void glClearColor(float f, float f2, float f3, float f4) {
        missing("glClearColor");
    }

    @Override
    public void glClearColorx(int n, int n2, int n3, int n4) {
        missing("glClearColorx");
    }

    @Override
    public void glClearDepthf(float f) {
        missing("glClearDepthf");
    }

    @Override
    public void glClearDepthx(int n) {
        missing("glClearDepthx");
    }

    @Override
    public void glClearStencil(int n) {
        missing("glClearStencil");
    }

    @Override
    public void glClientActiveTexture(int n) {
        missing("glClientActiveTexture");
    }

    @Override
    public void glColor4f(float f, float f2, float f3, float f4) {
        missing("glColor4f");
    }

    @Override
    public void glColor4x(int n, int n2, int n3, int n4) {
        missing("glColor4x");
    }

    @Override
    public void glColorMask(boolean bl, boolean bl2, boolean bl3, boolean bl4) {
        missing("glColorMask");
    }

    @Override
    public void glColorPointer(int n, int n2, int n3, Buffer buffer) {
        missing("glColorPointer");
    }

    @Override
    public void glCompressedTexImage2D(int n, int n2, int n3, int n4, int n5, int n6, int n7, Buffer buffer) {
        missing("glCompressedTexImage2D");
    }

    @Override
    public void glCompressedTexSubImage2D(int n, int n2, int n3, int n4, int n5, int n6, int n7, int n8, Buffer buffer) {
        missing("glCompressedTexSubImage2D");
    }

    @Override
    public void glCopyTexImage2D(int n, int n2, int n3, int n4, int n5, int n6, int n7, int n8) {
        missing("glCopyTexImage2D");
    }

    @Override
    public void glCopyTexSubImage2D(int n, int n2, int n3, int n4, int n5, int n6, int n7, int n8) {
        missing("glCopyTexSubImage2D");
    }

    @Override
    public void glCullFace(int n) {
        missing("glCullFace");
    }

    @Override
    public void glDeleteTextures(int n, int[] nArray, int n2) {
        missing("glDeleteTextures");
    }

    @Override
    public void glDeleteTextures(int n, IntBuffer intBuffer) {
        missing("glDeleteTextures");
    }

    @Override
    public void glDepthFunc(int n) {
        missing("glDepthFunc");
    }

    @Override
    public void glDepthMask(boolean bl) {
        missing("glDepthMask");
    }

    @Override
    public void glDepthRangef(float f, float f2) {
        missing("glDepthRangef");
    }

    @Override
    public void glDepthRangex(int n, int n2) {
        missing("glDepthRangex");
    }

    @Override
    public void glDisable(int n) {
        missing("glDisable");
    }

    @Override
    public void glDisableClientState(int n) {
        missing("glDisableClientState");
    }

    @Override
    public void glDrawArrays(int n, int n2, int n3) {
        missing("glDrawArrays");
    }

    @Override
    public void glDrawElements(int n, int n2, int n3, Buffer buffer) {
        missing("glDrawElements");
    }

    @Override
    public void glEnable(int n) {
        missing("glEnable");
    }

    @Override
    public void glEnableClientState(int n) {
        missing("glEnableClientState");
    }

    @Override
    public void glFinish() {
        missing("glFinish");
    }

    @Override
    public void glFlush() {
        missing("glFlush");
    }

    @Override
    public void glFogf(int n, float f) {
        missing("glFogf");
    }

    @Override
    public void glFogfv(int n, float[] fArray, int n2) {
        missing("glFogfv");
    }

    @Override
    public void glFogfv(int n, FloatBuffer floatBuffer) {
        missing("glFogfv");
    }

    @Override
    public void glFogx(int n, int n2) {
        missing("glFogx");
    }

    @Override
    public void glFogxv(int n, int[] nArray, int n2) {
        missing("glFogxv");
    }

    @Override
    public void glFogxv(int n, IntBuffer intBuffer) {
        missing("glFogxv");
    }

    @Override
    public void glFrontFace(int n) {
        missing("glFrontFace");
    }

    @Override
    public void glFrustumf(float f, float f2, float f3, float f4, float f5, float f6) {
        missing("glFrustumf");
    }

    @Override
    public void glFrustumx(int n, int n2, int n3, int n4, int n5, int n6) {
        missing("glFrustumx");
    }

    @Override
    public void glGenTextures(int n, int[] nArray, int n2) {
        missing("glGenTextures");
    }

    @Override
    public void glGenTextures(int n, IntBuffer intBuffer) {
        missing("glGenTextures");
    }

    @Override
    public int glGetError() {
        missing("glGetError");
        return 0;
    }

    @Override
    public void glGetIntegerv(int n, int[] nArray, int n2) {
        missing("glGetIntegerv");
    }

    @Override
    public void glGetIntegerv(int n, IntBuffer intBuffer) {
        missing("glGetIntegerv");
    }

    @Override
    public String glGetString(int n) {
        missing("glGetString");
        return null;
    }

    @Override
    public void glHint(int n, int n2) {
        missing("glHint");
    }

    @Override
    public void glLightModelf(int n, float f) {
        missing("glLightModelf");
    }

    @Override
    public void glLightModelfv(int n, float[] fArray, int n2) {
        missing("glLightModelfv");
    }

    @Override
    public void glLightModelfv(int n, FloatBuffer floatBuffer) {
        missing("glLightModelfv");
    }

    @Override
    public void glLightModelx(int n, int n2) {
        missing("glLightModelx");
    }

    @Override
    public void glLightModelxv(int n, int[] nArray, int n2) {
        missing("glLightModelxv");
    }

    @Override
    public void glLightModelxv(int n, IntBuffer intBuffer) {
        missing("glLightModelxv");
    }

    @Override
    public void glLightf(int n, int n2, float f) {
        missing("glLightf");
    }

    @Override
    public void glLightfv(int n, int n2, float[] fArray, int n3) {
        missing("glLightfv");
    }

    @Override
    public void glLightfv(int n, int n2, FloatBuffer floatBuffer) {
        missing("glLightfv");
    }

    @Override
    public void glLightx(int n, int n2, int n3) {
        missing("glLightx");
    }

    @Override
    public void glLightxv(int n, int n2, int[] nArray, int n3) {
        missing("glLightxv");
    }

    @Override
    public void glLightxv(int n, int n2, IntBuffer intBuffer) {
        missing("glLightxv");
    }

    @Override
    public void glLineWidth(float f) {
        missing("glLineWidth");
    }

    @Override
    public void glLineWidthx(int n) {
        missing("glLineWidthx");
    }

    @Override
    public void glLoadIdentity() {
        missing("glLoadIdentity");
    }

    @Override
    public void glLoadMatrixf(float[] fArray, int n) {
        missing("glLoadMatrixf");
    }

    @Override
    public void glLoadMatrixf(FloatBuffer floatBuffer) {
        missing("glLoadMatrixf");
    }

    @Override
    public void glLoadMatrixx(int[] nArray, int n) {
        missing("glLoadMatrixx");
    }

    @Override
    public void glLoadMatrixx(IntBuffer intBuffer) {
        missing("glLoadMatrixx");
    }

    @Override
    public void glLogicOp(int n) {
        missing("glLogicOp");
    }

    @Override
    public void glMaterialf(int n, int n2, float f) {
        missing("glMaterialf");
    }

    @Override
    public void glMaterialfv(int n, int n2, float[] fArray, int n3) {
        missing("glMaterialfv");
    }

    @Override
    public void glMaterialfv(int n, int n2, FloatBuffer floatBuffer) {
        missing("glMaterialfv");
    }

    @Override
    public void glMaterialx(int n, int n2, int n3) {
        missing("glMaterialx");
    }

    @Override
    public void glMaterialxv(int n, int n2, int[] nArray, int n3) {
        missing("glMaterialxv");
    }

    @Override
    public void glMaterialxv(int n, int n2, IntBuffer intBuffer) {
        missing("glMaterialxv");
    }

    @Override
    public void glMatrixMode(int n) {
        missing("glMatrixMode");
    }

    @Override
    public void glMultMatrixf(float[] fArray, int n) {
        missing("glMultMatrixf");
    }

    @Override
    public void glMultMatrixf(FloatBuffer floatBuffer) {
        missing("glMultMatrixf");
    }

    @Override
    public void glMultMatrixx(int[] nArray, int n) {
        missing("glMultMatrixx");
    }

    @Override
    public void glMultMatrixx(IntBuffer intBuffer) {
        missing("glMultMatrixx");
    }

    @Override
    public void glMultiTexCoord4f(int n, float f, float f2, float f3, float f4) {
        missing("glMultiTexCoord4f");
    }

    @Override
    public void glMultiTexCoord4x(int n, int n2, int n3, int n4, int n5) {
        missing("glMultiTexCoord4x");
    }

    @Override
    public void glNormal3f(float f, float f2, float f3) {
        missing("glNormal3f");
    }

    @Override
    public void glNormal3x(int n, int n2, int n3) {
        missing("glNormal3x");
    }

    @Override
    public void glNormalPointer(int n, int n2, Buffer buffer) {
        missing("glNormalPointer");
    }

    @Override
    public void glOrthof(float f, float f2, float f3, float f4, float f5, float f6) {
        missing("glOrthof");
    }

    @Override
    public void glOrthox(int n, int n2, int n3, int n4, int n5, int n6) {
        missing("glOrthox");
    }

    @Override
    public void glPixelStorei(int n, int n2) {
        missing("glPixelStorei");
    }

    @Override
    public void glPointSize(float f) {
        missing("glPointSize");
    }

    @Override
    public void glPointSizex(int n) {
        missing("glPointSizex");
    }

    @Override
    public void glPolygonOffset(float f, float f2) {
        missing("glPolygonOffset");
    }

    @Override
    public void glPolygonOffsetx(int n, int n2) {
        missing("glPolygonOffsetx");
    }

    @Override
    public void glPopMatrix() {
        missing("glPopMatrix");
    }

    @Override
    public void glPushMatrix() {
        missing("glPushMatrix");
    }

    @Override
    public void glReadPixels(int n, int n2, int n3, int n4, int n5, int n6, Buffer buffer) {
        missing("glReadPixels");
    }

    @Override
    public void glRotatef(float f, float f2, float f3, float f4) {
        missing("glRotatef");
    }

    @Override
    public void glRotatex(int n, int n2, int n3, int n4) {
        missing("glRotatex");
    }

    @Override
    public void glSampleCoverage(float f, boolean bl) {
        missing("glSampleCoverage");
    }

    @Override
    public void glSampleCoveragex(int n, boolean bl) {
        missing("glSampleCoveragex");
    }

    @Override
    public void glScalef(float f, float f2, float f3) {
        missing("glScalef");
    }

    @Override
    public void glScalex(int n, int n2, int n3) {
        missing("glScalex");
    }

    @Override
    public void glScissor(int n, int n2, int n3, int n4) {
        missing("glScissor");
    }

    @Override
    public void glShadeModel(int n) {
        missing("glShadeModel");
    }

    @Override
    public void glStencilFunc(int n, int n2, int n3) {
        missing("glStencilFunc");
    }

    @Override
    public void glStencilMask(int n) {
        missing("glStencilMask");
    }

    @Override
    public void glStencilOp(int n, int n2, int n3) {
        missing("glStencilOp");
    }

    @Override
    public void glTexCoordPointer(int n, int n2, int n3, Buffer buffer) {
        missing("glTexCoordPointer");
    }

    @Override
    public void glTexEnvf(int n, int n2, float f) {
        missing("glTexEnvf");
    }

    @Override
    public void glTexEnvfv(int n, int n2, float[] fArray, int n3) {
        missing("glTexEnvfv");
    }

    @Override
    public void glTexEnvfv(int n, int n2, FloatBuffer floatBuffer) {
        missing("glTexEnvfv");
    }

    @Override
    public void glTexEnvx(int n, int n2, int n3) {
        missing("glTexEnvx");
    }

    @Override
    public void glTexEnvxv(int n, int n2, int[] nArray, int n3) {
        missing("glTexEnvxv");
    }

    @Override
    public void glTexEnvxv(int n, int n2, IntBuffer intBuffer) {
        missing("glTexEnvxv");
    }

    @Override
    public void glTexImage2D(int n, int n2, int n3, int n4, int n5, int n6, int n7, int n8, Buffer buffer) {
        missing("glTexImage2D");
    }

    @Override
    public void glTexParameterf(int n, int n2, float f) {
        missing("glTexParameterf");
    }

    @Override
    public void glTexParameterx(int n, int n2, int n3) {
        missing("glTexParameterx");
    }

    @Override
    public void glTexSubImage2D(int n, int n2, int n3, int n4, int n5, int n6, int n7, int n8, Buffer buffer) {
        missing("glTexSubImage2D");
    }

    @Override
    public void glTranslatef(float f, float f2, float f3) {
        missing("glTranslatef");
    }

    @Override
    public void glTranslatex(int n, int n2, int n3) {
        missing("glTranslatex");
    }

    @Override
    public void glVertexPointer(int n, int n2, int n3, Buffer buffer) {
        missing("glVertexPointer");
    }

    @Override
    public void glViewport(int n, int n2, int n3, int n4) {
        missing("glViewport");
    }

    @Override
    public void glGetPointerv(int n, Buffer[] bufferArray) {
        missing("glGetPointerv");
    }

    @Override
    public void glBindBuffer(int n, int n2) {
        missing("glBindBuffer");
    }

    @Override
    public void glBufferData(int n, int n2, Buffer buffer, int n3) {
        missing("glBufferData");
    }

    @Override
    public void glBufferSubData(int n, int n2, int n3, Buffer buffer) {
        missing("glBufferSubData");
    }

    @Override
    public void glClipPlanef(int n, float[] fArray, int n2) {
        missing("glClipPlanef");
    }

    @Override
    public void glClipPlanef(int n, FloatBuffer floatBuffer) {
        missing("glClipPlanef");
    }

    @Override
    public void glClipPlanex(int n, int[] nArray, int n2) {
        missing("glClipPlanex");
    }

    @Override
    public void glClipPlanex(int n, IntBuffer intBuffer) {
        missing("glClipPlanex");
    }

    @Override
    public void glColor4ub(byte by, byte by2, byte by3, byte by4) {
        missing("glColor4ub");
    }

    @Override
    public void glColorPointer(int n, int n2, int n3, int n4) {
        missing("glColorPointer");
    }

    @Override
    public void glDeleteBuffers(int n, int[] nArray, int n2) {
        missing("glDeleteBuffers");
    }

    @Override
    public void glDeleteBuffers(int n, IntBuffer intBuffer) {
        missing("glDeleteBuffers");
    }

    @Override
    public void glDrawElements(int n, int n2, int n3, int n4) {
        missing("glDrawElements");
    }

    @Override
    public void glGenBuffers(int n, int[] nArray, int n2) {
        missing("glGenBuffers");
    }

    @Override
    public void glGenBuffers(int n, IntBuffer intBuffer) {
        missing("glGenBuffers");
    }

    @Override
    public void glGetBooleanv(int n, boolean[] blArray, int n2) {
        missing("glGetBooleanv");
    }

    @Override
    public void glGetBooleanv(int n, IntBuffer intBuffer) {
        missing("glGetBooleanv");
    }

    @Override
    public void glGetBufferParameteriv(int n, int n2, int[] nArray, int n3) {
        missing("glGetBufferParameteriv");
    }

    @Override
    public void glGetBufferParameteriv(int n, int n2, IntBuffer intBuffer) {
        missing("glGetBufferParameteriv");
    }

    @Override
    public void glGetClipPlanef(int n, float[] fArray, int n2) {
        missing("glGetClipPlanef");
    }

    @Override
    public void glGetClipPlanef(int n, FloatBuffer floatBuffer) {
        missing("glGetClipPlanef");
    }

    @Override
    public void glGetClipPlanex(int n, int[] nArray, int n2) {
        missing("glGetClipPlanex");
    }

    @Override
    public void glGetClipPlanex(int n, IntBuffer intBuffer) {
        missing("glGetClipPlanex");
    }

    @Override
    public void glGetFixedv(int n, int[] nArray, int n2) {
        missing("glGetFixedv");
    }

    @Override
    public void glGetFixedv(int n, IntBuffer intBuffer) {
        missing("glGetFixedv");
    }

    @Override
    public void glGetFloatv(int n, float[] fArray, int n2) {
        missing("glGetFloatv");
    }

    @Override
    public void glGetFloatv(int n, FloatBuffer floatBuffer) {
        missing("glGetFloatv");
    }

    @Override
    public void glGetLightfv(int n, int n2, float[] fArray, int n3) {
        missing("glGetLightfv");
    }

    @Override
    public void glGetLightfv(int n, int n2, FloatBuffer floatBuffer) {
        missing("glGetLightfv");
    }

    @Override
    public void glGetLightxv(int n, int n2, int[] nArray, int n3) {
        missing("glGetLightxv");
    }

    @Override
    public void glGetLightxv(int n, int n2, IntBuffer intBuffer) {
        missing("glGetLightxv");
    }

    @Override
    public void glGetMaterialfv(int n, int n2, float[] fArray, int n3) {
        missing("glGetMaterialfv");
    }

    @Override
    public void glGetMaterialfv(int n, int n2, FloatBuffer floatBuffer) {
        missing("glGetMaterialfv");
    }

    @Override
    public void glGetMaterialxv(int n, int n2, int[] nArray, int n3) {
        missing("glGetMaterialxv");
    }

    @Override
    public void glGetMaterialxv(int n, int n2, IntBuffer intBuffer) {
        missing("glGetMaterialxv");
    }

    @Override
    public void glGetTexEnviv(int n, int n2, int[] nArray, int n3) {
        missing("glGetTexEnviv");
    }

    @Override
    public void glGetTexEnviv(int n, int n2, IntBuffer intBuffer) {
        missing("glGetTexEnviv");
    }

    @Override
    public void glGetTexEnvxv(int n, int n2, int[] nArray, int n3) {
        missing("glGetTexEnvxv");
    }

    @Override
    public void glGetTexEnvxv(int n, int n2, IntBuffer intBuffer) {
        missing("glGetTexEnvxv");
    }

    @Override
    public void glGetTexParameterfv(int n, int n2, float[] fArray, int n3) {
        missing("glGetTexParameterfv");
    }

    @Override
    public void glGetTexParameterfv(int n, int n2, FloatBuffer floatBuffer) {
        missing("glGetTexParameterfv");
    }

    @Override
    public void glGetTexParameteriv(int n, int n2, int[] nArray, int n3) {
        missing("glGetTexParameteriv");
    }

    @Override
    public void glGetTexParameteriv(int n, int n2, IntBuffer intBuffer) {
        missing("glGetTexParameteriv");
    }

    @Override
    public void glGetTexParameterxv(int n, int n2, int[] nArray, int n3) {
        missing("glGetTexParameterxv");
    }

    @Override
    public void glGetTexParameterxv(int n, int n2, IntBuffer intBuffer) {
        missing("glGetTexParameterxv");
    }

    @Override
    public boolean glIsBuffer(int n) {
        missing("glIsBuffer");
        return false;
    }

    @Override
    public boolean glIsEnabled(int n) {
        missing("glIsEnabled");
        return false;
    }

    @Override
    public boolean glIsTexture(int n) {
        missing("glIsTexture");
        return false;
    }

    @Override
    public void glNormalPointer(int n, int n2, int n3) {
        missing("glNormalPointer");
    }

    @Override
    public void glPointParameterf(int n, float f) {
        missing("glPointParameterf");
    }

    @Override
    public void glPointParameterfv(int n, float[] fArray, int n2) {
        missing("glPointParameterfv");
    }

    @Override
    public void glPointParameterfv(int n, FloatBuffer floatBuffer) {
        missing("glPointParameterfv");
    }

    @Override
    public void glPointParameterx(int n, int n2) {
        missing("glPointParameterx");
    }

    @Override
    public void glPointParameterxv(int n, int[] nArray, int n2) {
        missing("glPointParameterxv");
    }

    @Override
    public void glPointParameterxv(int n, IntBuffer intBuffer) {
        missing("glPointParameterxv");
    }

    @Override
    public void glPointSizePointerOES(int n, int n2, Buffer buffer) {
        missing("glPointSizePointerOES");
    }

    @Override
    public void glTexCoordPointer(int n, int n2, int n3, int n4) {
        missing("glTexCoordPointer");
    }

    @Override
    public void glTexEnvi(int n, int n2, int n3) {
        missing("glTexEnvi");
    }

    @Override
    public void glTexEnviv(int n, int n2, int[] nArray, int n3) {
        missing("glTexEnviv");
    }

    @Override
    public void glTexEnviv(int n, int n2, IntBuffer intBuffer) {
        missing("glTexEnviv");
    }

    @Override
    public void glTexParameterfv(int n, int n2, float[] fArray, int n3) {
        missing("glTexParameterfv");
    }

    @Override
    public void glTexParameterfv(int n, int n2, FloatBuffer floatBuffer) {
        missing("glTexParameterfv");
    }

    @Override
    public void glTexParameteri(int n, int n2, int n3) {
        missing("glTexParameteri");
    }

    @Override
    public void glTexParameteriv(int n, int n2, int[] nArray, int n3) {
        missing("glTexParameteriv");
    }

    @Override
    public void glTexParameteriv(int n, int n2, IntBuffer intBuffer) {
        missing("glTexParameteriv");
    }

    @Override
    public void glTexParameterxv(int n, int n2, int[] nArray, int n3) {
        missing("glTexParameterxv");
    }

    @Override
    public void glTexParameterxv(int n, int n2, IntBuffer intBuffer) {
        missing("glTexParameterxv");
    }

    @Override
    public void glVertexPointer(int n, int n2, int n3, int n4) {
        missing("glVertexPointer");
    }

    @Override
    public void glBindFramebufferOES(int n, int n2) {
        missing("glBindFramebufferOES");
    }

    @Override
    public void glBindRenderbufferOES(int n, int n2) {
        missing("glBindRenderbufferOES");
    }

    @Override
    public void glBlendEquation(int n) {
        missing("glBlendEquation");
    }

    @Override
    public void glBlendEquationSeparate(int n, int n2) {
        missing("glBlendEquationSeparate");
    }

    @Override
    public void glBlendFuncSeparate(int n, int n2, int n3, int n4) {
        missing("glBlendFuncSeparate");
    }

    @Override
    public int glCheckFramebufferStatusOES(int n) {
        missing("glCheckFramebufferStatusOES");
        return 0;
    }

    @Override
    public void glDeleteFramebuffersOES(int n, int[] nArray, int n2) {
        missing("glDeleteFramebuffersOES");
    }

    @Override
    public void glDeleteFramebuffersOES(int n, IntBuffer intBuffer) {
        missing("glDeleteFramebuffersOES");
    }

    @Override
    public void glDeleteRenderbuffersOES(int n, int[] nArray, int n2) {
        missing("glDeleteRenderbuffersOES");
    }

    @Override
    public void glDeleteRenderbuffersOES(int n, IntBuffer intBuffer) {
        missing("glDeleteRenderbuffersOES");
    }

    @Override
    public void glFramebufferRenderbufferOES(int n, int n2, int n3, int n4) {
        missing("glFramebufferRenderbufferOES");
    }

    @Override
    public void glFramebufferTexture2DOES(int n, int n2, int n3, int n4, int n5) {
        missing("glFramebufferTexture2DOES");
    }

    @Override
    public void glGenerateMipmapOES(int n) {
        missing("glGenerateMipmapOES");
    }

    @Override
    public void glGenFramebuffersOES(int n, int[] nArray, int n2) {
        missing("glGenFramebuffersOES");
    }

    @Override
    public void glGenFramebuffersOES(int n, IntBuffer intBuffer) {
        missing("glGenFramebuffersOES");
    }

    @Override
    public void glGenRenderbuffersOES(int n, int[] nArray, int n2) {
        missing("glGenRenderbuffersOES");
    }

    @Override
    public void glGenRenderbuffersOES(int n, IntBuffer intBuffer) {
        missing("glGenRenderbuffersOES");
    }

    @Override
    public void glGetFramebufferAttachmentParameterivOES(int n, int n2, int n3, int[] nArray, int n4) {
        missing("glGetFramebufferAttachmentParameterivOES");
    }

    @Override
    public void glGetFramebufferAttachmentParameterivOES(int n, int n2, int n3, IntBuffer intBuffer) {
        missing("glGetFramebufferAttachmentParameterivOES");
    }

    @Override
    public void glGetRenderbufferParameterivOES(int n, int n2, int[] nArray, int n3) {
        missing("glGetRenderbufferParameterivOES");
    }

    @Override
    public void glGetRenderbufferParameterivOES(int n, int n2, IntBuffer intBuffer) {
        missing("glGetRenderbufferParameterivOES");
    }

    @Override
    public void glGetTexGenfv(int n, int n2, float[] fArray, int n3) {
        missing("glGetTexGenfv");
    }

    @Override
    public void glGetTexGenfv(int n, int n2, FloatBuffer floatBuffer) {
        missing("glGetTexGenfv");
    }

    @Override
    public void glGetTexGeniv(int n, int n2, int[] nArray, int n3) {
        missing("glGetTexGeniv");
    }

    @Override
    public void glGetTexGeniv(int n, int n2, IntBuffer intBuffer) {
        missing("glGetTexGeniv");
    }

    @Override
    public void glGetTexGenxv(int n, int n2, int[] nArray, int n3) {
        missing("glGetTexGenxv");
    }

    @Override
    public void glGetTexGenxv(int n, int n2, IntBuffer intBuffer) {
        missing("glGetTexGenxv");
    }

    @Override
    public boolean glIsFramebufferOES(int n) {
        missing("glIsFramebufferOES");
        return false;
    }

    @Override
    public boolean glIsRenderbufferOES(int n) {
        missing("glIsRenderbufferOES");
        return false;
    }

    @Override
    public void glRenderbufferStorageOES(int n, int n2, int n3, int n4) {
        missing("glRenderbufferStorageOES");
    }

    @Override
    public void glTexGenf(int n, int n2, float f) {
        missing("glTexGenf");
    }

    @Override
    public void glTexGenfv(int n, int n2, float[] fArray, int n3) {
        missing("glTexGenfv");
    }

    @Override
    public void glTexGenfv(int n, int n2, FloatBuffer floatBuffer) {
        missing("glTexGenfv");
    }

    @Override
    public void glTexGeni(int n, int n2, int n3) {
        missing("glTexGeni");
    }

    @Override
    public void glTexGeniv(int n, int n2, int[] nArray, int n3) {
        missing("glTexGeniv");
    }

    @Override
    public void glTexGeniv(int n, int n2, IntBuffer intBuffer) {
        missing("glTexGeniv");
    }

    @Override
    public void glTexGenx(int n, int n2, int n3) {
        missing("glTexGenx");
    }

    @Override
    public void glTexGenxv(int n, int n2, int[] nArray, int n3) {
        missing("glTexGenxv");
    }

    @Override
    public void glTexGenxv(int n, int n2, IntBuffer intBuffer) {
        missing("glTexGenxv");
    }
}
