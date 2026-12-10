package com.example.vocabulary.ui.activity;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.widget.Toast;

import androidx.lifecycle.ViewModelProvider;

import com.example.vocabulary.R;
import com.example.vocabulary.data.model.VocabularyItem;
import com.example.vocabulary.databinding.ActivityWordDetailBinding;
import com.example.vocabulary.databinding.DialogEditDictionaryWordBinding;
import com.example.vocabulary.ui.util.AccentInputHelper;
import com.example.vocabulary.ui.util.WindowInsetsHelper;
import com.example.vocabulary.ui.viewmodel.VocabularyViewModel;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

public class WordDetailActivity extends BaseActivity {

    public static final String EXTRA_ITEM_ID = "extra_item_id";

    private ActivityWordDetailBinding binding;
    private VocabularyViewModel viewModel;
    private VocabularyItem currentItem;
    private long itemId = -1L;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityWordDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        WindowInsetsHelper.applyTopBarInsets(binding.appBarLayout);
        WindowInsetsHelper.applyBottomScrollInsets(binding.scrollView);

        itemId = getIntent().getLongExtra(EXTRA_ITEM_ID, -1L);
        if (itemId == -1L) {
            finish();
            return;
        }

        viewModel = new ViewModelProvider(this).get(VocabularyViewModel.class);

        setupToolbar();
        setupListeners();
        observeItem();
    }

    private void setupToolbar() {
        binding.toolbar.inflateMenu(R.menu.menu_word_detail);
        binding.toolbar.setNavigationOnClickListener(v -> finish());
        binding.toolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_edit_word) {
                showEditWordDialog();
                return true;
            }
            return false;
        });
    }

    private void setupListeners() {
        binding.cardPartOfSpeech.setOnClickListener(v -> showPartOfSpeechDialog());
        binding.btnEditEntry.setOnClickListener(v -> showEditWordDialog());
    }

    private void observeItem() {
        viewModel.getItem(itemId).observe(this, item -> {
            if (item == null) {
                return;
            }
            currentItem = item;
            binding.tvWordTitle.setText(item.getPrimaryText());

            String desc = item.formatAssociations("\n\n");
            binding.tvWordDescription.setText(desc);

            String pos = item.getPartOfSpeech();
            if (pos != null && !pos.trim().isEmpty()) {
                binding.tvPartOfSpeech.setText(pos.trim());
            } else {
                binding.tvPartOfSpeech.setText(R.string.part_of_speech_empty);
            }
        });
    }

    private void showEditWordDialog() {
        if (currentItem == null) return;

        DialogEditDictionaryWordBinding dialogBinding =
                DialogEditDictionaryWordBinding.inflate(LayoutInflater.from(this));

        AccentInputHelper.attach(dialogBinding.etEditWord);
        AccentInputHelper.attach(dialogBinding.etEditDescription);

        dialogBinding.etEditWord.setText(currentItem.getPrimaryText());
        dialogBinding.etEditDescription.setText(currentItem.getAssociationText());

        new MaterialAlertDialogBuilder(this)
                .setView(dialogBinding.getRoot())
                .setPositiveButton(R.string.save, (dialog, which) -> {
                    String newWord = dialogBinding.etEditWord.getText() != null
                            ? dialogBinding.etEditWord.getText().toString().trim()
                            : "";
                    String newDesc = dialogBinding.etEditDescription.getText() != null
                            ? dialogBinding.etEditDescription.getText().toString().trim()
                            : "";

                    if (newWord.isEmpty() || newDesc.isEmpty()) {
                        Toast.makeText(this, R.string.toast_fill_both_fields, Toast.LENGTH_SHORT).show();
                        return;
                    }

                    currentItem.setPrimaryText(newWord);
                    currentItem.setAssociationText(newDesc);
                    viewModel.updateWord(currentItem);
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void showPartOfSpeechDialog() {
        if (currentItem == null) return;

        final String[] presets = getResources().getStringArray(R.array.parts_of_speech_options);
        String currentPos = currentItem.getPartOfSpeech() != null ? currentItem.getPartOfSpeech().trim() : "";

        int checkedIndex = -1;
        for (int i = 0; i < presets.length; i++) {
            if (presets[i].equalsIgnoreCase(currentPos)) {
                checkedIndex = i;
                break;
            }
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.choose_part_of_speech)
                .setSingleChoiceItems(presets, checkedIndex, (dialog, which) -> {
                    if (which == presets.length - 1) {
                        // Última opção: personalizada
                        dialog.dismiss();
                        showCustomPartOfSpeechDialog();
                    } else {
                        currentItem.setPartOfSpeech(presets[which]);
                        viewModel.updateWord(currentItem);
                        dialog.dismiss();
                    }
                })
                .setNeutralButton(R.string.clear_part_of_speech, (dialog, which) -> {
                    currentItem.setPartOfSpeech(null);
                    viewModel.updateWord(currentItem);
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void showCustomPartOfSpeechDialog() {
        if (currentItem == null) return;

        TextInputLayout til = new TextInputLayout(this);
        til.setBoxBackgroundMode(TextInputLayout.BOX_BACKGROUND_OUTLINE);
        til.setHint(getString(R.string.part_of_speech_custom_hint));
        int pad = Math.round(20 * getResources().getDisplayMetrics().density);
        til.setPadding(pad, pad, pad, 0);

        TextInputEditText et = new TextInputEditText(til.getContext());
        if (currentItem.getPartOfSpeech() != null) {
            et.setText(currentItem.getPartOfSpeech());
        }
        AccentInputHelper.attach(et);
        til.addView(et);

        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.part_of_speech_label)
                .setView(til)
                .setPositiveButton(R.string.save, (dialog, which) -> {
                    String value = et.getText() != null ? et.getText().toString().trim() : "";
                    currentItem.setPartOfSpeech(value.isEmpty() ? null : value);
                    viewModel.updateWord(currentItem);
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }
}
