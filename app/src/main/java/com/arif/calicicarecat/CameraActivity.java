package com.arif.calicicarecat;

import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.media.ThumbnailUtils;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.arif.calicicarecat.audio.CatSoundIdentifierActivity;
import com.arif.calicicarecat.ml.ModelGambarKucing;

import org.tensorflow.lite.DataType;
import org.tensorflow.lite.support.tensorbuffer.TensorBuffer;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

public class CameraActivity extends AppCompatActivity {

    TextView hasilDeteksi, tvJudulHasilDeteksi;
    ImageView fotoKucing;
    Button ambilGambar, btnLanjut;
    ImageButton backBtn;
    int imageSize = 224;
    CardView cardView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_camera);

        // Menginisialisasi view dari layout
        hasilDeteksi = findViewById(R.id.tvHasilDeteksi);
        fotoKucing = findViewById(R.id.ivFotoKucing);
        ambilGambar = findViewById(R.id.btnAmbilGambar);
        cardView = findViewById(R.id.cardView);
        btnLanjut = findViewById(R.id.btnLanjut);
        backBtn = findViewById(R.id.back_btn);
        tvJudulHasilDeteksi = findViewById(R.id.tvJudulHasilDeteksi);

        backBtn.setOnClickListener(v -> showBackConfirmationDialog());

        // Set listener untuk tombol lanjut
        btnLanjut.setOnClickListener(view -> {
            Intent intent = new Intent(CameraActivity.this, FinalDiagnosaActivity.class);
            startActivity(intent);
        });

        // Set listener untuk tombol ambil gambar
        ambilGambar.setOnClickListener(view -> {
            // Meluncurkan kamera jika izin diberikan
            if (checkSelfPermission(android.Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                Intent cameraIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
                startActivityForResult(cameraIntent, 1);
            } else {
                // Meminta izin kamera jika belum diberikan
                requestPermissions(new String[]{android.Manifest.permission.CAMERA}, 100);
            }
        });
    }

    // Fungsi untuk mengklasifikasikan gambar yang diambil
    public void classifyImage(Bitmap image) {
        try {
            // Memuat model TensorFlow Lite
            ModelGambarKucing model = ModelGambarKucing.newInstance(getApplicationContext());

            // Membuat input untuk model
            TensorBuffer inputFeature0 = TensorBuffer.createFixedSize(new int[]{1, 224, 224, 3}, DataType.FLOAT32);
            ByteBuffer byteBuffer = ByteBuffer.allocateDirect(4 * imageSize * imageSize * 3);
            byteBuffer.order(ByteOrder.nativeOrder());

            // Konversi gambar ke buffer byte
            int[] intValues = new int[imageSize * imageSize];
            image.getPixels(intValues, 0, image.getWidth(), 0, 0, image.getWidth(), image.getHeight());
            int pixel = 0;
            for (int i = 0; i < imageSize; i++) {
                for (int j = 0; j < imageSize; j++) {
                    int val = intValues[pixel++]; // RGB
                    byteBuffer.putFloat(((val >> 16) & 0xFF) * (1.f / 255.f));
                    byteBuffer.putFloat(((val >> 8) & 0xFF) * (1.f / 255.f));
                    byteBuffer.putFloat((val & 0xFF) * (1.f / 255.f));
                }
            }

            inputFeature0.loadBuffer(byteBuffer);

            // Menjalankan inferensi model dan mendapatkan hasil
            ModelGambarKucing.Outputs outputs = model.process(inputFeature0);
            TensorBuffer outputFeature0 = outputs.getOutputFeature0AsTensorBuffer();

            float[] confidences = outputFeature0.getFloatArray();
            int maxPos = 0;
            float maxConfidence = 0;
            for (int i = 0; i < confidences.length; i++) {
                if (confidences[i] > maxConfidence) {
                    maxConfidence = confidences[i];
                    maxPos = i;
                }
            }

            // Sesuaikan array ini dengan nama-nama kelas yang digunakan saat melatih model
            String[] classes = {"Sakit", "Sehat", "Bukan Kucing"};
            hasilDeteksi.setText(classes[maxPos]);

            // Menetapkan deskripsi berdasarkan label
            String description;
            float persen = 0f;
            switch (classes[maxPos]) {
                case "Sakit":
                    description = "Kemungkinan kucing kamu terdeteksi penyakit feline calicivirus.";
                    persen = 40f;
                    break;
                case "Sehat":
                    description = "Kucing kamu dalam kondisi sehat dan baik.";
                    break;
                case "Bukan Kucing":
                    description = "Foto yang kamu ambil bukanlah gambar kucing.";
                    tvJudulHasilDeteksi.setText("Hasil Foto");
                    break;
                default:
                    description = "Deskripsi tidak tersedia";
                    break;
            }

            // Menyimpan persentase ke SharedPreferences
            SharedPreferences sharedPreferences = getSharedPreferences("MyPreferences", MODE_PRIVATE);
            SharedPreferences.Editor editor = sharedPreferences.edit();
            editor.putFloat("PERSEN_GAMBAR", persen);
            editor.apply();

            TextView hasilDeskripsi = findViewById(R.id.tvHasilDeskripsi);
            hasilDeskripsi.setText(description);

            cardView.setVisibility(View.VISIBLE);
            btnLanjut.setVisibility(View.VISIBLE);

            // Menutup model untuk melepaskan resource jika sudah tidak digunakan
            model.close();
        } catch (IOException e) {
            // TODO Tangani pengecualian
        }
    }


    @Override
    public void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        if (requestCode == 1 && resultCode == RESULT_OK) {
            // Mendapatkan gambar dari kamera dan mengubahnya menjadi thumbnail
            Bitmap image = (Bitmap) data.getExtras().get("data");
            int dimension = Math.min(image.getWidth(), image.getHeight());
            image = ThumbnailUtils.extractThumbnail(image, dimension, dimension);
            fotoKucing.setImageBitmap(image);

            // Mengubah ukuran gambar sesuai dengan input model dan mengklasifikasikannya
            image = Bitmap.createScaledBitmap(image, imageSize, imageSize, false);
            classifyImage(image);
        }
        super.onActivityResult(requestCode, resultCode, data);
    }

    private void showBackConfirmationDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Konfirmasi")
                .setMessage("Apakah Anda yakin ingin kembali?")
                .setPositiveButton("Ya", (dialog, which) -> {
                    // Reset audio dan kembali ke CatSoundIdentifierActivity
                    Intent intent = new Intent(CameraActivity.this, CatSoundIdentifierActivity.class);
                    intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(intent);
                    finish(); // Hapus CameraActivity dari stack
                })
                .setNegativeButton("Tidak", (dialog, which) -> dialog.dismiss())
                .show();
    }

    @Override
    public void onBackPressed() {
        showBackConfirmationDialog();
    }
}
