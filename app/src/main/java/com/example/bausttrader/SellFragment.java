package com.example.bausttrader;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.cloudinary.android.MediaManager;
import com.cloudinary.android.callback.ErrorInfo;
import com.cloudinary.android.callback.UploadCallback;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class SellFragment extends Fragment {

    private ImageView productImagePreview;
    private TextInputEditText etTitle, etPrice, etLocation, etAvailability, etContact, etDescription;
    private AutoCompleteTextView autoCategory, autoCondition;
    private ProgressBar progressBar;
    private Uri imageUri;

    private FirebaseFirestore db;
    private FirebaseAuth auth;

    private final ActivityResultLauncher<Intent> imagePickerLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                    imageUri = result.getData().getData();
                    productImagePreview.setImageURI(imageUri);
                    productImagePreview.setScaleType(ImageView.ScaleType.CENTER_CROP);
                }
            }
    );

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_sell, container, false);

        productImagePreview = view.findViewById(R.id.product_image_preview);
        etTitle = view.findViewById(R.id.et_title);
        etPrice = view.findViewById(R.id.et_price);
        etLocation = view.findViewById(R.id.et_location);
        etAvailability = view.findViewById(R.id.et_availability);
        etContact = view.findViewById(R.id.et_contact);
        etDescription = view.findViewById(R.id.et_description);
        autoCategory = view.findViewById(R.id.auto_category);
        autoCondition = view.findViewById(R.id.auto_condition);
        progressBar = view.findViewById(R.id.progress_bar);
        MaterialButton btnUpload = view.findViewById(R.id.btn_upload);

        String[] categories = {"Electronics", "Furniture", "Books", "Fashion", "Sports", "Others"};
        String[] conditions = {"New", "Used - Like New", "Used - Good", "Used - Fair"};

        autoCategory.setAdapter(new ArrayAdapter<>(getContext(), android.R.layout.simple_dropdown_item_1line, categories));
        autoCondition.setAdapter(new ArrayAdapter<>(getContext(), android.R.layout.simple_dropdown_item_1line, conditions));

        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();

        // Initialize Cloudinary
        initializeCloudinary();

        view.findViewById(R.id.image_card).setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
            intent.setType("image/*");
            imagePickerLauncher.launch(intent);
        });

        btnUpload.setOnClickListener(v -> uploadProduct());

        return view;
    }

    private void initializeCloudinary() {
        Map<String, String> config = new HashMap<>();
        config.put("cloud_name", "dw5x2egzf");
        config.put("api_key", "682881698152414");
        config.put("api_secret", "Vqw4pwNplcc4Tnn8lLsUWomzvvw");
        try {
            MediaManager.init(getContext(), config);
        } catch (IllegalStateException e) {
            // MediaManager already initialized
        }
    }

    private void uploadProduct() {
        String title = etTitle.getText().toString().trim();
        String price = etPrice.getText().toString().trim();
        String location = etLocation.getText().toString().trim();
        String availability = etAvailability.getText().toString().trim();
        String contact = etContact.getText().toString().trim();
        String description = etDescription.getText().toString().trim();
        String category = autoCategory.getText().toString().trim();
        String condition = autoCondition.getText().toString().trim();

        if (title.isEmpty() || price.isEmpty() || location.isEmpty() || availability.isEmpty() || description.isEmpty() || category.isEmpty() || condition.isEmpty()) {
            Toast.makeText(getContext(), "Please fill all required fields", Toast.LENGTH_SHORT).show();
            return;
        }

        if (auth.getCurrentUser() == null) {
            Toast.makeText(getContext(), "User not logged in", Toast.LENGTH_SHORT).show();
            return;
        }

        progressBar.setVisibility(View.VISIBLE);
        String currentUserId = auth.getUid();

        // Fetch username first
        db.collection("users").document(currentUserId).get().addOnSuccessListener(documentSnapshot -> {
            String username = "User";
            if (documentSnapshot.exists()) {
                username = documentSnapshot.getString("username");
            }
            final String finalUsername = username;
            final String productId = UUID.randomUUID().toString();

            if (imageUri != null) {
                // Upload to Cloudinary instead of Firebase Storage
                MediaManager.get()
                        .upload(imageUri)
                        .option("folder", "baust_products")
                        .option("public_id", productId)
                        .callback(new UploadCallback() {
                            @Override
                            public void onStart(String requestId) {
                                // Upload started
                            }

                            @Override
                            public void onProgress(String requestId, long bytes, long total) {
                                // Progress updates
                            }

                            @Override
                            public void onSuccess(String requestId, Map resultData) {
                                String imageUrl = (String) resultData.get("secure_url");
                                saveProductToFirestore(productId, title, description, price, imageUrl, currentUserId, finalUsername, availability, location, contact, category, condition);
                            }

                            @Override
                            public void onError(String requestId, ErrorInfo error) {
                                progressBar.setVisibility(View.GONE);
                                Toast.makeText(getContext(), "Image upload failed: " + error.getDescription(), Toast.LENGTH_SHORT).show();
                            }

                            @Override
                            public void onReschedule(String requestId, ErrorInfo error) {
                                // Handle reschedule if needed
                            }
                        })
                        .dispatch();
            } else {
                // No image selected, save without image
                saveProductToFirestore(productId, title, description, price, "", currentUserId, finalUsername, availability, location, contact, category, condition);
            }
        }).addOnFailureListener(e -> {
            progressBar.setVisibility(View.GONE);
            Toast.makeText(getContext(), "Error fetching user: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        });
    }

    private void saveProductToFirestore(String productId, String title, String description, String price, String imageUrl, String userId, String username, String availability, String location, String contact, String category, String condition) {
        Product product = new Product(
                productId, title, description, price, imageUrl, userId, username,
                availability, location, contact, category, condition, Timestamp.now()
        );

        db.collection("products").document(productId)
                .set(product)
                .addOnSuccessListener(aVoid -> {
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(getContext(), "Product uploaded successfully!", Toast.LENGTH_SHORT).show();
                    clearFields();
                })
                .addOnFailureListener(e -> {
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(getContext(), "Firestore Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private void clearFields() {
        etTitle.setText("");
        etPrice.setText("");
        etLocation.setText("");
        etAvailability.setText("");
        etContact.setText("");
        etDescription.setText("");
        autoCategory.setText("");
        autoCondition.setText("");
        productImagePreview.setImageResource(R.drawable.ic_add);
        productImagePreview.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        imageUri = null;
    }
}
