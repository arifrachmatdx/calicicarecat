package com.arif.calicicarecat.audio;

import android.widget.TextView;

public class CatBreathingAnalyzer {
    public TextView algorithmOutputTextView;
    public TextView algorithmOutputTextViewDefinition;
    public int breathingRate; // Menyimpan hasil analisis frekuensi pernapasan

    public CatBreathingAnalyzer(TextView algorithmOutputTextView, TextView algorithmOutputTextViewDefinition) {
        this.algorithmOutputTextView = algorithmOutputTextView;
        this.algorithmOutputTextViewDefinition = algorithmOutputTextViewDefinition; // Initialize the field
        reset(); // Memastikan nilai di-reset saat instance dibuat
    }

    public void reset() {
        breathingRate = 0; // Reset frekuensi pernapasan
        algorithmOutputTextView.post(() -> algorithmOutputTextView.setText("Jumlah napas: 0"));
    }
}
