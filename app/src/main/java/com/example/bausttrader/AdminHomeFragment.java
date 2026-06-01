package com.example.bausttrader;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

public class AdminHomeFragment extends Fragment {

    private RecyclerView recyclerView;
    private ProductAdapter adapter;
    private List<Product> productList;
    private FirebaseFirestore db;
    private static final String TAG = "AdminHomeFragment";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_home, container, false);

        db = FirebaseFirestore.getInstance();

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
                intent.putExtra("imageUrl", product.getImageUrl());
                // Add other extras as needed
                startActivity(intent);
            }

            @Override
            public void onReportClick(Product product) {
                // Admin doesn't need to report, maybe admin can delete?
            }

            @Override
            public void onChatClick(Product product) {
                Intent intent = new Intent(getContext(), ChatActivity.class);
                intent.putExtra("receiverId", product.getSellerId());
                intent.putExtra("productTitle", "Admin Contact: " + product.getTitle());
                startActivity(intent);
            }
        });

        fetchAllProducts();

        return view;
    }

    private void fetchAllProducts() {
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
                                if (!product.isDeleted()) {
                                    productList.add(product);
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
