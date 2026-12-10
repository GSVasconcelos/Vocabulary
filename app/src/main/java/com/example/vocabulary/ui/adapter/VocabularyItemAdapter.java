package com.example.vocabulary.ui.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.vocabulary.R;
import com.example.vocabulary.data.model.VocabularyItem;
import com.example.vocabulary.data.model.VocabularyList;
import com.example.vocabulary.databinding.ItemVocabularyWordBinding;

import java.util.ArrayList;
import java.util.List;

public class VocabularyItemAdapter extends RecyclerView.Adapter<VocabularyItemAdapter.ViewHolder> {

    public interface OnWordInteractionListener {
        void onWordClick(VocabularyItem item);
        void onDeleteClick(VocabularyItem item);
    }

    private List<VocabularyItem> items = new ArrayList<>();
    private int listType = VocabularyList.TYPE_STANDARD;
    private final OnWordInteractionListener listener;

    public VocabularyItemAdapter(OnWordInteractionListener listener) {
        this.listener = listener;
    }

    public void setListType(int listType) {
        this.listType = listType;
        notifyDataSetChanged();
    }

    public void submitList(List<VocabularyItem> newItems) {
        this.items = newItems != null ? newItems : new ArrayList<>();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemVocabularyWordBinding binding = ItemVocabularyWordBinding.inflate(
                LayoutInflater.from(parent.getContext()),
                parent,
                false
        );
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(items.get(position));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    class ViewHolder extends RecyclerView.ViewHolder {
        private final ItemVocabularyWordBinding binding;

        ViewHolder(ItemVocabularyWordBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(VocabularyItem item) {
            Context context = binding.getRoot().getContext();
            binding.tvPrimaryWord.setText(item.getPrimaryText());

            if (listType == VocabularyList.TYPE_SIMPLE) {
                binding.tvPartOfSpeechBadge.setVisibility(View.GONE);
                binding.tvAssociationWord.setVisibility(View.GONE);
                binding.tvWordStats.setVisibility(View.GONE);
            } else if (listType == VocabularyList.TYPE_DICTIONARY) {
                String pos = item.getPartOfSpeech();
                if (pos != null && !pos.trim().isEmpty()) {
                    binding.tvPartOfSpeechBadge.setText(pos.trim());
                    binding.tvPartOfSpeechBadge.setVisibility(View.VISIBLE);
                } else {
                    binding.tvPartOfSpeechBadge.setVisibility(View.GONE);
                }

                String desc = item.formatAssociations(" • ");
                if (!desc.isEmpty()) {
                    binding.tvAssociationWord.setText(desc);
                    binding.tvAssociationWord.setVisibility(View.VISIBLE);
                } else {
                    binding.tvAssociationWord.setVisibility(View.GONE);
                }

                String stats = context.getString(R.string.review_stats, item.getReviewCount(), item.getCorrectCount());
                binding.tvWordStats.setText(stats);
                binding.tvWordStats.setVisibility(View.VISIBLE);
            } else {
                binding.tvPartOfSpeechBadge.setVisibility(View.GONE);

                String associations = item.formatAssociations(" • ");
                if (!associations.isEmpty()) {
                    binding.tvAssociationWord.setText(associations);
                    binding.tvAssociationWord.setVisibility(View.VISIBLE);
                } else {
                    binding.tvAssociationWord.setVisibility(View.GONE);
                }

                String stats = context.getString(R.string.review_stats, item.getReviewCount(), item.getCorrectCount());
                binding.tvWordStats.setText(stats);
                binding.tvWordStats.setVisibility(View.VISIBLE);
            }

            binding.getRoot().setOnClickListener(v -> {
                if (listener != null) {
                    listener.onWordClick(item);
                }
            });

            binding.btnDeleteWord.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onDeleteClick(item);
                }
            });
        }
    }
}
