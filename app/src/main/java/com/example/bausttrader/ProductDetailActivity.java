package com.example.bausttrader;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.Locale;
import java.util.UUID;

public class ProductDetailActivity extends AppCompatActivity {

    private String productId, sellerId, title, imageUrl;
    private TextView tvSellerName, tvSellerContact;
    private FirebaseFirestore db;
    private FirebaseAuth auth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_product_detail);

        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();

        ImageView ivDetailImage = findViewById(R.id.iv_detail_image);
        TextView tvTitle = findViewById(R.id.tv_detail_title);
        TextView tvPrice = findViewById(R.id.tv_detail_price);
        tvSellerName = findViewById(R.id.tv_seller_name);
        TextView tvLocation = findViewById(R.id.tv_detail_location);
        TextView tvStatus = findViewById(R.id.tv_detail_status);
        TextView tvCategory = findViewById(R.id.tv_detail_category);
        TextView tvCondition = findViewById(R.id.tv_detail_condition);
        TextView tvDescription = findViewById(R.id.tv_detail_description);
        tvSellerContact = findViewById(R.id.tv_seller_contact);
        MaterialButton btnContactSeller = findViewById(R.id.btn_contact_seller);
        MaterialButton btnReportUser = findViewById(R.id.btn_report_user);
        ImageButton btnBack = findViewById(R.id.btn_back);

        // Get data from intent
        Intent intent = getIntent();
        productId = intent.getStringExtra("productId");
        sellerId = intent.getStringExtra("sellerId");
        title = intent.getStringExtra("title");
        String price = intent.getStringExtra("price");
        String description = intent.getStringExtra("description");
        String location = intent.getStringExtra("location");
        String category = intent.getStringExtra("category");
        String condition = intent.getStringExtra("condition");
        String status = intent.getStringExtra("status");
        String contact = intent.getStringExtra("contact");
        imageUrl = intent.getStringExtra("imageUrl");

        tvTitle.setText(title);
        tvPrice.setText(String.format(Locale.getDefault(), "$%s", price));
        tvLocation.setText(location != null ? location : "Location not specified");
        tvStatus.setText(status != null ? status : "Active");
        tvCategory.setText(String.format("Category: %s", category != null ? category : "N/A"));
        tvCondition.setText(String.format("Condition: %s", condition != null ? condition : "N/A"));
        tvDescription.setText(description);
        tvSellerContact.setText(String.format("Seller Contact: %s", contact != null && !contact.isEmpty() ? contact : "Use Chat"));

        if (imageUrl != null && !imageUrl.isEmpty()) {
            Glide.with(this).load(imageUrl).into(ivDetailImage);
        } else {
            ivDetailImage.setImageResource(android.R.drawable.ic_menu_gallery);
        }

        fetchSellerUsername();

        btnBack.setOnClickListener(v -> finish());

        // Contact Seller Action
        View.OnClickListener contactListener = v -> {
            if (auth.getUid() != null && !auth.getUid().equals(sellerId)) {
                Intent chatIntent = new Intent(ProductDetailActivity.this, ChatActivity.class);
                chatIntent.putExtra("receiverId", sellerId);
                chatIntent.putExtra("productTitle", title);
                startActivity(chatIntent);
            } else if (auth.getUid() != null) {
                Toast.makeText(this, "This is your own product", Toast.LENGTH_SHORT).show();
            }
        };

        btnContactSeller.setOnClickListener(contactListener);
        tvSellerContact.setOnClickListener(contactListener);
        tvSellerName.setOnClickListener(contactListener);

        // Report Seller Action
        btnReportUser.setOnClickListener(v -> {
            if (auth.getUid() != null && !auth.getUid().equals(sellerId)) {
                showReportDialog();
            } else {
                Toast.makeText(this, "You cannot report yourself", Toast.LENGTH_SHORT).show();
            }
        });

        // Hide buttons if it's the user's own product to avoid confusion
        if (auth.getUid() != null && auth.getUid().equals(sellerId)) {
            btnReportUser.setVisibility(View.GONE);
            btnContactSeller.setVisibility(View.GONE);
        }
    }

    private void fetchSellerUsername() {
        if (sellerId == null) return;
        
        db.collection("users").document(sellerId).get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        String username = documentSnapshot.getString("username");
                        if (username != null) {
                            tvSellerName.setText(String.format("Seller: @%s", username));
                        }
                    }
                })
                .addOnFailureListener(e -> tvSellerName.setText("Seller: Unknown"));
    }

    private void showReportDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Report User");
        
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_report, null);
        EditText etReason = view.findViewById(R.id.et_report_reason);
        builder.setView(view);

        builder.setPositiveButton("Submit", (dialog, which) -> {
            String reason = etReason.getText().toString().trim();
            if (reason.isEmpty()) {
                Toast.makeText(this, "Please provide a reason", Toast.LENGTH_SHORT).show();
                return;
            }
            submitComplaint(reason);
        });

        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    private void submitComplaint(String reason) {
        String complaintId = UUID.randomUUID().toString();
        Complaint complaint = new Complaint(
                complaintId,
                auth.getUid(),
                sellerId,
                productId,
                reason,
                Timestamp.now()
        );

        db.collection("complaints").document(complaintId)
                .set(complaint)
                .addOnSuccessListener(aVoid -> Toast.makeText(ProductDetailActivity.this, "Report submitted to admin.", Toast.LENGTH_SHORT).show())
                .addOnFailureListener(e -> Toast.makeText(ProductDetailActivity.this, "Failed to submit report.", Toast.LENGTH_SHORT).show());
    }
}
