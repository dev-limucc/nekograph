package org.nekograph.design.glass;

import android.annotation.TargetApi;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.RuntimeShader;
import android.os.Build;

import org.nekograph.Neko;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;

/** Small glass pieces for the toggle "Material glass". Optics and rules of MaterialGlass by Rikin Marfatia (MIT). */
public final class Glass {

    private static final boolean ON = Build.VERSION.SDK_INT >= 33 && Neko.glass.on();
    private static final Paint FLAT = new Paint(Paint.ANTI_ALIAS_FLAG);

    private Glass() {
    }

    public static boolean on() {
        return ON;
    }

    /** What a piece bends: a bar that has one colour up to split and another one after it. */
    static final class Bar {
        final RectF rect = new RectF();
        float split;
        int start, end;
    }

    /** bar: what a bead slides on, null for a piece that lies flat; a bead has a shadow */
    static void draw(Canvas canvas, RectF r, float radius, int tint, Bar bar) {
        if (r.width() <= 0 || r.height() <= 0) return;
        radius = Math.max(0, Math.min(radius, Math.min(r.width(), r.height()) / 2));
        if (Build.VERSION.SDK_INT >= 33 && canvas.isHardwareAccelerated()) {
            Lens.draw(canvas, r, radius, tint, bar);
            return;
        }
        FLAT.setStyle(Paint.Style.FILL);
        FLAT.setColor(tint);
        canvas.drawRoundRect(r, radius, radius, FLAT);
        FLAT.setStyle(Paint.Style.STROKE);
        FLAT.setStrokeWidth(AndroidUtilities.dpf2(.66f));
        FLAT.setColor(0x26000000);
        canvas.drawRoundRect(r, radius, radius, FLAT);
    }

    @TargetApi(33)
    private static final class Lens {

        private static final RuntimeShader SHADER = new RuntimeShader(AndroidUtilities.readRes(R.raw.neko_glass_piece));
        private static final Paint PAINT = new Paint();

        static {
            PAINT.setShader(SHADER);
        }

        static void draw(Canvas canvas, RectF r, float radius, int tint, Bar bar) {
            final float height = Math.min(r.width(), r.height());
            SHADER.setFloatUniform("center", r.centerX(), r.centerY());
            SHADER.setFloatUniform("half_size", r.width() / 2, r.height() / 2);
            SHADER.setFloatUniform("radius", radius);
            // a fifth of the height, as in GlassAppearance.sizedFor; big buttons end at 12
            SHADER.setFloatUniform("bevel", Math.max(1, Math.min(height * .21f, AndroidUtilities.dpf2(12))));
            SHADER.setFloatUniform("strength", height * .9f);
            color("tint", tint);
            SHADER.setFloatUniform("paper", bar == null && Color.alpha(tint) > 0 && Color.alpha(tint) < 128 && !GlassTint.dark() ? 1 : 0);
            final float shadow = bar == null ? 0 : AndroidUtilities.dpf2(3);
            SHADER.setFloatUniform("shadow", shadow);
            if (bar == null) {
                SHADER.setFloatUniform("bar", 0, 0, 0, 0);
            } else {
                SHADER.setFloatUniform("bar", bar.rect.left, bar.rect.top, bar.rect.right, bar.rect.bottom);
                SHADER.setFloatUniform("bar_split", bar.split);
                color("bar_start", bar.start);
                color("bar_end", bar.end);
            }
            final float around = shadow * 1.4f + 1;
            canvas.drawRect(r.left - around, r.top - around, r.right + around, r.bottom + around, PAINT);
        }

        private static void color(String name, int c) {
            final float a = Color.alpha(c) / 255f;
            SHADER.setFloatUniform(name, Color.red(c) / 255f * a, Color.green(c) / 255f * a, Color.blue(c) / 255f * a, a);
        }
    }
}
