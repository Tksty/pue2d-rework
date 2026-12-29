package com.funzio.pure2D.animators;

import android.view.animation.Interpolator;

/**
 * Cocos2d-style easing interpolators (zero-allocation singletons) compatible with
 * all {@link TweenAnimator}-based Pure2D animators.
 */
public final class Easing {
    private static final float BACK_S = 1.70158f;
    private static final float BACK_S_IN_OUT = BACK_S * 1.525f;
    private static final float TWO_PI = (float) (Math.PI * 2.0);
    private static final float HALF_PI = (float) (Math.PI * 0.5);

    private Easing() {
    }

    public static final Interpolator LINEAR = new Interpolator() {
        @Override
        public float getInterpolation(final float t) {
            return t;
        }
    };

    public static final Interpolator QUAD_IN = new Interpolator() {
        @Override
        public float getInterpolation(final float t) {
            return t * t;
        }
    };

    public static final Interpolator QUAD_OUT = new Interpolator() {
        @Override
        public float getInterpolation(final float t) {
            return t * (2f - t);
        }
    };

    public static final Interpolator QUAD_IN_OUT = new Interpolator() {
        @Override
        public float getInterpolation(final float t) {
            return t < 0.5f ? 2f * t * t : -1f + (4f - 2f * t) * t;
        }
    };

    public static final Interpolator CUBIC_IN = new Interpolator() {
        @Override
        public float getInterpolation(final float t) {
            return t * t * t;
        }
    };

    public static final Interpolator CUBIC_OUT = new Interpolator() {
        @Override
        public float getInterpolation(final float t) {
            final float p = t - 1f;
            return p * p * p + 1f;
        }
    };

    public static final Interpolator CUBIC_IN_OUT = new Interpolator() {
        @Override
        public float getInterpolation(final float t) {
            if (t < 0.5f) {
                return 4f * t * t * t;
            }
            final float p = 2f * t - 2f;
            return 0.5f * p * p * p + 1f;
        }
    };

    public static final Interpolator SINE_IN = new Interpolator() {
        @Override
        public float getInterpolation(final float t) {
            return 1f - (float) Math.cos(t * HALF_PI);
        }
    };

    public static final Interpolator SINE_OUT = new Interpolator() {
        @Override
        public float getInterpolation(final float t) {
            return (float) Math.sin(t * HALF_PI);
        }
    };

    public static final Interpolator SINE_IN_OUT = new Interpolator() {
        @Override
        public float getInterpolation(final float t) {
            return -0.5f * ((float) Math.cos(Math.PI * t) - 1f);
        }
    };

    public static final Interpolator EXPO_IN = new Interpolator() {
        @Override
        public float getInterpolation(final float t) {
            return t == 0f ? 0f : (float) Math.pow(2.0, 10.0 * (t - 1.0));
        }
    };

    public static final Interpolator EXPO_OUT = new Interpolator() {
        @Override
        public float getInterpolation(final float t) {
            return t == 1f ? 1f : 1f - (float) Math.pow(2.0, -10.0 * t);
        }
    };

    public static final Interpolator EXPO_IN_OUT = new Interpolator() {
        @Override
        public float getInterpolation(final float t) {
            if (t == 0f) {
                return 0f;
            }
            if (t == 1f) {
                return 1f;
            }
            final float p = t * 2f;
            if (p < 1f) {
                return 0.5f * (float) Math.pow(2.0, 10.0 * (p - 1.0));
            }
            return 0.5f * (2f - (float) Math.pow(2.0, -10.0 * (p - 1.0)));
        }
    };

    public static final Interpolator CIRC_IN = new Interpolator() {
        @Override
        public float getInterpolation(final float t) {
            return 1f - (float) Math.sqrt(Math.max(0f, 1f - t * t));
        }
    };

    public static final Interpolator CIRC_OUT = new Interpolator() {
        @Override
        public float getInterpolation(final float t) {
            final float p = t - 1f;
            return (float) Math.sqrt(Math.max(0f, 1f - p * p));
        }
    };

    public static final Interpolator CIRC_IN_OUT = new Interpolator() {
        @Override
        public float getInterpolation(final float t) {
            final float p = t * 2f;
            if (p < 1f) {
                return -0.5f * ((float) Math.sqrt(Math.max(0f, 1f - p * p)) - 1f);
            }
            final float q = p - 2f;
            return 0.5f * ((float) Math.sqrt(Math.max(0f, 1f - q * q)) + 1f);
        }
    };

    public static final Interpolator BACK_IN = new Interpolator() {
        @Override
        public float getInterpolation(final float t) {
            return t * t * ((BACK_S + 1f) * t - BACK_S);
        }
    };

    public static final Interpolator BACK_OUT = new Interpolator() {
        @Override
        public float getInterpolation(final float t) {
            final float p = t - 1f;
            return p * p * ((BACK_S + 1f) * p + BACK_S) + 1f;
        }
    };

    public static final Interpolator BACK_IN_OUT = new Interpolator() {
        @Override
        public float getInterpolation(final float t) {
            float p = t * 2f;
            if (p < 1f) {
                return 0.5f * (p * p * ((BACK_S_IN_OUT + 1f) * p - BACK_S_IN_OUT));
            }
            p -= 2f;
            return 0.5f * (p * p * ((BACK_S_IN_OUT + 1f) * p + BACK_S_IN_OUT) + 2f);
        }
    };

    public static final Interpolator ELASTIC_IN = new Interpolator() {
        @Override
        public float getInterpolation(final float t) {
            if (t == 0f) {
                return 0f;
            }
            if (t == 1f) {
                return 1f;
            }
            final float p = 0.3f;
            final float s = p * 0.25f;
            final float q = t - 1f;
            return -((float) Math.pow(2.0, 10.0 * q) * (float) Math.sin((q - s) * TWO_PI / p));
        }
    };

    public static final Interpolator ELASTIC_OUT = new Interpolator() {
        @Override
        public float getInterpolation(final float t) {
            if (t == 0f) {
                return 0f;
            }
            if (t == 1f) {
                return 1f;
            }
            final float p = 0.3f;
            final float s = p * 0.25f;
            return (float) Math.pow(2.0, -10.0 * t) * (float) Math.sin((t - s) * TWO_PI / p) + 1f;
        }
    };

    public static final Interpolator ELASTIC_IN_OUT = new Interpolator() {
        @Override
        public float getInterpolation(final float t) {
            if (t == 0f) {
                return 0f;
            }
            if (t == 1f) {
                return 1f;
            }
            final float p = 0.45f;
            final float s = p * 0.25f;
            float q = t * 2f - 1f;
            if (q < 0f) {
                return -0.5f * ((float) Math.pow(2.0, 10.0 * q) * (float) Math.sin((q - s) * TWO_PI / p));
            }
            return (float) Math.pow(2.0, -10.0 * q) * (float) Math.sin((q - s) * TWO_PI / p) * 0.5f + 1f;
        }
    };

    public static final Interpolator BOUNCE_OUT = new Interpolator() {
        @Override
        public float getInterpolation(final float t) {
            return bounceOut(t);
        }
    };

    public static final Interpolator BOUNCE_IN = new Interpolator() {
        @Override
        public float getInterpolation(final float t) {
            return 1f - bounceOut(1f - t);
        }
    };

    public static final Interpolator BOUNCE_IN_OUT = new Interpolator() {
        @Override
        public float getInterpolation(final float t) {
            if (t < 0.5f) {
                return (1f - bounceOut(1f - t * 2f)) * 0.5f;
            }
            return bounceOut(t * 2f - 1f) * 0.5f + 0.5f;
        }
    };

    private static float bounceOut(final float t) {
        if (t < 1f / 2.75f) {
            return 7.5625f * t * t;
        } else if (t < 2f / 2.75f) {
            final float p = t - 1.5f / 2.75f;
            return 7.5625f * p * p + 0.75f;
        } else if (t < 2.5f / 2.75f) {
            final float p = t - 2.25f / 2.75f;
            return 7.5625f * p * p + 0.9375f;
        } else {
            final float p = t - 2.625f / 2.75f;
            return 7.5625f * p * p + 0.984375f;
        }
    }
}
