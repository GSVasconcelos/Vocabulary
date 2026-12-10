package com.example.vocabulary.ui.activity;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputFilter;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.widget.SearchView;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.vocabulary.R;
import com.example.vocabulary.data.model.VocabularyItem;
import com.example.vocabulary.data.model.VocabularyList;
import com.example.vocabulary.databinding.ActivityListDetailBinding;
import com.example.vocabulary.databinding.DialogAddWordBinding;
import com.example.vocabulary.databinding.DialogSortModeBinding;
import com.example.vocabulary.databinding.DialogSortOrderBinding;
import com.example.vocabulary.ui.adapter.VocabularyItemAdapter;
import com.example.vocabulary.ui.util.AccentInputHelper;
import com.example.vocabulary.ui.util.WindowInsetsHelper;
import com.example.vocabulary.ui.viewmodel.VocabularyViewModel;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.text.Collator;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class ListDetailActivity extends BaseActivity {

    public static final String EXTRA_LIST_ID = "extra_list_id";
    public static final String EXTRA_LIST_NAME = "extra_list_name";
    public static final String EXTRA_LIST_TYPE = "extra_list_type";

    private static final int MAX_WORD_LENGTH = 20;

    private static final int SORT_NEWEST = 0;
    private static final int SORT_OLDEST = 1;
    private static final int SORT_ALPHA_ASC = 2;
    private static final int SORT_ALPHA_DESC = 3;

    private ActivityListDetailBinding binding;
    private VocabularyViewModel viewModel;
    private VocabularyItemAdapter adapter;

    private long listId = -1L;
    private String listName = "";
    private int listType = VocabularyList.TYPE_STANDARD;

    private List<VocabularyItem> allItems = new ArrayList<>();
    private String searchQuery = "";
    private int sortOrder = SORT_NEWEST;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityListDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        WindowInsetsHelper.applyTopBarInsets(binding.appBarLayout);
        WindowInsetsHelper.applyBottomScrollInsets(binding.rvWords);
        WindowInsetsHelper.applyFabInsets(binding.fabAddWord);

        listId = getIntent().getLongExtra(EXTRA_LIST_ID, -1L);
        listName = getIntent().getStringExtra(EXTRA_LIST_NAME);
        if (listName == null) listName = "";
        listType = getIntent().getIntExtra(EXTRA_LIST_TYPE, VocabularyList.TYPE_STANDARD);

        if (listId == -1L) {
            Toast.makeText(this, R.string.toast_invalid_list, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        viewModel = new ViewModelProvider(this).get(VocabularyViewModel.class);

        setupToolbar();
        setupRecyclerView();
        setupSearchAndSort();
        setupListeners();
        applyListTypeUi();
        observeViewModel();
    }

    private void setupToolbar() {
        binding.toolbar.setTitle(listName);
        binding.toolbar.setNavigationOnClickListener(v -> finish());
    }

    private void setupRecyclerView() {
        adapter = new VocabularyItemAdapter(new VocabularyItemAdapter.OnWordInteractionListener() {
            @Override
            public void onWordClick(VocabularyItem item) {
                if (listType == VocabularyList.TYPE_DICTIONARY) {
                    Intent intent = new Intent(ListDetailActivity.this, WordDetailActivity.class);
                    intent.putExtra(WordDetailActivity.EXTRA_ITEM_ID, item.getId());
                    startActivity(intent);
                }
            }

            @Override
            public void onDeleteClick(VocabularyItem item) {
                confirmDeleteWord(item);
            }
        });
        adapter.setListType(listType);
        binding.rvWords.setLayoutManager(new LinearLayoutManager(this));
        binding.rvWords.setAdapter(adapter);
    }

    private void setupSearchAndSort() {
        EditText searchEditText = binding.searchView.findViewById(androidx.appcompat.R.id.search_src_text);
        if (searchEditText != null) {
            searchEditText.setTextColor(resolveThemeColor(R.attr.appTextPrimaryColor));
            searchEditText.setHintTextColor(resolveThemeColor(R.attr.appTextSecondaryColor));
            AccentInputHelper.attach(searchEditText);
        }

        binding.searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                searchQuery = query != null ? query : "";
                applyFilterAndSort();
                return true;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                searchQuery = newText != null ? newText : "";
                applyFilterAndSort();
                return true;
            }
        });

        binding.btnSortOrder.setOnClickListener(v -> showSortOrderDialog());
    }

    private void applyListTypeUi() {
        adapter.setListType(listType);
        if (listType == VocabularyList.TYPE_SIMPLE) {
            binding.btnStartGame.setVisibility(View.GONE);
        } else {
            binding.btnStartGame.setVisibility(View.VISIBLE);
        }
        updateGameActionCardVisibility();
    }

    private void updateGameActionCardVisibility() {
        boolean hasSubtitle = binding.tvListSubtitle.getVisibility() == View.VISIBLE;
        boolean hasGameBtn = binding.btnStartGame.getVisibility() == View.VISIBLE;
        binding.cardGameAction.setVisibility((hasSubtitle || hasGameBtn) ? View.VISIBLE : View.GONE);
    }

    private void confirmDeleteWord(VocabularyItem item) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.delete_word_title)
                .setMessage(getString(R.string.confirm_delete_word, item.getPrimaryText()))
                .setPositiveButton(R.string.delete, (dialog, which) -> viewModel.deleteWord(item))
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void setupListeners() {
        binding.fabAddWord.setOnClickListener(v -> showAddWordDialog());

        binding.btnStartGame.setOnClickListener(v -> {
            if (allItems.isEmpty()) {
                Toast.makeText(
                        ListDetailActivity.this,
                        R.string.toast_add_word_first,
                        Toast.LENGTH_SHORT
                ).show();
                return;
            }

            if (listType == VocabularyList.TYPE_DICTIONARY) {
                // No Dicionário, o sort vai direto no estilo Definição (texto) -> Palavra
                startGame(true, true);
            } else {
                showStartGameModeDialog();
            }
        });
    }

    private void showStartGameModeDialog() {
        DialogSortModeBinding dialogBinding = DialogSortModeBinding.inflate(LayoutInflater.from(this));

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setView(dialogBinding.getRoot())
                .setNegativeButton(R.string.cancel, null)
                .create();

        dialogBinding.cardModeNormal.setOnClickListener(v -> {
            dialog.dismiss();
            startGame(false, false);
        });

        dialogBinding.cardModeReverse.setOnClickListener(v -> {
            dialog.dismiss();
            startGame(true, false);
        });

        dialog.show();
    }

    private void showSortOrderDialog() {
        DialogSortOrderBinding dialogBinding = DialogSortOrderBinding.inflate(LayoutInflater.from(this));

        int activeColor = resolveThemeColor(androidx.appcompat.R.attr.colorPrimary);
        int inactiveColor = resolveThemeColor(R.attr.appCardStrokeColor);
        int activeWidth = dpToPx(2);
        int inactiveWidth = dpToPx(1);

        styleSortCard(dialogBinding.cardSortNewest, sortOrder == SORT_NEWEST, activeColor, inactiveColor, activeWidth, inactiveWidth);
        styleSortCard(dialogBinding.cardSortOldest, sortOrder == SORT_OLDEST, activeColor, inactiveColor, activeWidth, inactiveWidth);
        styleSortCard(dialogBinding.cardSortAlphaAsc, sortOrder == SORT_ALPHA_ASC, activeColor, inactiveColor, activeWidth, inactiveWidth);
        styleSortCard(dialogBinding.cardSortAlphaDesc, sortOrder == SORT_ALPHA_DESC, activeColor, inactiveColor, activeWidth, inactiveWidth);

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setView(dialogBinding.getRoot())
                .setNegativeButton(R.string.cancel, null)
                .create();

        dialogBinding.cardSortNewest.setOnClickListener(v -> {
            sortOrder = SORT_NEWEST;
            applyFilterAndSort();
            dialog.dismiss();
        });
        dialogBinding.cardSortOldest.setOnClickListener(v -> {
            sortOrder = SORT_OLDEST;
            applyFilterAndSort();
            dialog.dismiss();
        });
        dialogBinding.cardSortAlphaAsc.setOnClickListener(v -> {
            sortOrder = SORT_ALPHA_ASC;
            applyFilterAndSort();
            dialog.dismiss();
        });
        dialogBinding.cardSortAlphaDesc.setOnClickListener(v -> {
            sortOrder = SORT_ALPHA_DESC;
            applyFilterAndSort();
            dialog.dismiss();
        });

        dialog.show();
    }

    private void styleSortCard(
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

    private void startGame(boolean reverseMode, boolean dictionaryMode) {
        Intent intent = new Intent(ListDetailActivity.this, GameActivity.class);
        intent.putExtra(GameActivity.EXTRA_LIST_ID, listId);
        intent.putExtra(GameActivity.EXTRA_LIST_NAME, listName);
        intent.putExtra(GameActivity.EXTRA_REVERSE_MODE, reverseMode);
        intent.putExtra(GameActivity.EXTRA_DICTIONARY_MODE, dictionaryMode);
        startActivity(intent);
    }

    private void observeViewModel() {
        viewModel.getList(listId).observe(this, list -> {
            if (list != null) {
                listName = list.getName();
                listType = list.getListType();
                binding.toolbar.setTitle(list.getName());

                if (list.getDescription() != null && !list.getDescription().trim().isEmpty()) {
                    binding.tvListSubtitle.setText(list.getDescription());
                    binding.tvListSubtitle.setVisibility(View.VISIBLE);
                } else {
                    binding.tvListSubtitle.setVisibility(View.GONE);
                }
                applyListTypeUi();
            }
        });

        viewModel.getItemsForList(listId).observe(this, items -> {
            allItems = items != null ? items : new ArrayList<>();
            applyFilterAndSort();
        });
    }

    private void applyFilterAndSort() {
        List<VocabularyItem> filtered = new ArrayList<>();
        String normalizedQuery = normalizeForSearch(searchQuery);

        for (VocabularyItem item : allItems) {
            if (normalizedQuery.isEmpty() || matchesQuery(item, normalizedQuery)) {
                filtered.add(item);
            }
        }

        if (sortOrder == SORT_NEWEST) {
            Collections.sort(filtered, (a, b) -> Long.compare(b.getId(), a.getId()));
        } else if (sortOrder == SORT_OLDEST) {
            Collections.sort(filtered, (a, b) -> Long.compare(a.getId(), b.getId()));
        } else {
            final Collator collator = Collator.getInstance(Locale.getDefault());
            collator.setStrength(Collator.PRIMARY);
            Collections.sort(filtered, (a, b) -> {
                String pA = a.getPrimaryText() != null ? a.getPrimaryText().trim() : "";
                String pB = b.getPrimaryText() != null ? b.getPrimaryText().trim() : "";
                int cmp = collator.compare(pA, pB);
                return sortOrder == SORT_ALPHA_ASC ? cmp : -cmp;
            });
        }

        adapter.submitList(filtered);

        if (allItems.isEmpty()) {
            binding.tvEmptyWords.setText(R.string.empty_words);
            binding.llEmptyWords.setVisibility(View.VISIBLE);
            binding.rvWords.setVisibility(View.GONE);
        } else if (filtered.isEmpty()) {
            binding.tvEmptyWords.setText(R.string.empty_search_results);
            binding.llEmptyWords.setVisibility(View.VISIBLE);
            binding.rvWords.setVisibility(View.GONE);
        } else {
            binding.llEmptyWords.setVisibility(View.GONE);
            binding.rvWords.setVisibility(View.VISIBLE);
        }
    }

    private boolean matchesQuery(VocabularyItem item, String normalizedQuery) {
        if (normalizeForSearch(item.getPrimaryText()).contains(normalizedQuery)) return true;
        if (normalizeForSearch(item.getAssociationText()).contains(normalizedQuery)) return true;
        if (normalizeForSearch(item.getAssociationText2()).contains(normalizedQuery)) return true;
        if (normalizeForSearch(item.getAssociationText3()).contains(normalizedQuery)) return true;
        return normalizeForSearch(item.getPartOfSpeech()).contains(normalizedQuery);
    }

    private String normalizeForSearch(String input) {
        if (input == null) return "";
        String lower = input.trim().toLowerCase(Locale.ROOT);
        return Normalizer.normalize(lower, Normalizer.Form.NFD)
                .replaceAll("\\p{InCombiningDiacriticalMarks}+", "");
    }

    private void showAddWordDialog() {
        DialogAddWordBinding dialogBinding = DialogAddWordBinding.inflate(LayoutInflater.from(this));

        AccentInputHelper.attach(dialogBinding.etPrimaryText);
        AccentInputHelper.attach(dialogBinding.etAssociationText);
        AccentInputHelper.attach(dialogBinding.etAssociationText2);
        AccentInputHelper.attach(dialogBinding.etAssociationText3);

        if (listType == VocabularyList.TYPE_SIMPLE) {
            dialogBinding.tilPrimaryText.setHint(getString(R.string.simple_word_hint));
            dialogBinding.tilAssociationText.setVisibility(View.GONE);
            dialogBinding.tilAssociationText2.setVisibility(View.GONE);
            dialogBinding.tilAssociationText3.setVisibility(View.GONE);
            applyLengthLimit(dialogBinding.tilPrimaryText, dialogBinding.etPrimaryText, MAX_WORD_LENGTH);
        } else if (listType == VocabularyList.TYPE_DICTIONARY) {
            dialogBinding.tilPrimaryText.setHint(getString(R.string.dict_word_hint));
            dialogBinding.tilAssociationText.setHint(getString(R.string.dict_description_hint));
            dialogBinding.tilAssociationText.setVisibility(View.VISIBLE);
            dialogBinding.tilAssociationText2.setVisibility(View.GONE);
            dialogBinding.tilAssociationText3.setVisibility(View.GONE);
        } else {
            dialogBinding.tilPrimaryText.setHint(getString(R.string.primary_text_hint));
            dialogBinding.tilAssociationText.setHint(getString(R.string.association_text_hint));
            dialogBinding.tilAssociationText.setVisibility(View.VISIBLE);
            dialogBinding.tilAssociationText2.setVisibility(View.VISIBLE);
            dialogBinding.tilAssociationText3.setVisibility(View.VISIBLE);

            applyLengthLimit(dialogBinding.tilPrimaryText, dialogBinding.etPrimaryText, MAX_WORD_LENGTH);
            applyLengthLimit(dialogBinding.tilAssociationText, dialogBinding.etAssociationText, MAX_WORD_LENGTH);
            applyLengthLimit(dialogBinding.tilAssociationText2, dialogBinding.etAssociationText2, MAX_WORD_LENGTH);
            applyLengthLimit(dialogBinding.tilAssociationText3, dialogBinding.etAssociationText3, MAX_WORD_LENGTH);
        }

        new MaterialAlertDialogBuilder(this)
                .setView(dialogBinding.getRoot())
                .setPositiveButton(R.string.save, (dialog, which) -> {
                    String primaryText = getTrimmedText(dialogBinding.etPrimaryText);
                    String association1 = getTrimmedText(dialogBinding.etAssociationText);
                    String association2 = getTrimmedText(dialogBinding.etAssociationText2);
                    String association3 = getTrimmedText(dialogBinding.etAssociationText3);

                    if (listType == VocabularyList.TYPE_SIMPLE) {
                        if (!primaryText.isEmpty()) {
                            viewModel.addWord(listId, primaryText, null, null, null, null);
                        } else {
                            Toast.makeText(ListDetailActivity.this, R.string.toast_fill_primary_field, Toast.LENGTH_SHORT).show();
                        }
                    } else if (listType == VocabularyList.TYPE_DICTIONARY) {
                        if (!primaryText.isEmpty() && !association1.isEmpty()) {
                            viewModel.addWord(listId, primaryText, association1, null, null, null);
                        } else {
                            Toast.makeText(ListDetailActivity.this, R.string.toast_fill_dict_fields, Toast.LENGTH_SHORT).show();
                        }
                    } else {
                        if (!primaryText.isEmpty() && !association1.isEmpty()) {
                            viewModel.addWord(listId, primaryText, association1, association2, association3, null);
                        } else {
                            Toast.makeText(ListDetailActivity.this, R.string.toast_fill_both_fields, Toast.LENGTH_SHORT).show();
                        }
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void applyLengthLimit(TextInputLayout til, TextInputEditText et, int maxLength) {
        til.setCounterEnabled(true);
        til.setCounterMaxLength(maxLength);
        et.setFilters(new InputFilter[]{new InputFilter.LengthFilter(maxLength)});
    }

    private String getTrimmedText(TextInputEditText editText) {
        return editText.getText() != null ? editText.getText().toString().trim() : "";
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
}
