package com.example.bausttrader;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;

import java.util.List;

public class AdminUserAdapter extends RecyclerView.Adapter<AdminUserAdapter.UserViewHolder> {

    private List<User> userList;
    private OnUserActionListener listener;

    public interface OnUserActionListener {
        void onChatClick(User user);
        void onBlockClick(User user);
    }

    public AdminUserAdapter(List<User> userList, OnUserActionListener listener) {
        this.userList = userList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public UserViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_admin_user, parent, false);
        return new UserViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull UserViewHolder holder, int position) {
        User user = userList.get(position);
        holder.tvUsername.setText("@" + user.getUsername());
        holder.tvEmail.setText(user.getEmail());
        
        if (user.isBlocked()) {
            holder.tvStatus.setText("Blocked");
            holder.tvStatus.setTextColor(android.graphics.Color.RED);
            holder.btnBlock.setIconResource(android.R.drawable.ic_partial_secure); // Unlock icon would be better but using available
        } else {
            holder.tvStatus.setText("Active");
            holder.tvStatus.setTextColor(holder.itemView.getContext().getResources().getColor(R.color.primary_green));
            holder.btnBlock.setIconResource(android.R.drawable.ic_lock_lock);
        }

        holder.btnChat.setOnClickListener(v -> listener.onChatClick(user));
        holder.btnBlock.setOnClickListener(v -> listener.onBlockClick(user));
    }

    @Override
    public int getItemCount() {
        return userList.size();
    }

    public static class UserViewHolder extends RecyclerView.ViewHolder {
        TextView tvUsername, tvEmail, tvStatus;
        MaterialButton btnChat, btnBlock;

        public UserViewHolder(@NonNull View itemView) {
            super(itemView);
            tvUsername = itemView.findViewById(R.id.tv_admin_username);
            tvEmail = itemView.findViewById(R.id.tv_admin_email);
            tvStatus = itemView.findViewById(R.id.tv_block_status);
            btnChat = itemView.findViewById(R.id.btn_admin_chat);
            btnBlock = itemView.findViewById(R.id.btn_admin_block);
        }
    }
}
