package com.example.bausttrader;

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

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

public class MyListFragment extends Fragment implements MyProductsAdapter.OnProductActionListener {

    private RecyclerView recyclerView;
    private MyProductsAdapter adapter;
    private List<Product> productList;
    private FirebaseFirestore db;
    private String currentUserId;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_my_list, container, false);

        db = FirebaseFirestore.getInstance();
        currentUserId = FirebaseAuth.getInstance().getUid();

        recyclerView = view.findViewById(R.id.my_products_recycler_view);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        
        productList = new ArrayList<>();
        adapter = new MyProductsAdapter(productList, this);
        recyclerView.setAdapter(adapter);

        fetchMyProducts();

        return view;
    }

    private void fetchMyProducts() {
        if (currentUserId == null) return;

        db.collection("products")
                .whereEqualTo("sellerId", currentUserId)
                .addSnapshotListener((value, error) -> {
                    if (error != null) {
                        // Silently handle offline/unavailable state
                        if (error.getCode() == FirebaseFirestoreException.Code.UNAVAILABLE) {
                            return;
                        }
                        if (getContext() != null) {
                            Toast.makeText(getContext(), "Error: " + error.getMessage(), Toast.LENGTH_SHORT).show();
                        }
                        return;
                    }

                    if (value != null) {
                        productList.clear();
                        for (QueryDocumentSnapshot doc : value) {
                            try {
                                Product product = doc.toObject(Product.class);
                                if (!product.isDeleted()) {
                                    productList.add(product);
                                }
                            } catch (Exception e) {}
                        }
                        
                        // Local sort: Newest first
                        productList.sort((p1, p2) -> {
                            if (p1.getTimestamp() == null) return 1;
                            if (p2.getTimestamp() == null) return -1;
                            return p2.getTimestamp().compareTo(p1.getTimestamp());
                        });
                        
                        adapter.notifyDataSetChanged();
                    }
                });
    }

    @Override
    public void onDeleteClick(Product product) {
        db.collection("products").document(product.getProductId())
                .update("deleted", true)
                .addOnSuccessListener(aVoid -> Toast.makeText(getContext(), "Product removed", Toast.LENGTH_SHORT).show())
                .addOnFailureListener(e -> {
                    if (e.getMessage() != null && e.getMessage().contains("offline")) {
                        Toast.makeText(getContext(), "Will delete when online", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    @Override
    public void onToggleStatusClick(Product product) {
        boolean newStatus = !product.isActive();
        db.collection("products").document(product.getProductId())
                .update("active", newStatus)
                .addOnSuccessListener(aVoid -> {
                    String msg = newStatus ? "Now visible on Home" : "Hidden from Home";
                    Toast.makeText(getContext(), msg, Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e -> {
                    if (e.getMessage() != null && e.getMessage().contains("offline")) {
                        Toast.makeText(getContext(), "Status will update when online", Toast.LENGTH_SHORT).show();
                    }
                });
    }
}
