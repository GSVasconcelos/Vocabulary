package com.example.vocabulary.ui.activity;

import android.content.Intent;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Toast;

import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.vocabulary.R;
import com.example.vocabulary.data.model.VocabularyList;
import com.example.vocabulary.data.model.VocabularyListWithCount;
import com.example.vocabulary.databinding.ActivityMainBinding;
import com.example.vocabulary.databinding.DialogAddListBinding;
import com.example.vocabulary.ui.adapter.VocabularyListAdapter;
import com.example.vocabulary.ui.util.AccentInputHelper;
import com.example.vocabulary.ui.util.StreakManager;
import com.example.vocabulary.ui.util.WindowInsetsHelper;
import com.example.vocabulary.ui.viewmodel.VocabularyViewModel;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

public class MainActivity extends BaseActivity {

    private ActivityMainBinding binding;
    private VocabularyViewModel viewModel;
    private VocabularyListAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        WindowInsetsHelper.applyTopBarInsets(binding.appBarLayout);
        WindowInsetsHelper.applyBottomScrollInsets(binding.rvLists);
        WindowInsetsHelper.applyFabInsets(binding.fabAddList);

        viewModel = new ViewModelProvider(this).get(VocabularyViewModel.class);

        setupToolbar();
        setupRecyclerView();
        setupListeners();
        observeViewModel();
        updateDailyStreakCard();
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateDailyStreakCard();
    }

    private void updateDailyStreakCard() {
        StreakManager.StreakStatus status = StreakManager.getStatus(this);
        String streakTitle = status.streakDays == 1
                ? getString(R.string.daily_streak_single, status.streakDays)
                : getString(R.string.daily_streak_multiple, status.streakDays);
        binding.tvDailyStreakTitle.setText(streakTitle);

        int cappedProgress = Math.min(status.todayCorrect, status.dailyGoal);
        binding.progressDailyGoal.setMax(status.dailyGoal);
        binding.progressDailyGoal.setProgress(cappedProgress);

        if (status.completedToday) {
            binding.tvDailyGoalProgress.setText(
                    getString(R.string.daily_goal_progress_done, status.todayCorrect, status.dailyGoal)
            );
            binding.tvDailyStreakSubtitle.setText(R.string.daily_goal_done_subtitle);
        } else {
            binding.tvDailyGoalProgress.setText(
                    getString(R.string.daily_goal_progress, status.todayCorrect, status.dailyGoal)
            );
            int remaining = Math.max(0, status.dailyGoal - status.todayCorrect);
            binding.tvDailyStreakSubtitle.setText(
                    getString(R.string.daily_goal_remaining_subtitle, remaining)
            );
        }
    }

    private void setupToolbar() {
        binding.toolbar.inflateMenu(R.menu.menu_main);
        binding.toolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_settings) {
                startActivity(new Intent(MainActivity.this, SettingsActivity.class));
                return true;
            }
            return false;
        });
    }

    private void setupRecyclerView() {
        adapter = new VocabularyListAdapter(new VocabularyListAdapter.OnListClickListener() {
            @Override
            public void onListClick(VocabularyListWithCount list) {
                openListDetail(list);
            }

            @Override
            public void onDeleteClick(VocabularyListWithCount list) {
                confirmDeleteList(list);
            }
        });

        binding.rvLists.setLayoutManager(new LinearLayoutManager(this));
        binding.rvLists.setAdapter(adapter);
    }

    private void setupListeners() {
        binding.fabAddList.setOnClickListener(v -> showAddListDialog());
    }

    private void observeViewModel() {
        viewModel.getAllLists().observe(this, lists -> {
            adapter.submitList(lists);
            if (lists == null || lists.isEmpty()) {
                binding.llEmptyState.setVisibility(View.VISIBLE);
                binding.rvLists.setVisibility(View.GONE);
            } else {
                binding.llEmptyState.setVisibility(View.GONE);
                binding.rvLists.setVisibility(View.VISIBLE);
            }
        });
    }

    private void openListDetail(VocabularyListWithCount list) {
        Intent intent = new Intent(this, ListDetailActivity.class);
        intent.putExtra(ListDetailActivity.EXTRA_LIST_ID, list.getId());
        intent.putExtra(ListDetailActivity.EXTRA_LIST_NAME, list.getName());
        intent.putExtra(ListDetailActivity.EXTRA_LIST_TYPE, list.getListType());
        startActivity(intent);
    }

    private void showAddListDialog() {
        DialogAddListBinding dialogBinding = DialogAddListBinding.inflate(LayoutInflater.from(this));

        AccentInputHelper.attach(dialogBinding.etListName);
        AccentInputHelper.attach(dialogBinding.etListDescription);

        final int[] selectedType = {VocabularyList.TYPE_STANDARD};
        updateListTypeSelectionUI(dialogBinding, selectedType[0]);

        dialogBinding.cardTypeStandard.setOnClickListener(v -> {
            selectedType[0] = VocabularyList.TYPE_STANDARD;
            updateListTypeSelectionUI(dialogBinding, selectedType[0]);
        });
        dialogBinding.cardTypeSimple.setOnClickListener(v -> {
            selectedType[0] = VocabularyList.TYPE_SIMPLE;
            updateListTypeSelectionUI(dialogBinding, selectedType[0]);
        });
        dialogBinding.cardTypeDictionary.setOnClickListener(v -> {
            selectedType[0] = VocabularyList.TYPE_DICTIONARY;
            updateListTypeSelectionUI(dialogBinding, selectedType[0]);
        });

        new MaterialAlertDialogBuilder(this)
                .setView(dialogBinding.getRoot())
                .setPositiveButton(R.string.save, (dialog, which) -> {
                    String name = dialogBinding.etListName.getText() != null
                            ? dialogBinding.etListName.getText().toString().trim()
                            : "";
                    String description = dialogBinding.etListDescription.getText() != null
                            ? dialogBinding.etListDescription.getText().toString().trim()
                            : "";

                    if (!name.isEmpty()) {
                        viewModel.createList(name, description, selectedType[0]);
                    } else {
                        Toast.makeText(MainActivity.this, R.string.toast_list_name_empty, Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void updateListTypeSelectionUI(DialogAddListBinding dialogBinding, int selectedType) {
        int activeColor = resolveThemeColor(androidx.appcompat.R.attr.colorPrimary);
        int inactiveColor = resolveThemeColor(R.attr.appCardStrokeColor);
        int activeStrokeWidth = dpToPx(2);
        int inactiveStrokeWidth = dpToPx(1);

        styleTypeCard(dialogBinding.cardTypeStandard, selectedType == VocabularyList.TYPE_STANDARD,
                activeColor, inactiveColor, activeStrokeWidth, inactiveStrokeWidth);
        styleTypeCard(dialogBinding.cardTypeSimple, selectedType == VocabularyList.TYPE_SIMPLE,
                activeColor, inactiveColor, activeStrokeWidth, inactiveStrokeWidth);
        styleTypeCard(dialogBinding.cardTypeDictionary, selectedType == VocabularyList.TYPE_DICTIONARY,
                activeColor, inactiveColor, activeStrokeWidth, inactiveStrokeWidth);
    }

    private void styleTypeCard(
            MaterialCardView card,
            boolean isSelected,
            int activeColor,
            int inactiveColor,
            int activeWidth,
            int inactiveWidth
    ) {
        card.setStrokeColor(isSelected ? activeColor : inactiveColor);
        card.setStrokeWidth(isSelected ? activeWidth : inactiveWidth);
    }

    private int resolveThemeColor(int attrResId) {
        TypedValue typedValue = new TypedValue();
        getTheme().resolveAttribute(attrResId, typedValue, true);
        return typedValue.data;
    }

    private int dpToPx(int dp) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, dp, getResources().getDisplayMetrics()
        ));
    }

    private void confirmDeleteList(VocabularyListWithCount list) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.delete_list_title)
                .setMessage(getString(R.string.confirm_delete_list, list.getName()))
                .setPositiveButton(R.string.delete, (dialog, which) -> viewModel.deleteList(list.getId()))
                .setNegativeButton(R.string.cancel, null)
                .show();
    }
}
