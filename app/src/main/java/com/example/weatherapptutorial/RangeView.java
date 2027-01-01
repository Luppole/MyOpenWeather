package com.example.weatherapptutorial;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;

/** The temperatures of one day, as a bar on the scale of the whole week. */
public final class RangeView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float from;
    private float to = 1;

    public RangeView(Context context, @Nullable AttributeSet attributes) {
        super(context, attributes);
    }

    void show(double low, double high, double weekLow, double weekHigh) {
        double width = Math.max(1, weekHigh - weekLow);
        from = (float) ((low - weekLow) / width);
        to = (float) ((high - weekLow) / width);
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float h = getHeight(), w = getWidth(), round = h / 2;
        paint.setColor(getContext().getColor(R.color.sky_line));
        canvas.drawRoundRect(0, 0, w, h, round, round, paint);
        paint.setColor(getContext().getColor(R.color.on_sky));
        // At least a dot, for days with one temperature.
        float start = from * (w - h);
        canvas.drawRoundRect(start, 0, Math.max(start + h, to * w), h, round, round, paint);
    }
}
