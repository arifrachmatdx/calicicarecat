package com.arif.calicicarecat;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import android.os.Bundle;
import android.view.MenuItem;

import com.arif.calicicarecat.fragment.ChatFragment;
import com.arif.calicicarecat.fragment.DiagnoseMenu;
import com.arif.calicicarecat.fragment.ProfileFragment;
import com.arif.calicicarecat.utils.FirebaseUtil;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.navigation.NavigationBarView;
import com.google.firebase.messaging.FirebaseMessaging;

public class MainActivity extends AppCompatActivity {

    BottomNavigationView bottomNavigationView;
    ChatFragment chatFragment;
    ProfileFragment profileFragment;
    DiagnoseMenu diagnoseMenu;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        chatFragment = new ChatFragment();
        profileFragment = new ProfileFragment();
        diagnoseMenu = new DiagnoseMenu();


        bottomNavigationView = findViewById(R.id.bottom_navigation);

        String menuItem = getIntent().getStringExtra("menu_item");
        if ("Konsultasi".equals(menuItem)) {
            bottomNavigationView.setSelectedItemId(R.id.menu_chat); // Sesuaikan dengan ID item menu Anda
        } else {
            bottomNavigationView.setSelectedItemId(R.id.menu_diagnose);
        }

        bottomNavigationView.setOnItemSelectedListener(new NavigationBarView.OnItemSelectedListener() {
            @Override
            public boolean onNavigationItemSelected(@NonNull MenuItem item) {
                if (item.getItemId() == R.id.menu_diagnose) {
                    getSupportFragmentManager().beginTransaction().replace(R.id.main_frame_layout, diagnoseMenu).commit();

                }
                if (item.getItemId() == R.id.menu_chat) {
                    getSupportFragmentManager().beginTransaction().replace(R.id.main_frame_layout, chatFragment).commit();
                }
                if (item.getItemId() == R.id.menu_profile) {
                    getSupportFragmentManager().beginTransaction().replace(R.id.main_frame_layout, profileFragment).commit();
                }
                return true;
            }
        });
        bottomNavigationView.setSelectedItemId(R.id.menu_diagnose);
        getFCMToken();

    }

    void getFCMToken() {
        FirebaseMessaging.getInstance().getToken().addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                String token = task.getResult();
                FirebaseUtil.currentUserDetails().update("fcmToken", token);
            }
        });
    }
}