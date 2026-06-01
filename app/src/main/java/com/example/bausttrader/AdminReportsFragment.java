package com.example.bausttrader;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

public class AdminReportsFragment extends Fragment {

    private RecyclerView recyclerView;
    private ComplaintAdapter adapter;
    private List<Complaint> complaintList;
    private FirebaseFirestore db;
    private static final String TAG = "AdminReportsFragment";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_chat, container, false); // Reusing fragment_chat layout

        TextView title = view.findViewById(R.id.tv_chat_title);
        if (title != null) {
            title.setVisibility(View.VISIBLE);
            title.setText("User Reports");
        }
        
        View searchLayout = view.findViewById(R.id.search_user_layout);
        if (searchLayout != null) {
            searchLayout.setVisibility(View.GONE);
        }

        db = FirebaseFirestore.getInstance();

        recyclerView = view.findViewById(R.id.chat_recycler_view);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        
        complaintList = new ArrayList<>();
        adapter = new ComplaintAdapter(complaintList, complaint -> showComplaintActionDialog(complaint));
        recyclerView.setAdapter(adapter);

        fetchComplaints();

        return view;
    }

    private void fetchComplaints() {
        db.collection("complaints")
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .addSnapshotListener((value, error) -> {
                    if (error != null) {
                        Log.e(TAG, "Firestore Error: " + error.getMessage());
                        return;
                    }

                    if (value != null) {
                        complaintList.clear();
                        for (QueryDocumentSnapshot doc : value) {
                            try {
                                Complaint complaint = doc.toObject(Complaint.class);
                                complaintList.add(complaint);
                            } catch (Exception e) {
                                Log.e(TAG, "Error parsing complaint: " + e.getMessage());
                            }
                        }
                        adapter.notifyDataSetChanged();
                    }
                });
    }

    private void showComplaintActionDialog(Complaint complaint) {
        String[] options = {"Contact Reporter", "Contact Reported User", "Mark as Resolved", "Delete Product"};
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        builder.setTitle("Complaint Action");
        builder.setItems(options, (dialog, which) -> {
            switch (which) {
                case 0:
                    startChat(complaint.getReporterId(), "Reporter");
                    break;
                case 1:
                    startChat(complaint.getReportedUserId(), "Reported User");
                    break;
                case 2:
                    db.collection("complaints").document(complaint.getComplaintId())
                            .update("status", "Resolved")
                            .addOnSuccessListener(aVoid -> Toast.makeText(getContext(), "Resolved", Toast.LENGTH_SHORT).show());
                    break;
                case 3:
                    db.collection("products").document(complaint.getProductId())
                            .update("deleted", true)
                            .addOnSuccessListener(aVoid -> Toast.makeText(getContext(), "Product Deleted", Toast.LENGTH_SHORT).show());
                    break;
            }
        });
        builder.show();
    }

    private void startChat(String userId, String label) {
        Intent intent = new Intent(getContext(), ChatActivity.class);
        intent.putExtra("receiverId", userId);
        intent.putExtra("productTitle", "Admin Inquiry: " + label);
        startActivity(intent);
    }
}
