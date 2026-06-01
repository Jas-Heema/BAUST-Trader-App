package com.example.bausttrader;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class HomeFragment extends Fragment {

    private RecyclerView recyclerView;
    private ProductAdapter adapter;
    private List<Product> productList;
    private FirebaseFirestore db;
    private FirebaseAuth auth;
    private static final String TAG = "HomeFragment";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_home, container, false);

        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();

        recyclerView = view.findViewById(R.id.products_recycler_view);
        recyclerView.setLayoutManager(new GridLayoutManager(getContext(), 2));
        
        productList = new ArrayList<>();
        adapter = new ProductAdapter(productList);
        recyclerView.setAdapter(adapter);

        adapter.setOnItemClickListener(new ProductAdapter.OnItemClickListener() {
            @Override
            public void onItemClick(Product product) {
                Intent intent = new Intent(getContext(), ProductDetailActivity.class);
                intent.putExtra("productId", product.getProductId());
                intent.putExtra("sellerId", product.getSellerId());
                intent.putExtra("title", product.getTitle());
                intent.putExtra("price", product.getPrice());
                intent.putExtra("description", product.getDescription());
                intent.putExtra("availability", product.getAvailability());
                intent.putExtra("imageUrl", product.getImageUrl());
                intent.putExtra("location", product.getLocation());
                intent.putExtra("category", product.getCategory());
                intent.putExtra("condition", product.getCondition());
                intent.putExtra("status", product.getStatus());
                intent.putExtra("contact", product.getContact());
                startActivity(intent);
            }

            @Override
            public void onReportClick(Product product) {
                if (auth.getUid() != null && auth.getUid().equals(product.getSellerId())) {
                    Toast.makeText(getContext(), "You cannot report your own product", Toast.LENGTH_SHORT).show();
                    return;
                }
                showReportDialog(product);
            }

            @Override
            public void onChatClick(Product product) {
                if (auth.getUid() != null && auth.getUid().equals(product.getSellerId())) {
                    Toast.makeText(getContext(), "You cannot chat with yourself", Toast.LENGTH_SHORT).show();
                    return;
                }
                Intent intent = new Intent(getContext(), ChatActivity.class);
                intent.putExtra("receiverId", product.getSellerId());
                intent.putExtra("productTitle", product.getTitle());
                startActivity(intent);
            }
        });

        fetchProducts();

        return view;
    }

    private void showReportDialog(Product product) {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        builder.setTitle("Report User");
        
        View view = LayoutInflater.from(getContext()).inflate(R.layout.dialog_report, null);
        EditText etReason = view.findViewById(R.id.et_report_reason);
        builder.setView(view);

        builder.setPositiveButton("Submit", (dialog, which) -> {
            String reason = etReason.getText().toString().trim();
            if (reason.isEmpty()) {
                Toast.makeText(getContext(), "Please provide a reason", Toast.LENGTH_SHORT).show();
                return;
            }
            submitComplaint(product, reason);
        });

        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    private void submitComplaint(Product product, String reason) {
        String complaintId = UUID.randomUUID().toString();
        Complaint complaint = new Complaint(
                complaintId,
                auth.getUid(),
                product.getSellerId(),
                product.getProductId(),
                reason,
                Timestamp.now()
        );

        db.collection("complaints").document(complaintId)
                .set(complaint)
                .addOnSuccessListener(aVoid -> Toast.makeText(getContext(), "Report submitted to admin.", Toast.LENGTH_SHORT).show())
                .addOnFailureListener(e -> Toast.makeText(getContext(), "Failed to submit report.", Toast.LENGTH_SHORT).show());
    }

    private void fetchProducts() {
        String currentUserId = auth.getUid();
        db.collection("products")
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .addSnapshotListener((value, error) -> {
                    if (error != null) {
                        Log.e(TAG, "Firestore Error: " + error.getMessage());
                        return;
                    }

                    if (value != null) {
                        productList.clear();
                        for (QueryDocumentSnapshot doc : value) {
                            try {
                                Product product = doc.toObject(Product.class);
                                // Display only active, non-deleted products from OTHER users
                                if (!product.isDeleted() && product.isActive()) {
                                    if (currentUserId == null || !product.getSellerId().equals(currentUserId)) {
                                        productList.add(product);
                                    }
                                }
                            } catch (Exception e) {
                                Log.e(TAG, "Error parsing product: " + e.getMessage());
                            }
                        }
                        adapter.notifyDataSetChanged();
                    }
                });
    }
}
