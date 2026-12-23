package com.example.pocketflow.activity;

import android.app.AlertDialog;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import com.example.pocketflow.R;
import com.example.pocketflow.business.SavingsGoalService;
import com.example.pocketflow.business.SavingsGoalValidator;
import com.example.pocketflow.model.GoalMovement;
import com.example.pocketflow.model.SavingsGoal;
import com.example.pocketflow.repository.SavingsGoalRepository;
import java.text.NumberFormat;
import java.util.Locale;

/** Coordinates local goal editing, movements, lifecycle actions and history display. */
public class SavingsGoalsActivity extends AppCompatActivity {
    private SavingsGoalRepository repository;
    private SavingsGoalService service;
    private LinearLayout list;
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state); setContentView(R.layout.activity_savings_goals);
        repository = new SavingsGoalRepository(this); service = new SavingsGoalService(repository);
        list = findViewById(R.id.goalsList);
        findViewById(R.id.goalsBack).setOnClickListener(v -> finish());
        findViewById(R.id.createGoal).setOnClickListener(v -> showGoalEditor(null));
        render();
    }
    private void render() {
        list.removeAllViews();
        boolean empty = repository.getAll().isEmpty();
        findViewById(R.id.goalsEmpty).setVisibility(empty ? View.VISIBLE : View.GONE);
        NumberFormat money = NumberFormat.getCurrencyInstance(new Locale("vi", "VN")); money.setMaximumFractionDigits(0);
        String[] labels = getResources().getStringArray(R.array.expense_categories);
        for (SavingsGoal goal : repository.getAll()) {
            LinearLayout card = new LinearLayout(this); card.setOrientation(LinearLayout.VERTICAL);
            int pad = getResources().getDimensionPixelSize(R.dimen.dashboard_row_padding);
            card.setPadding(pad, pad, pad, pad); card.setBackground(ContextCompat.getDrawable(this, R.drawable.bg_transaction_card));
            LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(-1, -2);
            cardParams.topMargin = getResources().getDimensionPixelSize(R.dimen.dashboard_row_gap);
            TextView title = new TextView(this); title.setText(goal.getName()); title.setTextColor(ContextCompat.getColor(this, R.color.navy)); title.setTextSize(18); title.setTypeface(null, 1); card.addView(title);
            SavingsGoalService.Progress progress = service.progress(goal.getId());
            TextView summary = new TextView(this); summary.setText(getString(R.string.goal_progress,
                    money.format(progress.getSaved()), money.format(progress.getTarget()), progress.getPercent(), localizedStatus(goal.getStatus())));
            summary.setTextColor(ContextCompat.getColor(this, R.color.muted)); card.addView(summary);
            TextView date = new TextView(this); date.setText(getString(R.string.goal_target_date,
                    goal.getTargetDate() == null ? getString(R.string.goal_no_target_date) : goal.getTargetDate())); date.setTextColor(ContextCompat.getColor(this, R.color.muted)); card.addView(date);
            addButton(card, getString(R.string.goal_edit), () -> showGoalEditor(goal));
            if (SavingsGoal.ACTIVE.equals(goal.getStatus())) {
                addButton(card, getString(R.string.goal_contribute), () -> showMovement(goal, true));
                addButton(card, getString(R.string.goal_withdraw), () -> showMovement(goal, false));
                addButton(card, getString(R.string.goal_pause), () -> runAction(() -> service.pause(goal.getId())));
                addButton(card, getString(R.string.goal_complete), () -> confirmComplete(goal));
            } else if (SavingsGoal.PAUSED.equals(goal.getStatus())) {
                addButton(card, getString(R.string.goal_resume), () -> runAction(() -> service.resume(goal.getId())));
            }
            addButton(card, getString(R.string.goal_history), () -> showHistory(goal));
            list.addView(card, cardParams);
        }
    }
    private String localizedStatus(String status) {
        return SavingsGoal.ACTIVE.equals(status) ? getString(R.string.goal_status_active)
                : SavingsGoal.PAUSED.equals(status) ? getString(R.string.goal_status_paused) : getString(R.string.goal_status_completed);
    }
    private void addButton(LinearLayout card, String label, Runnable action) {
        android.widget.Button button = new android.widget.Button(this); button.setText(label); button.setAllCaps(false);
        button.setMinHeight(48); button.setOnClickListener(v -> action.run()); card.addView(button);
    }
    private void showGoalEditor(SavingsGoal goal) {
        LinearLayout fields = new LinearLayout(this); fields.setOrientation(LinearLayout.VERTICAL); fields.setPadding(24, 8, 24, 0);
        EditText name = field(getString(R.string.goal_name), InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        EditText target = field(getString(R.string.goal_target), InputType.TYPE_CLASS_NUMBER);
        EditText date = field(getString(R.string.goal_target_date_hint), InputType.TYPE_CLASS_DATETIME | InputType.TYPE_DATETIME_VARIATION_DATE);
        fields.addView(name); fields.addView(target); fields.addView(date);
        if (goal != null) { name.setText(goal.getName()); target.setText(String.valueOf(goal.getTargetAmount())); if (goal.getTargetDate() != null) date.setText(goal.getTargetDate()); }
        new AlertDialog.Builder(this).setTitle(goal == null ? R.string.goal_create : R.string.goal_edit)
                .setView(fields).setNegativeButton(R.string.cancel, null).setPositiveButton(R.string.save, (dialog, which) -> {
                    long amount; try { amount = Long.parseLong(target.getText().toString().trim()); } catch (NumberFormatException error) { amount = 0; }
                    String error = SavingsGoalValidator.validate(name.getText().toString(), amount, date.getText().toString());
                    if (!SavingsGoalValidator.VALID.equals(error)) { Toast.makeText(this, validationMessage(error), Toast.LENGTH_LONG).show(); return; }
                    boolean saved = goal == null ? service.create(name.getText().toString(), amount, date.getText().toString()) > 0
                            : service.edit(goal.getId(), name.getText().toString(), amount, date.getText().toString());
                    if (saved) { Toast.makeText(this, R.string.goal_saved, Toast.LENGTH_SHORT).show(); render(); }
                    else Toast.makeText(this, R.string.storage_error, Toast.LENGTH_LONG).show();
                }).show();
    }
    private EditText field(String hint, int type) { EditText field = new EditText(this); field.setHint(hint); field.setInputType(type); field.setMinHeight(48); return field; }
    private int validationMessage(String error) {
        return SavingsGoalValidator.NAME_REQUIRED.equals(error) ? R.string.goal_error_name
                : SavingsGoalValidator.TARGET_INVALID.equals(error) ? R.string.goal_error_target : R.string.goal_error_date;
    }
    private void showMovement(SavingsGoal goal, boolean contribution) {
        View view = getLayoutInflater().inflate(R.layout.dialog_goal_movement, null);
        EditText amount = view.findViewById(R.id.goalMovementAmount); EditText note = view.findViewById(R.id.goalMovementNote);
        new AlertDialog.Builder(this).setTitle(contribution ? R.string.goal_contribute : R.string.goal_withdraw)
                .setView(view).setNegativeButton(R.string.cancel, null).setPositiveButton(R.string.save, (dialog, which) -> {
                    long value; try { value = Long.parseLong(amount.getText().toString().trim()); } catch (NumberFormatException error) { value = 0; }
                    boolean success = value > 0 && (contribution ? service.contribute(goal.getId(), value, note.getText().toString())
                            : service.withdraw(goal.getId(), value, note.getText().toString()));
                    Toast.makeText(this, success ? R.string.goal_movement_saved : R.string.goal_movement_error, Toast.LENGTH_LONG).show();
                    if (success) render();
                }).show();
    }
    private void confirmComplete(SavingsGoal goal) {
        new AlertDialog.Builder(this).setMessage(R.string.goal_complete_confirm).setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.goal_complete, (d, w) -> runAction(() -> service.complete(goal.getId()))).show();
    }
    private interface Action { boolean run(); }
    private void runAction(Action action) { if (action.run()) render(); else Toast.makeText(this, R.string.goal_action_error, Toast.LENGTH_LONG).show(); }
    private void showHistory(SavingsGoal goal) {
        StringBuilder text = new StringBuilder();
        for (GoalMovement movement : repository.getMovements(goal.getId())) {
            text.append(movement.getMovementDate()).append(" · ").append(GoalMovement.CONTRIBUTION.equals(movement.getDirection()) ? "+" : "−")
                    .append(movement.getAmount());
            if (movement.getNote() != null && !movement.getNote().trim().isEmpty()) text.append(" · ").append(movement.getNote());
            text.append('\n');
        }
        new AlertDialog.Builder(this).setTitle(R.string.goal_history).setMessage(text.length() == 0 ? getString(R.string.goal_history_empty) : text.toString())
                .setPositiveButton(R.string.back, null).show();
    }
    @Override protected void onResume() { super.onResume(); if (list != null) render(); }
    @Override protected void onDestroy() { repository.close(); super.onDestroy(); }
}
