package org.ttpod.recreation;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;
import org.ttpod.recreation.domain.SpectrumAnalyzer;
import org.ttpod.recreation.playback.WaveformBus;

/** Ten audio-reactive bands drawn only while the player stage is visible. */
public final class SpectrumView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float[] displayed = new float[10];

    public SpectrumView(Context context) { this(context, null); }
    public SpectrumView(Context context, AttributeSet attrs) { this(context, attrs, 0); }
    public SpectrumView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        paint.setColor(0xff31adff);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float[] levels = SpectrumAnalyzer.INSTANCE.levels(WaveformBus.INSTANCE.snapshot(), WaveformBus.INSTANCE.getSampleRate());
        float density = getResources().getDisplayMetrics().density;
        float gap = 7f * density;
        float width = Math.min(26f * density, (getWidth() - 9f * gap) / 10f);
        float total = 10f * width + 9f * gap;
        float left = (getWidth() - total) / 2f;
        float bottom = getHeight() * .72f;
        float maximum = Math.min(getHeight() * .5f, 240f * density);
        for (int index = 0; index < 10; index++) {
            displayed[index] = Math.max(levels[index], displayed[index] * .82f);
            float height = Math.max(3f * density, displayed[index] * maximum);
            float x = left + index * (width + gap);
            canvas.drawRoundRect(x, bottom - height, x + width, bottom, 3f * density, 3f * density, paint);
        }
        if (isShown()) postInvalidateDelayed(33);
    }
}
