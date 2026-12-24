package com.arif.calicicarecat;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AlertDialog;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.arif.calicicarecat.audio.CatSoundIdentifierActivity;
import com.arif.calicicarecat.utils.FirebaseUtil;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

public class FinalDiagnosaActivity extends AppCompatActivity {

    private TextView persenMicrophone, persenGambar, persenTotal;
    private BroadcastReceiver receiver;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_final_diagnosa);

        persenMicrophone = findViewById(R.id.persenMicrophone);
        persenGambar = findViewById(R.id.persenGambar);
        persenTotal = findViewById(R.id.persenTotal);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Ambil data dari SharedPreferences
        SharedPreferences sharedPreferences = getSharedPreferences("MyPreferences", MODE_PRIVATE);
        float persenMicrophoneValue = sharedPreferences.getFloat("PERSEN_MICROPHONE", 0f);
        float persenGambarValue = sharedPreferences.getFloat("PERSEN_GAMBAR", 0f);

        // Set text untuk persenMicrophone
        setPersenText(persenMicrophone, persenMicrophoneValue, "Kemungkinan suara pernafasan nya terganggu");

        // Set text untuk persenGambar
        setPersenText(persenGambar, persenGambarValue, "Kemungkinan kucing anda terkena penyakit Feline Calicivirus");

        // Jumlahkan nilai PERSEN_MICROPHONE dan PERSEN_GAMBAR
        float totalPersen = persenMicrophoneValue + persenGambarValue;
        setPersenTotalText(persenTotal, totalPersen);

        // Register receiver
        receiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                float persenMicrophoneValue = intent.getFloatExtra("PERSEN_MICROPHONE", 0f);
                setPersenText(persenMicrophone, persenMicrophoneValue, "Kemungkinan suara pernafasan nya terganggu");

                // Update nilai total saat broadcast diterima
                float totalPersen = persenMicrophoneValue + persenGambarValue;
                setPersenTotalText(persenTotal, totalPersen);
            }
        };
        registerReceiver(receiver, new IntentFilter("com.arif.calicicarecat.DATA_UPDATE"));

        Button btnKonsultasiDokter = findViewById(R.id.btnKonsultasiDokter);
        btnKonsultasiDokter.setOnClickListener(v -> {
            FirebaseFirestore firestore = FirebaseFirestore.getInstance();

            firestore.collection("users")
                    .whereEqualTo("isVeterinarian", true)
                    .get()
                    .addOnCompleteListener(task -> {
                        if (task.isSuccessful()) {
                            List<DocumentSnapshot> doctors = task.getResult().getDocuments();
                            if (!doctors.isEmpty()) {
                                Random random = new Random();
                                DocumentSnapshot randomDoctor = doctors.get(random.nextInt(doctors.size()));
                                String doctorId = randomDoctor.getId();

                                // Ambil persentase dari SharedPreferences
                                int persenMic = (int) sharedPreferences.getFloat("PERSEN_MICROPHONE", 0);
                                int persenImg = (int) sharedPreferences.getFloat("PERSEN_GAMBAR", 0);
                                int persenTotal = persenMic + persenImg;

                                // Kirim intent dengan data yang benar
                                Intent intent = new Intent(FinalDiagnosaActivity.this, ChatActivity.class);
                                intent.putExtra("doctorId", doctorId);
                                intent.putExtra("persenTotal", persenTotal); // Pastikan ini
                                startActivity(intent);
                                finish();
                            } else {
                                Toast.makeText(FinalDiagnosaActivity.this, "Tidak ada dokter yang tersedia.", Toast.LENGTH_SHORT).show();
                            }
                        } else {
                            Toast.makeText(FinalDiagnosaActivity.this, "Gagal mendapatkan data dokter.", Toast.LENGTH_SHORT).show();
                        }
                    });
        });

        Button btnSimpanData = findViewById(R.id.btnSimpanData);
        btnSimpanData.setOnClickListener(v -> showSaveConfirmationDialog());
    }

    @Override
    public void onBackPressed() {
        new AlertDialog.Builder(this)
                .setTitle("Konfirmasi")
                .setMessage("Apakah Anda yakin ingin kembali ke halaman audio?")
                .setPositiveButton("Ya", (dialog, which) -> {
                    // Mengirim Intent untuk kembali ke CatSoundIdentifierActivity dan membersihkan stack
                    Intent intent = new Intent(FinalDiagnosaActivity.this, CatSoundIdentifierActivity.class);
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
                    startActivity(intent);
                    finish(); // Menutup FinalDiagnosaActivity
                })
                .setNegativeButton("Tidak", (dialog, which) -> dialog.dismiss())
                .show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Unregister receiver jika receiver tidak null
        if (receiver != null) {
            unregisterReceiver(receiver);
        }
    }

    private void setPersenText(TextView textView, float value, String additionalText) {
        Log.d("FinalDiagnosaActivity", "Set text for " + textView.getId() + " with value: " + value);
        String text = String.format("%.0f%%", value);
        if (value == 20f || value == 40f) {
            text += " " + additionalText;
        }
        textView.setText(text);
        Log.d("FinalDiagnosaActivity", "Final text set: " + text);
    }

    private void setPersenTotalText(TextView textView, float totalValue) {
        Log.d("FinalDiagnosaActivity", "Set total text with value: " + totalValue);
        String text = String.format("%.0f%%", totalValue);
        if (totalValue == 0f) {
            text += " Kucing Anda sehat";
        } else if (totalValue == 20f || totalValue == 40f || totalValue == 60f) {
            text += " Kemungkinan kucing Anda terkena penyakit Feline Calicivirus";
        }
        textView.setText(text);
        Log.d("FinalDiagnosaActivity", "Final total text set: " + text);
    }

    private void showSaveConfirmationDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Konfirmasi")
                .setMessage("Apakah Anda yakin ingin menyimpan data?")
                .setPositiveButton("Ya", (dialog, which) -> {
                    // Ambil nilai dari TextView
                    String persenMicrophoneValue = persenMicrophone.getText().toString();
                    String persenGambarValue = persenGambar.getText().toString();
                    String persenTotalValue = persenTotal.getText().toString();

                    // Tambahkan deskripsi ke dalam data
                    String deskripsiMicrophone = getDeskripsiPersen(persenMicrophoneValue);
                    String deskripsiGambar = getDeskripsiPersen(persenGambarValue);
                    String deskripsiTotal = getDeskripsiPersen(persenTotalValue);

                    // Siapkan data untuk disimpan
                    Map<String, Object> data = new HashMap<>();
                    data.put("persenMicrophone", persenMicrophoneValue);
                    data.put("deskripsiMicrophone", deskripsiMicrophone);
                    data.put("persenGambar", persenGambarValue);
                    data.put("deskripsiGambar", deskripsiGambar);
                    data.put("persenTotal", persenTotalValue);
                    data.put("deskripsiTotal", deskripsiTotal);
                    data.put("timestamp", new com.google.firebase.Timestamp(new java.util.Date()));

                    // Simpan data ke Firestore
                    FirebaseFirestore firestore = FirebaseFirestore.getInstance();
                    if (FirebaseUtil.isLoggedIn()) {
                        FirebaseUtil.currentUserDetails()
                                .collection("diagnosisResults")
                                .add(data)
                                .addOnSuccessListener(documentReference -> {
                                    Toast.makeText(FinalDiagnosaActivity.this, "Data berhasil disimpan", Toast.LENGTH_SHORT).show();
                                })
                                .addOnFailureListener(e -> {
                                    Toast.makeText(FinalDiagnosaActivity.this, "Gagal menyimpan data: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                                });
                    } else {
                        Toast.makeText(FinalDiagnosaActivity.this, "Anda belum login", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Tidak", (dialog, which) -> dialog.dismiss())
                .show();
    }

    private String getDeskripsiPersen(String persenValue) {
        // Hanya ambil bagian numerik dari string
        String numericPart = persenValue.replaceAll("[^\\d.]", "").trim();
        float value = Float.parseFloat(numericPart);

        if (value == 0f) {
            return "Kucing Anda sehat";
        } else if (value == 20f) {
            return "Kemungkinan suara pernafasan nya terganggu";
        } else if (value == 40f || value == 60f) {
            return "Kemungkinan kucing Anda terkena penyakit Feline Calicivirus";
        }
        return "";
    }
}
