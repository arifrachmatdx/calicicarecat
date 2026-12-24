package com.arif.calicicarecat.fragment;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import com.arif.calicicarecat.R;
import com.arif.calicicarecat.audio.CatSoundIdentifierActivity;
import com.arif.calicicarecat.model.UserModel;
import com.arif.calicicarecat.utils.FirebaseUtil;
import com.arif.calicicarecat.AudioActivity;  // Import AudioActivity
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.DocumentSnapshot;

public class DiagnoseMenu extends Fragment {

    public DiagnoseMenu() {
        // Required empty public constructor
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_menu, container, false);

        // Ambil TextView di mana username akan ditampilkan
        TextView namaTextView = view.findViewById(R.id.tv_nama);

        // Ambil LinearLayout sebagai tombol "Mulai Diagnosa"
        LinearLayout btnMulaiDiagnosa = view.findViewById(R.id.btn_mulai_diagnosa);

        // Menambahkan OnClickListener pada tombol "Mulai Diagnosa"
        btnMulaiDiagnosa.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // Membuat Intent ke AudioActivity
                Intent intent = new Intent(getActivity(), CatSoundIdentifierActivity.class);
                startActivity(intent);
            }
        });

        // Mendapatkan data user dari Firestore
        FirebaseUtil.currentUserDetails().get().addOnCompleteListener(new OnCompleteListener<DocumentSnapshot>() {
            @Override
            public void onComplete(@NonNull Task<DocumentSnapshot> task) {
                if (task.isSuccessful()) {
                    // Konversi hasilnya ke UserModel
                    UserModel user = task.getResult().toObject(UserModel.class);

                    if (user != null) {
                        // Set username ke TextView
                        namaTextView.setText(user.getUsername());
                    } else {
                        Toast.makeText(getContext(), "Pengguna tidak ditemukan.", Toast.LENGTH_SHORT).show();
                    }
                } else {
                    Toast.makeText(getContext(), "Gagal memuat data pengguna.", Toast.LENGTH_SHORT).show();
                }
            }
        });

        return view;
    }
}
