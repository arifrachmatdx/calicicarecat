package com.arif.calicicarecat.audio;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

public class WaveformView extends View {

    private Paint paint;
    private List<Float> amplitudes;
    private int width;
    private int height;

    public WaveformView(Context context, AttributeSet attrs) {
        super(context, attrs);
        paint = new Paint();
        paint.setColor(Color.parseColor("#E0A800")); // Warna gelombang suara
        paint.setStrokeWidth(2f);
        amplitudes = new ArrayList<>();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        width = w;
        height = h;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        int middle = height / 2;
        float widthStep = (float) width / Math.max(amplitudes.size(), 1); // Menghindari pembagian dengan nol
        float maxAmplitude = 0;

        for (float amplitude : amplitudes) {
            if (amplitude > maxAmplitude) {
                maxAmplitude = amplitude;
            }
        }

        if (maxAmplitude == 0) {
            maxAmplitude = 1;
        }

        for (int i = 0; i < amplitudes.size(); i++) {
            float amplitude = amplitudes.get(i);
            float scaledHeight = (amplitude / maxAmplitude) * middle;
            canvas.drawLine(i * widthStep, middle + scaledHeight, i * widthStep, middle - scaledHeight, paint);
        }
    }

    public void updateAmplitudes(List<Float> newAmplitudes) {
        this.amplitudes = new ArrayList<>(newAmplitudes);
        invalidate(); // Redraw the view
    }
}
