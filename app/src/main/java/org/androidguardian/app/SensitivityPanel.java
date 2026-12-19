package org.androidguardian.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import java.util.Locale;

/** Display only. The meter cannot start capture, request focus or change any gain. */
final class SensitivityPanel extends LinearLayout {
    private static final String KEY = "recorder_meter_sensitivity";
    private static final int MINT = 0xff66ffbf, WHITE = 0xffedfff7, SUB = 0xffb7d4ca;
    private final SharedPreferences prefs;
    private final TextView threshold, reading, format;
    private final ExtraGainSeekBar slider;
    private final Scale scale;

    SensitivityPanel(Context context) {
        super(context);
        prefs = context.getSharedPreferences("guardian_ui", Context.MODE_PRIVATE);
        setOrientation(VERTICAL);
        setPadding(dp(16), dp(14), dp(16), dp(14));
        setBackground(new BoosterSkin(this, 0, false, 22));
        label("MIC  /  ESMERALDA NX 2027", 12, MINT, true).setLetterSpacing(.1f);
        label("Sensibilidade", 23, WHITE, true).setAccessibilityHeading(true);
        reading = label("", 16, WHITE, true);
        scale = new Scale(context);
        addView(scale, -1, dp(42));
        format = label("", 13, SUB, false);
        threshold = label("", 15, MINT, true);
        slider = new ExtraGainSeekBar(context);
        slider.setContentDescription("Sensibilidade de detecção do microfone");
        slider.setMax(100);
        slider.setSaveEnabled(false);
        slider.setProgress(prefs.getInt(KEY, MicLevel.DEFAULT));
        AudioGlass.slider(slider, MINT);
        addView(slider, -1, dp(48));
        slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onStartTrackingTouch(SeekBar bar) {}
            public void onStopTrackingTouch(SeekBar bar) {}
            public void onProgressChanged(SeekBar bar, int value, boolean fromUser) {
                if (fromUser) prefs.edit().putInt(KEY, value).apply();
                render();
            }
        });
        label("Aumente para detectar sons mais baixos. O traço branco marca o limiar do indicador. O volume e o ganho do microfone permanecem iguais.", 13, SUB, false);
        Button reset = new Button(context);
        reset.setText("Restaurar 50%");
        reset.setAllCaps(false);
        reset.setTextColor(WHITE);
        reset.setBackgroundTintList(null);
        reset.setBackground(NxGlass.button(context, 0, 24));
        reset.setMinHeight(dp(48));
        reset.setOnClickListener(v -> {
            prefs.edit().remove(KEY).apply();
            refresh();
        });
        LayoutParams params = new LayoutParams(-1, -2);
        params.topMargin = dp(8);
        addView(reset, params);
        refresh();
    }

    private int dp(int n) { return NxGlass.dp(getContext(), n); }

    private TextView label(String value,int size,int color,boolean bold) {
        TextView text = new TextView(getContext());
        text.setText(value);
        text.setGravity(Gravity.START);
        text.setTextSize(size);
        text.setTextColor(color);
        if (bold) text.setTypeface(Typeface.DEFAULT_BOLD);
        text.setPadding(0, dp(3), 0, dp(3));
        addView(text, -1, -2);
        return text;
    }

    void refresh() {
        int saved = prefs.getInt(KEY, MicLevel.DEFAULT);
        if (!slider.isPressed() && saved != slider.getProgress()) slider.setProgress(saved);
        render();
    }

    private void render() {
        int value = slider.getProgress();
        int limit = MicLevel.threshold(value);
        String description = value + "%  ·  Limiar " + limit + " dBFS";
        if (!description.contentEquals(threshold.getText())) {
            threshold.setText(description);
            slider.setStateDescription(description);
        }
        MicLevel.Reading level = CarMicService.inputLevel();
        scale.show(level, limit);
        String status, source;
        if (level == null) {
            status = CarMicService.running ? "Aguardando leitura…" : "Microfone desligado";
            source = "O medidor acompanha o gravador autorizado.";
        } else {
            String db = Double.isFinite(level.db) ? String.format(Locale.getDefault(),"%.1f",level.db) : "−∞";
            status = db + " dBFS  ·  " + (level.detected(value) ? "Som detectado" : "Abaixo do limiar");
            source = "Pico  ·  " + level.sampleRate + " Hz  ·  PCM16  ·  " + (level.channels == 2 ? "Estéreo" : "Mono");
        }
        if (!status.contentEquals(reading.getText())) reading.setText(status);
        if (!source.contentEquals(format.getText())) format.setText(source);
    }

    private static final class Scale extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private static final int COUNT = 36;
        private int lit = -1, threshold;
        Scale(Context context) {
            super(context);
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        }

        void show(MicLevel.Reading level, int limit) {
            int next = level == null ? 0 : (int)Math.round(COUNT * Math.max(0, 1 + level.db / 80));
            if (lit == next && threshold == limit) return;
            lit = next;
            threshold = limit;
            invalidate();
        }

        @Override protected void onDraw(Canvas canvas) {
            float width = getWidth() / (float)COUNT, h = getHeight();
            for (int i = 0; i < COUNT; i++) {
                paint.setColor(i >= lit ? 0xff31584f : i < 30 ? MINT : i < 34 ? 0xffffd271 : 0xffff846f);
                canvas.drawRoundRect(i*width, h*.2f, (i+.72f)*width, h*.8f, width*.25f, width*.25f, paint);
            }
            float x = getWidth() * (1 + threshold/80f);
            paint.setColor(WHITE);
            paint.setStrokeWidth(NxGlass.dp(getContext(),2));
            canvas.drawLine(x, h*.05f, x, h*.95f, paint);
        }
    }
}
