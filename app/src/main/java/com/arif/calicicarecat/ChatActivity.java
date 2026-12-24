package com.arif.calicicarecat;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.arif.calicicarecat.R;
import com.arif.calicicarecat.adapter.ChatRecyclerAdapter;
import com.arif.calicicarecat.model.ChatMessageModel;
import com.arif.calicicarecat.model.ChatroomModel;
import com.arif.calicicarecat.model.UserModel;
import com.arif.calicicarecat.utils.AndroidUtil;
import com.arif.calicicarecat.utils.FirebaseUtil;
import com.firebase.ui.firestore.FirestoreRecyclerOptions;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.Query;

import java.util.Arrays;

public class ChatActivity extends AppCompatActivity {

    private String userName;
    private String messageToSend;
    UserModel otherUser;
    String chatroomId;
    ChatroomModel chatroomModel;
    ChatRecyclerAdapter adapter;
    EditText messageInput;
    ImageButton sendMessageBtn, backBtn;
    TextView otherUsername;
    RecyclerView recyclerView;
    ImageView imageView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat);

        // Mendapatkan data dari intent
        String doctorId = getIntent().getStringExtra("doctorId");
        int persenTotal = getIntent().getIntExtra("persenTotal", 0);

        Log.d("ChatActivity", "Received persenTotal: " + persenTotal);

        // Ambil nama pengguna dari Firebase Firestore
        FirebaseUtil.currentUserDetails().get().addOnCompleteListener(new OnCompleteListener<DocumentSnapshot>() {
            @Override
            public void onComplete(@NonNull Task<DocumentSnapshot> task) {
                if (task.isSuccessful()) {
                    UserModel user = task.getResult().toObject(UserModel.class);
                    if (user != null) {
                        userName = user.getUsername();
                        // Lanjutkan proses setelah mendapatkan userName
                        if (doctorId != null) {
                            FirebaseUtil.getUserDetails(doctorId).get().addOnCompleteListener(userTask -> {
                                if (userTask.isSuccessful()) {
                                    otherUser = userTask.getResult().toObject(UserModel.class);
                                    if (otherUser != null) {
                                        chatroomId = FirebaseUtil.getChatroomId(FirebaseUtil.currentUserId(), otherUser.getUserId());
                                        initViews();
                                        getOrCreateChatroomModel();
                                        setupChatRecyclerView();

                                        // Kirim pesan dengan total persentase
                                        if (persenTotal == 0) {
                                            messageToSend = "Halo dok!, saya ingin konsultasi";
                                        } else {
                                            messageToSend = "Halo dok! nama saya " + userName + "\n" +
                                                    "Total Persentase Diagnosis:\n" +
                                                    "Total: " + persenTotal + "%\n\n" +
                                                    "Deskripsi:\n" + getDescriptionForPercentage(persenTotal) + "\n\n" +
                                                    "Apakah dokter bisa membantu?";
                                        }
                                        Log.d("ChatActivity", "Sending message: " + messageToSend); // Tambahkan log di sini

                                        // Kirim pesan
                                        sendMessageToUser(messageToSend);
                                    }
                                } else {
                                    Log.e("ChatActivity", "Error fetching user details", userTask.getException());
                                }
                            });
                        }
                    } else {
                        Log.e("ChatActivity", "User not found");
                    }
                } else {
                    Log.e("ChatActivity", "Failed to load user data", task.getException());
                }
            }
        });
    }

    private void initViews() {
        messageInput = findViewById(R.id.chat_message_input);
        sendMessageBtn = findViewById(R.id.message_send_btn);
        backBtn = findViewById(R.id.back_btn);
        otherUsername = findViewById(R.id.other_username);
        recyclerView = findViewById(R.id.chat_recycler_view);
        imageView = findViewById(R.id.profile_pic_image_view);
        messageInput.requestFocus();

        FirebaseUtil.getOtherProfilePicStorageRef(otherUser.getUserId()).getDownloadUrl().addOnCompleteListener(t -> {
            if (t.isSuccessful()) {
                Uri uri = t.getResult();
                AndroidUtil.setProfilePic(this, uri, imageView);
            } else {
                Log.e("ChatActivity", "Error fetching profile picture", t.getException());
            }
        });

        backBtn.setOnClickListener(view -> onBackPressed());

        otherUsername.setText(otherUser.getUsername());

        sendMessageBtn.setOnClickListener(view -> {
            String message = messageInput.getText().toString().trim();
            if (!message.isEmpty()) {
                sendMessageToUser(message);
            }
        });
    }

    void setupChatRecyclerView() {
        Query query = FirebaseUtil.getChatroomMessageReference(chatroomId).orderBy("timestamp", Query.Direction.DESCENDING);

        FirestoreRecyclerOptions<ChatMessageModel> options = new FirestoreRecyclerOptions.Builder<ChatMessageModel>()
                .setQuery(query, ChatMessageModel.class).build();

        adapter = new ChatRecyclerAdapter(options, getApplicationContext());
        LinearLayoutManager manager = new LinearLayoutManager(this);
        manager.setReverseLayout(true);
        recyclerView.setLayoutManager(manager);
        recyclerView.setAdapter(adapter);
        adapter.startListening();
        adapter.registerAdapterDataObserver(new RecyclerView.AdapterDataObserver() {
            @Override
            public void onItemRangeInserted(int positionStart, int itemCount) {
                super.onItemRangeInserted(positionStart, itemCount);
                recyclerView.smoothScrollToPosition(0);
            }
        });
    }

    void sendMessageToUser(String message) {
        if (chatroomModel != null) {
            chatroomModel.setLastMessageTimestamp(Timestamp.now());
            chatroomModel.setLastMessageSenderId(FirebaseUtil.currentUserId());
            chatroomModel.setLastMessage(message);

            // Update chatroomModel di Firestore
            FirebaseUtil.getChatroomReference(chatroomId).set(chatroomModel)
                    .addOnCompleteListener(task -> {
                        if (task.isSuccessful()) {
                            Log.d("ChatActivity", "Chatroom updated successfully");

                            // Buat objek pesan
                            ChatMessageModel chatMessageModel = new ChatMessageModel(message, FirebaseUtil.currentUserId(), Timestamp.now());

                            // Kirim pesan ke Firestore
                            FirebaseUtil.getChatroomMessageReference(chatroomId).add(chatMessageModel)
                                    .addOnCompleteListener(sendTask -> {
                                        if (sendTask.isSuccessful()) {
                                            Log.d("ChatActivity", "Message sent successfully");
                                            messageInput.setText("");
                                        } else {
                                            Log.e("ChatActivity", "Error sending message", sendTask.getException());
                                        }
                                    });
                        } else {
                            Log.e("ChatActivity", "Error updating chatroom", task.getException());
                        }
                    });
        } else {
            Log.e("ChatActivity", "Chatroom model is null");
            // Anda bisa menambahkan penanganan untuk kasus ini, seperti membuat model chatroom baru atau menunjukkan pesan kesalahan.
        }
    }

    void getOrCreateChatroomModel() {
        FirebaseUtil.getChatroomReference(chatroomId).get().addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                DocumentSnapshot document = task.getResult();
                if (document.exists()) {
                    chatroomModel = document.toObject(ChatroomModel.class);
                    Log.d("ChatActivity", "Chatroom model retrieved successfully: " + chatroomModel);
                    // Panggil sendMessageToUser() di sini jika chatroomModel sudah ada
                    sendMessageToUser(messageToSend);  // pastikan `messageToSend` berisi pesan yang ingin dikirim
                } else {
                    // Model tidak ada, buat baru
                    chatroomModel = new ChatroomModel(chatroomId, Arrays.asList(FirebaseUtil.currentUserId(), otherUser.getUserId()), Timestamp.now(), "");
                    FirebaseUtil.getChatroomReference(chatroomId).set(chatroomModel)
                            .addOnCompleteListener(setTask -> {
                                if (setTask.isSuccessful()) {
                                    Log.d("ChatActivity", "New chatroom model created successfully");
                                    // Panggil sendMessageToUser() di sini setelah chatroomModel baru berhasil dibuat
                                    sendMessageToUser(messageToSend);  // pastikan `messageToSend` berisi pesan yang ingin dikirim
                                } else {
                                    Log.e("ChatActivity", "Error creating new chatroom model", setTask.getException());
                                }
                            });
                }
            } else {
                Log.e("ChatActivity", "Error retrieving chatroom model", task.getException());
            }
        });
    }

    private String getDescriptionForPercentage(int percentage) {
        if (percentage == 0) {
            return "Halo dok, saya ingin konsultasi!";
        } else if (percentage <= 40) {
            return "Kemungkinan kucing saya terkena penyakit feline calicivirus.";
        } else {
            return "Data persentase tidak valid.";
        }
    }
}
