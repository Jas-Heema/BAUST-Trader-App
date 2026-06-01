package com.example.bausttrader;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.bumptech.glide.Glide;
import com.cloudinary.android.MediaManager;
import com.cloudinary.android.callback.ErrorInfo;
import com.cloudinary.android.callback.UploadCallback;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.imageview.ShapeableImageView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.MetadataChanges;
import com.google.firebase.firestore.SetOptions;

import java.util.HashMap;
import java.util.Map;

public class ProfileFragment extends Fragment {

    private FirebaseAuth auth;
    private FirebaseFirestore db;
    private TextInputEditText etFullName, etBio, etUsername;
    private TextInputLayout usernameLayout;
    private TextView tvUsername;
    private ShapeableImageView profileImage;
    private ProgressBar progressBar;
    private String currentUserId;
    private User currentUser;
    private Uri selectedImageUri;
    private ListenerRegistration profileListener;

    private final ActivityResultLauncher<Intent> imagePickerLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                    selectedImageUri = result.getData().getData();
                    profileImage.setImageURI(selectedImageUri);
                }
            }
    );

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_profile, container, false);

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        currentUserId = auth.getUid();

        profileImage = view.findViewById(R.id.profile_image);
        tvUsername = view.findViewById(R.id.tv_username);
        etUsername = view.findViewById(R.id.et_username);
        usernameLayout = view.findViewById(R.id.username_layout);
        etFullName = view.findViewById(R.id.et_full_name);
        etBio = view.findViewById(R.id.et_bio);
        progressBar = view.findViewById(R.id.profile_progress_bar);
        MaterialButton btnSave = view.findViewById(R.id.btn_save_profile);
        MaterialButton btnLogout = view.findViewById(R.id.btn_logout);

        initializeCloudinary();
        startListeningToProfile();

        profileImage.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
            intent.setType("image/*");
            imagePickerLauncher.launch(intent);
        });

        btnSave.setOnClickListener(v -> updateProfile());
        
        btnLogout.setOnClickListener(v -> {
            auth.signOut();
            startActivity(new Intent(getActivity(), LoginActivity.class));
            if (getActivity() != null) {
                getActivity().finish();
            }
        });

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
            // Already initialized
        }
    }

    private void startListeningToProfile() {
        if (currentUserId == null) return;

        progressBar.setVisibility(View.VISIBLE);
        // Include metadata changes to ensure we get data from cache immediately if offline
        profileListener = db.collection("users").document(currentUserId)
                .addSnapshotListener(MetadataChanges.INCLUDE, (documentSnapshot, error) -> {
                    if (getActivity() == null) return;
                    
                    if (error != null) {
                        progressBar.setVisibility(View.GONE);
                        // Silently handle offline/unavailable state
                        if (error.getCode() == FirebaseFirestoreException.Code.UNAVAILABLE) {
                            Log.w("ProfileFragment", "Firestore unavailable (offline).");
                        } else {
                            Log.e("ProfileFragment", "Profile listen failed", error);
                        }
                        return;
                    }

                    if (documentSnapshot != null && documentSnapshot.exists()) {
                        progressBar.setVisibility(View.GONE);
                        currentUser = documentSnapshot.toObject(User.class);
                        if (currentUser != null) {
                            updateUI(currentUser);
                        }
                    } else if (documentSnapshot != null && !documentSnapshot.getMetadata().isFromCache()) {
                        // Create default only if definitely not on server (not from cache)
                        createDefaultProfile();
                    }
                });
    }

    private void updateUI(User user) {
        tvUsername.setText(String.format("@%s", user.getUsername()));
        etUsername.setText(user.getUsername());
        etFullName.setText(user.getFullName());
        etBio.setText(user.getBio());
        
        if (user.getProfilePicUrl() != null && !user.getProfilePicUrl().isEmpty()) {
            Glide.with(this)
                    .load(user.getProfilePicUrl())
                    .placeholder(R.drawable.ic_person)
                    .circleCrop()
                    .into(profileImage);
        }

        if (user.isUsernameChanged()) {
            usernameLayout.setEnabled(false);
            usernameLayout.setHelperText("Username can only be changed once.");
        } else {
            usernameLayout.setEnabled(true);
            usernameLayout.setHelperText("You can change your username once.");
        }
    }

    private void createDefaultProfile() {
        FirebaseUser firebaseUser = auth.getCurrentUser();
        if (firebaseUser == null) return;

        String email = firebaseUser.getEmail();
        String defaultUsername = email != null ? email.split("@")[0] : "user_" + currentUserId.substring(0, 4);
        
        User newUser = new User(currentUserId, defaultUsername, email, defaultUsername);
        db.collection("users").document(currentUserId).set(newUser, SetOptions.merge())
                .addOnFailureListener(e -> {
                    // Only toast if it's not a connectivity issue
                    if (getActivity() != null && !isOfflineError(e)) {
                        Toast.makeText(getContext(), "Profile sync failed", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void updateProfile() {
        if (currentUser == null) {
            Toast.makeText(getContext(), "Still loading profile data", Toast.LENGTH_SHORT).show();
            return;
        }

        String newUsername = etUsername.getText().toString().trim().toLowerCase();
        String name = etFullName.getText().toString().trim();
        String bio = etBio.getText().toString().trim();

        if (name.isEmpty()) {
            Toast.makeText(getContext(), "Name is required", Toast.LENGTH_SHORT).show();
            return;
        }

        progressBar.setVisibility(View.VISIBLE);

        if (selectedImageUri != null) {
            uploadProfileImage(newUsername, name, bio);
        } else {
            checkUsernameAndPerformUpdate(newUsername, name, bio, null);
        }
    }

    private void uploadProfileImage(String username, String name, String bio) {
        MediaManager.get().upload(selectedImageUri)
                .option("folder", "baust_profiles")
                .option("public_id", currentUserId)
                .callback(new UploadCallback() {
                    @Override public void onStart(String requestId) {}
                    @Override public void onProgress(String requestId, long bytes, long total) {}
                    @Override public void onSuccess(String requestId, Map resultData) {
                        String imageUrl = (String) resultData.get("secure_url");
                        checkUsernameAndPerformUpdate(username, name, bio, imageUrl);
                    }
                    @Override public void onError(String requestId, ErrorInfo error) {
                        progressBar.setVisibility(View.GONE);
                        Toast.makeText(getContext(), "Upload failed: " + error.getDescription(), Toast.LENGTH_SHORT).show();
                    }
                    @Override public void onReschedule(String requestId, ErrorInfo error) {}
                }).dispatch();
    }

    private void checkUsernameAndPerformUpdate(String newUsername, String name, String bio, String imageUrl) {
        if (!currentUser.isUsernameChanged() && !newUsername.equals(currentUser.getUsername())) {
            db.collection("users").whereEqualTo("username", newUsername).get()
                    .addOnSuccessListener(queryDocumentSnapshots -> {
                        if (!queryDocumentSnapshots.isEmpty()) {
                            progressBar.setVisibility(View.GONE);
                            Toast.makeText(getContext(), "Username already exists", Toast.LENGTH_SHORT).show();
                        } else {
                            performUpdate(newUsername, name, bio, imageUrl, true);
                        }
                    })
                    .addOnFailureListener(e -> {
                        progressBar.setVisibility(View.GONE);
                        if (isOfflineError(e)) {
                            Toast.makeText(getContext(), "Cannot verify username while offline", Toast.LENGTH_SHORT).show();
                        } else {
                            Toast.makeText(getContext(), "Error: " + e.getLocalizedMessage(), Toast.LENGTH_SHORT).show();
                        }
                    });
        } else {
            performUpdate(currentUser.getUsername(), name, bio, imageUrl, false);
        }
    }

    private void performUpdate(String username, String name, String bio, String imageUrl, boolean usernameChangedNow) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("username", username);
        updates.put("fullName", name);
        updates.put("bio", bio);
        if (imageUrl != null) updates.put("profilePicUrl", imageUrl);
        if (usernameChangedNow || currentUser.isUsernameChanged()) updates.put("usernameChanged", true);

        db.collection("users").document(currentUserId)
                .set(updates, SetOptions.merge())
                .addOnSuccessListener(aVoid -> {
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(getContext(), "Profile updated!", Toast.LENGTH_SHORT).show();
                    selectedImageUri = null;
                })
                .addOnFailureListener(e -> {
                    progressBar.setVisibility(View.GONE);
                    if (isOfflineError(e)) {
                        Toast.makeText(getContext(), "Offline: Changes will sync later", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(getContext(), "Update failed: " + e.getLocalizedMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private boolean isOfflineError(Exception e) {
        String msg = e.getMessage() != null ? e.getMessage().toLowerCase() : "";
        return msg.contains("offline") || msg.contains("unavailable") || msg.contains("network");
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (profileListener != null) profileListener.remove();
    }
}
