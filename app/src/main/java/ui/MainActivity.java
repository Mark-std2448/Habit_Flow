package ui;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.*;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.habitflow.R;
import com.google.android.material.navigation.NavigationView;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

import data.AppDatabase;
import data.Habit;
import logic.HabitItem;
import logic.HabitManager;

public class MainActivity extends AppCompatActivity {

    private HabitManager manager;
    private HabitAdapter adapter;
    private List<HabitItem> filteredList;
    private DrawerLayout drawerLayout;
    private NavigationView navigationView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        int userId = getSharedPreferences("HabitPrefs", MODE_PRIVATE).getInt("loggedUserId", -1);
        if (userId == -1) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        setContentView(R.layout.activity_main);

        manager = new HabitManager();
        manager.init(this);
        manager.setCurrentUserId(userId);

        filteredList = new ArrayList<>();

        drawerLayout = findViewById(R.id.drawer_layout);
        navigationView = findViewById(R.id.nav_view);
        ImageButton buttonOpenMenu = findViewById(R.id.buttonOpenMenu);

        RecyclerView recyclerView = findViewById(R.id.recyclerViewHabits);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new HabitAdapter(this, manager, filteredList);
        recyclerView.setAdapter(adapter);

        buttonOpenMenu.setOnClickListener(v -> drawerLayout.openDrawer(GravityCompat.START));
        navigationView.setNavigationItemSelectedListener(item -> {
            int id = item.getItemId();
            drawerLayout.closeDrawer(GravityCompat.START);

            if (id == R.id.nav_home) {
                findViewById(R.id.recyclerViewHabits).setVisibility(View.VISIBLE);
                findViewById(R.id.layoutFilters).setVisibility(View.VISIBLE);
                findViewById(R.id.layoutStatistics).setVisibility(View.GONE);
                ((TextView) findViewById(R.id.textTitle)).setText("HabitFlow");
                navigationView.setCheckedItem(R.id.nav_home);

            } else if (id == R.id.nav_logout) {
                getSharedPreferences("HabitPrefs", MODE_PRIVATE).edit().remove("loggedUserId").apply();
                startActivity(new Intent(this, LoginActivity.class));
                finish();
            }
            return true;
        });
    }

    private void refreshCategoryChips() {
        categoryChipsLayout.removeAllViews();

        Button uncompletedChip = new Button(this, null, android.R.attr.buttonStyleSmall);
        LinearLayout.LayoutParams uParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        uParams.setMargins(0, 0, 24, 0);
        uncompletedChip.setLayoutParams(uParams);
        uncompletedChip.setText("НЕВЫПОЛНЕННЫЕ");
        uncompletedChip.setTextSize(12);
        uncompletedChip.setPadding(24, 0, 24, 0);

        if (isOnlyUncompleted) {
            uncompletedChip.setBackgroundColor(androidx.core.content.ContextCompat.getColor(this, R.color.accent_blue));
            uncompletedChip.setTextColor(android.graphics.Color.WHITE);
        } else {
            uncompletedChip.setBackgroundColor(androidx.core.content.ContextCompat.getColor(this, R.color.surface_color));
            uncompletedChip.setTextColor(androidx.core.content.ContextCompat.getColor(this, R.color.text_primary));
        }
        uncompletedChip.setOnClickListener(v -> {
            v.performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP);
            isOnlyUncompleted = !isOnlyUncompleted;
            updateFilterAndSort();
        });
        categoryChipsLayout.addView(uncompletedChip);

        List<String> categories = new ArrayList<>();
        for (HabitItem item : manager.getHabits()) {
            if (item.habit.isArchived == isShowingArchive) {
                if (!categories.contains(item.habit.category)) categories.add(item.habit.category);
            }
        }
        java.util.Collections.sort(categories, String::compareToIgnoreCase);
        List<String> sortedCategories = new ArrayList<>();
        sortedCategories.add("Все");
        if (categories.contains("Общее")) { sortedCategories.add("Общее"); categories.remove("Общее"); }
        sortedCategories.addAll(categories);

        for (String cat : sortedCategories) {
            Button chip = new Button(this, null, android.R.attr.buttonStyleSmall);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            params.setMargins(0, 0, 16, 0);
            chip.setLayoutParams(params);
            chip.setText(cat.toUpperCase());
            chip.setTextSize(12);
            chip.setPadding(24, 0, 24, 0);

            if (cat.equals(selectedCategory)) {
                chip.setBackgroundColor(androidx.core.content.ContextCompat.getColor(this, R.color.accent_blue));
                chip.setTextColor(android.graphics.Color.WHITE);
            } else {
                chip.setBackgroundColor(androidx.core.content.ContextCompat.getColor(this, R.color.surface_color));
                chip.setTextColor(androidx.core.content.ContextCompat.getColor(this, R.color.text_primary));
            }

            chip.setOnClickListener(v -> {
                v.performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP);
                selectedCategory = cat;
                updateFilterAndSort();
            });
            categoryChipsLayout.addView(chip);
        }
    }

    private void updateFilterAndSort() {
        if (filteredList == null) filteredList = new ArrayList<>();
        filteredList.clear();

        for (HabitItem item : manager.getHabits()) {
            if (item.habit.isArchived != isShowingArchive) continue;
            if (isOnlyUncompleted && item.isCompletedToday()) continue;

            boolean matchesCategory = selectedCategory.equals("Все") || item.habit.category.equalsIgnoreCase(selectedCategory);
            boolean matchesSearch = currentSearchQuery.isEmpty() ||
                    item.habit.name.toLowerCase().contains(currentSearchQuery.toLowerCase()) ||
                    item.habit.category.toLowerCase().contains(currentSearchQuery.toLowerCase());

            if (matchesCategory && matchesSearch) {
                filteredList.add(item);
            }
        }

        if (isSortByName) {
            java.util.Collections.sort(filteredList, (h1, h2) -> h1.habit.name.compareToIgnoreCase(h2.habit.name));
        } else if (isSortByStreak) {
            java.util.Collections.sort(filteredList, (h1, h2) -> Integer.compare(h2.getStreak(), h1.getStreak()));
        }

        refreshCategoryChips();
        if (adapter != null) adapter.notifyDataSetChanged();
    }

    private void showAddHabitDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Создание привычки");

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(45, 20, 45, 20);

        final EditText editName = new EditText(this);
        editName.setHint("Название");
        layout.addView(editName);

        final EditText editTarget = new EditText(this);
        editTarget.setHint("Количество повторений в день");
        editTarget.setInputType(InputType.TYPE_CLASS_NUMBER);
        layout.addView(editTarget);

        final AutoCompleteTextView editCategory = new AutoCompleteTextView(this);
        editCategory.setHint("Категория (выберите или введите новую)");

        List<String> existingCategories = getExistingCategories();
        ArrayAdapter<String> catAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_dropdown_item_1line, existingCategories);
        editCategory.setAdapter(catAdapter);

        editCategory.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) editCategory.showDropDown();
        });
        editCategory.setOnClickListener(v -> editCategory.showDropDown());

        layout.addView(editCategory);

        final EditText editEndDate = new EditText(this);
        editEndDate.setHint("Выбрать дату окончания");
        editEndDate.setFocusable(false);
        editEndDate.setClickable(true);
        editEndDate.setOnClickListener(v -> {
            Calendar c = Calendar.getInstance();
            int year = c.get(Calendar.YEAR);
            int month = c.get(Calendar.MONTH);
            int day = c.get(Calendar.DAY_OF_MONTH);

            android.app.DatePickerDialog datePickerDialog = new android.app.DatePickerDialog(this,
                    (view, selectedYear, selectedMonth, selectedDay) -> {
                        String formattedDate = String.format(Locale.getDefault(), "%02d.%02d.%04d",
                                selectedDay, selectedMonth + 1, selectedYear);
                        editEndDate.setText(formattedDate);
                    }, year, month, day);
            datePickerDialog.show();
        });
        layout.addView(editEndDate);

        final CheckBox checkNotify = new CheckBox(this);
        checkNotify.setText("Включить напоминание");
        checkNotify.setPadding(0, 20, 0, 10);
        layout.addView(checkNotify);

        final Button buttonTimePicker = new Button(this);
        buttonTimePicker.setText("Выбрать время (по умолчанию 12:00)");
        buttonTimePicker.setVisibility(View.GONE);
        layout.addView(buttonTimePicker);

        final String[] chosenTime = {"12:00"};

        checkNotify.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked) {
                buttonTimePicker.setVisibility(View.VISIBLE);
            } else {
                buttonTimePicker.setVisibility(View.GONE);
            }
        });

        buttonTimePicker.setOnClickListener(v -> {
            Calendar c = Calendar.getInstance();
            int hour = c.get(Calendar.HOUR_OF_DAY);
            int minute = c.get(Calendar.MINUTE);

            new android.app.TimePickerDialog(this, (view, hourOfDay, minuteOfHour) -> {
                chosenTime[0] = String.format(Locale.getDefault(), "%02d:%02d", hourOfDay, minuteOfHour);
                buttonTimePicker.setText("Время напоминания: " + chosenTime[0]);
            }, hour, minute, true).show();
        });

        builder.setView(layout);

        builder.setPositiveButton("Добавить", (dialog, which) -> {
            String name = editName.getText().toString().trim();
            String targetStr = editTarget.getText().toString().trim();
            String category = editCategory.getText().toString().trim();
            String endDate = editEndDate.getText().toString().trim();
            int target = 1;

            if (!targetStr.isEmpty()) {
                try { target = Integer.parseInt(targetStr); } catch (NumberFormatException ignored) {}
            }

            if (!name.isEmpty()) {
                int currentUserId = getSharedPreferences("HabitPrefs", MODE_PRIVATE).getInt("loggedUserId", -1);

                Habit newHabit = new Habit(currentUserId, name, target, category, endDate);

                newHabit.hasNotification = checkNotify.isChecked();
                newHabit.notificationTime = newHabit.hasNotification ? chosenTime[0] : "";

                final Habit finalHabit = newHabit;
                new Thread(() -> {
                    AppDatabase db = AppDatabase.getInstance(MainActivity.this);
                    long generatedId = db.habitDao().insertHabit(finalHabit);
                    finalHabit.id = (int) generatedId;

                    if (finalHabit.hasNotification) {
                        runOnUiThread(() -> scheduleHabitAlarm(finalHabit));
                    }

                    runOnUiThread(() -> saveAndRefresh());
                }).start();
            }
        });
        builder.setNegativeButton("Отмена", null);
        builder.show();
    }
    public void saveAndRefresh() {
        // Заглушка
    }
}