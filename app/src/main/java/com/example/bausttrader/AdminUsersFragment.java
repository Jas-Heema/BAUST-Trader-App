package com.example.bausttrader;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

public class AdminUsersFragment extends Fragment {

    private RecyclerView recyclerView;
    private AdminUserAdapter adapter;
    private List<User> userList;
    private FirebaseFirestore db;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_chat, container, false); // Reuse chat fragment layout

        // Hide title and search for now or repurpose them
        view.findViewById(R.id.tv_chat_title).setVisibility(View.GONE);
        view.findViewById(R.id.search_user_layout).setVisibility(View.GONE);

        db = FirebaseFirestore.getInstance();

        recyclerView = view.findViewById(R.id.chat_recycler_view);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        
        userList = new ArrayList<>();
        adapter = new AdminUserAdapter(userList, new AdminUserAdapter.OnUserActionListener() {
            @Override
            public void onChatClick(User user) {
                showWarningDialog(user);
            }

            @Override
            public void onBlockClick(User user) {
                toggleBlockUser(user);
            }
        });
        recyclerView.setAdapter(adapter);

        fetchUsers();

        return view;
    }

    private void fetchUsers() {
        db.collection("users").addSnapshotListener((value, error) -> {
            if (error != null) return;
            if (value != null) {
                userList.clear();
                for (QueryDocumentSnapshot doc : value) {
                    User user = doc.toObject(User.class);
                    // Don't show admin in the user list
                    if (!user.isAdmin()) {
                        userList.add(user);
                    }
                }
                adapter.notifyDataSetChanged();
            }
        });
    }

    private void toggleBlockUser(User user) {
        boolean newStatus = !user.isBlocked();
        db.collection("users").document(user.getUserId())
                .update("blocked", newStatus)
                .addOnSuccessListener(aVoid -> {
                    String msg = newStatus ? "User Blocked" : "User Unblocked";
                    Toast.makeText(getContext(), msg, Toast.LENGTH_SHORT).show();
                });
    }

    private void showWarningDialog(User user) {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        builder.setTitle("Message/Warning to @" + user.getUsername());
        
        View view = LayoutInflater.from(getContext()).inflate(R.layout.dialog_report, null);
        EditText etWarning = view.findViewById(R.id.et_report_reason);
        etWarning.setHint("Enter warning or message here...");
        builder.setView(view);

        builder.setPositiveButton("Send", (dialog, which) -> {
            String message = etWarning.getText().toString().trim();
            if (!message.isEmpty()) {
                sendAdminMessage(user, message);
            }
        });

        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    private void sendAdminMessage(User user, String messageText) {
        Intent intent = new Intent(getContext(), ChatActivity.class);
        intent.putExtra("receiverId", user.getUserId());
        intent.putExtra("productTitle", "ADMIN MESSAGE");
        // We'll pass an extra to ChatActivity if needed, but it should naturally send as the logged-in user (admin)
        startActivity(intent);
        
        // Note: The actual message sending will happen in ChatActivity, 
        // but the requirement says "the msg sent from the admin, will appear in that users msg optin as @admin"
        // Since admin username is set to "admin" in LoginActivity redirectUser, it should work if ChatActivity uses the username.
    }
}
