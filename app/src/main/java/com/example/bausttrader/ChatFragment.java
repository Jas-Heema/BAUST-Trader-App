package com.example.bausttrader;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.card.MaterialCardView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ChatFragment extends Fragment {

    private RecyclerView recyclerView;
    private ConversationAdapter adapter;
    private List<Conversation> conversationList;
    private FirebaseFirestore db;
    private String currentUserId;
    private TextInputEditText etSearchUsername;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_chat, container, false);

        db = FirebaseFirestore.getInstance();
        currentUserId = FirebaseAuth.getInstance().getUid();

        etSearchUsername = view.findViewById(R.id.et_search_username);
        TextInputLayout searchLayout = view.findViewById(R.id.search_user_layout);

        recyclerView = view.findViewById(R.id.chat_recycler_view);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        
        conversationList = new ArrayList<>();
        adapter = new ConversationAdapter(conversationList, conversation -> {
            Intent intent = new Intent(getContext(), ChatActivity.class);
            intent.putExtra("receiverId", conversation.getOtherUserId());
            intent.putExtra("productTitle", conversation.getOtherUserEmail()); 
            startActivity(intent);
        });
        recyclerView.setAdapter(adapter);

        searchLayout.setEndIconOnClickListener(v -> searchUserByUsername());

        fetchConversations();

        return view;
    }

    private void searchUserByUsername() {
        String username = etSearchUsername.getText().toString().trim().toLowerCase();
        if (username.isEmpty()) return;

        db.collection("users").whereEqualTo("username", username).get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    if (!queryDocumentSnapshots.isEmpty()) {
                        User user = queryDocumentSnapshots.getDocuments().get(0).toObject(User.class);
                        if (user != null) {
                            if (user.getUserId().equals(currentUserId)) {
                                Toast.makeText(getContext(), "You cannot chat with yourself", Toast.LENGTH_SHORT).show();
                                return;
                            }
                            Intent intent = new Intent(getContext(), ChatActivity.class);
                            intent.putExtra("receiverId", user.getUserId());
                            intent.putExtra("productTitle", "@" + user.getUsername());
                            startActivity(intent);
                        }
                    } else {
                        Toast.makeText(getContext(), "User not found", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void fetchConversations() {
        if (currentUserId == null) return;

        // Optimized query: Listen for messages where current user is either sender or receiver
        db.collection("chats")
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .addSnapshotListener((value, error) -> {
                    if (error != null) return;
                    if (value != null) {
                        Map<String, Conversation> conversationMap = new HashMap<>();

                        for (QueryDocumentSnapshot doc : value) {
                            Message msg = doc.toObject(Message.class);
                            String senderId = msg.getSenderId();
                            String receiverId = msg.getReceiverId();

                            if (senderId.equals(currentUserId) || receiverId.equals(currentUserId)) {
                                String otherId = senderId.equals(currentUserId) ? receiverId : senderId;
                                if (!conversationMap.containsKey(otherId)) {
                                    conversationMap.put(otherId, new Conversation(otherId, "Loading...", msg.getMessage()));
                                }
                            }
                        }
                        // Ensure Admin is always available for chat
                        ensureAdminIsIncluded(conversationMap);
                    }
                });
    }

    private void ensureAdminIsIncluded(Map<String, Conversation> conversationMap) {
        db.collection("users").whereEqualTo("role", "admin").get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    if (!queryDocumentSnapshots.isEmpty()) {
                        User adminUser = queryDocumentSnapshots.getDocuments().get(0).toObject(User.class);
                        if (adminUser != null && !adminUser.getUserId().equals(currentUserId)) {
                            if (!conversationMap.containsKey(adminUser.getUserId())) {
                                conversationMap.put(adminUser.getUserId(), new Conversation(adminUser.getUserId(), "Admin Support", "Tap to chat for help"));
                            }
                        }
                    }
                    updateConversationList(conversationMap);
                });
    }

    private void updateConversationList(Map<String, Conversation> map) {
        conversationList.clear();
        for (Map.Entry<String, Conversation> entry : map.entrySet()) {
            final Conversation conv = entry.getValue();
            
            db.collection("users").document(conv.getOtherUserId()).get().addOnSuccessListener(doc -> {
                if (doc.exists()) {
                    String username = doc.getString("username");
                    String role = doc.getString("role");
                    String displayName = "admin".equals(role) ? "Admin Support" : "@" + username;
                    
                    conversationList.add(new Conversation(conv.getOtherUserId(), displayName, conv.getLastMessage()));
                    
                    // Pin Admin Support to the top
                    Collections.sort(conversationList, (c1, c2) -> {
                        if (c1.getOtherUserEmail().contains("Admin Support")) return -1;
                        if (c2.getOtherUserEmail().contains("Admin Support")) return 1;
                        return 0;
                    });
                    
                    adapter.notifyDataSetChanged();
                }
            });
        }
    }
}
