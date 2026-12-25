package vn.local.cuchi;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.RuntimeShader;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.view.animation.DecelerateInterpolator;

/**
 * Moving glow along the bottom edge of the screen while the gesture bar is held. It has its own full-width window
 * that ignores touches, so it does not depend on where or how large a phone draws its gesture bar.
 */
class GlowView extends View {
    /** Ordinary swipes and taps are shorter than this, so they show nothing. */
    private static final long START_DELAY_MS = 80;
    private static final float HEIGHT_DP = 190;

    /** p: 0..1 how far the hold has come, t: seconds. Heights and widths are fractions of the window. */
    private static final String GLOW = """
            uniform float2 size;
            uniform float p;
            uniform float t;

            half3 palette(float v) {
                float k = fract(v) * 4.0;
                half3 blue = half3(0.26, 0.52, 0.96), violet = half3(0.61, 0.45, 0.90);
                half3 pink = half3(0.93, 0.36, 0.52), amber = half3(0.98, 0.70, 0.20);
                if (k < 1.0) return mix(blue, violet, half(smoothstep(0.0, 1.0, k)));
                if (k < 2.0) return mix(violet, pink, half(smoothstep(0.0, 1.0, k - 1.0)));
                if (k < 3.0) return mix(pink, amber, half(smoothstep(0.0, 1.0, k - 2.0)));
                return mix(amber, blue, half(smoothstep(0.0, 1.0, k - 3.0)));
            }

            half4 main(float2 xy) {
                float x = xy.x / size.x;
                float y = 1.0 - xy.y / size.y;
                float d = abs(x - 0.5) * 2.0;
                // Spreads from the centre and reaches both corners when the hold completes.
                float reach = p * 1.5;
                float side = 1.0 - smoothstep(reach - 0.5, reach, d);
                float wave = 0.10 * sin(x * 6.0 + t * 3.1) + 0.07 * sin(x * 11.0 - t * 4.7) + 0.04 * sin(x * 19.0 + t * 6.3);
                float top = max(p * (0.62 + 0.18 * (1.0 - d * d) + wave), 0.001);
                float body = pow(clamp(1.0 - y / top, 0.0, 1.0), 1.7);
                float edge = exp(-y * 45.0) * 0.6;
                float a = clamp((body + edge) * side, 0.0, 1.0);
                half3 c = palette(x * 0.75 - t * 0.22 + y * 0.25);
                c = mix(c, half3(1.0), half(edge * 0.6));
                return half4(c * half(a), half(a));
            }
            """;

    private final RuntimeShader shader = new RuntimeShader(GLOW);
    private final Paint paint = new Paint();
    private ValueAnimator animator;
    private float progress;
    private long startedAt;

    GlowView(Context c) {
        super(c);
        paint.setShader(shader);
        setVisibility(GONE);
    }

    WindowManager.LayoutParams windowParams() {
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(WindowManager.LayoutParams.MATCH_PARENT,
                (int) (HEIGHT_DP * getResources().getDisplayMetrics().density),
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
                        | WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.BOTTOM;
        lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS;
        lp.setFitInsetsTypes(0);
        lp.setTitle("CuChiGlow");
        return lp;
    }

    /** Fills up exactly when the hold triggers. */
    void startHold(long holdMs) {
        startedAt = SystemClock.uptimeMillis();
        animateTo(1f, holdMs - START_DELAY_MS, START_DELAY_MS);
    }

    void cancelHold() {
        if (progress == 0f) clear(); else animateTo(0f, 220, 0);
    }

    /** Clears at once, so the glow is not in the screenshot that Circle to Search takes. */
    void clear() {
        stop();
        progress = 0f;
        setVisibility(GONE);
    }

    private void animateTo(float target, long ms, long delay) {
        stop();
        ValueAnimator a = ValueAnimator.ofFloat(progress, target);
        a.setDuration(ms);
        a.setStartDelay(delay);
        a.setInterpolator(new DecelerateInterpolator(1.3f));
        a.addUpdateListener(v -> {
            progress = (float) v.getAnimatedValue();
            if (target == 0f && progress == 0f) { setVisibility(GONE); return; }
            setVisibility(VISIBLE);
            invalidate();
        });
        animator = a;
        a.start();
    }

    private void stop() {
        if (animator != null) { animator.removeAllUpdateListeners(); animator.cancel(); }
        animator = null;
    }

    @Override protected void onDraw(Canvas canvas) {
        if (progress <= 0f) return;
        shader.setFloatUniform("size", getWidth(), getHeight());
        shader.setFloatUniform("p", progress);
        shader.setFloatUniform("t", (SystemClock.uptimeMillis() - startedAt) / 1000f);
        canvas.drawRect(0, 0, getWidth(), getHeight(), paint);
    }

    @Override protected void onDetachedFromWindow() {
        stop();
        super.onDetachedFromWindow();
    }
}
