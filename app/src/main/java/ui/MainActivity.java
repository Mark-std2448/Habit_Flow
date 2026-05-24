package ui;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.HapticFeedbackConstants;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.habitflow.R;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.navigation.NavigationView;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.*;

import com.google.android.material.progressindicator.LinearProgressIndicator;
import data.AppDatabase;
import data.Habit;
import logic.AlarmReceiver;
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
        new AlarmReceiver().onReceive(this, new Intent());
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
        buttonOpenMenu = findViewById(R.id.buttonOpenMenu);
        navigationView = findViewById(R.id.nav_view);

        updateHeaderProgress();

        categoryChipsLayout = findViewById(R.id.categoryChipsLayout);
        EditText searchInput = findViewById(R.id.searchEditText);
        RecyclerView recyclerView = findViewById(R.id.recyclerViewHabits);
        addBtn = findViewById(R.id.buttonAdd);
        Button clearBtn = findViewById(R.id.buttonClear);
        Button sortNameBtn = findViewById(R.id.buttonSortName);
        Button sortStreakBtn = findViewById(R.id.buttonSortStreak);
        Button debugTimeBtn = findViewById(R.id.buttonDebugTime);

        updateFilterAndSort();

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new HabitAdapter(this, manager, filteredList);        recyclerView.setAdapter(adapter);

        scheduleDailyNotification();

        buttonOpenMenu.setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
            updateHeaderProgress();
            drawerLayout.openDrawer(GravityCompat.START);
        });

        navigationView.setNavigationItemSelectedListener(item -> {
            int id = item.getItemId();
            drawerLayout.closeDrawer(GravityCompat.START);

            if (id == R.id.nav_home) {
                findViewById(R.id.recyclerViewHabits).setVisibility(View.VISIBLE);
                findViewById(R.id.layoutFilters).setVisibility(View.VISIBLE);
                if (findViewById(R.id.scrollViewCategories) != null) {
                    findViewById(R.id.scrollViewCategories).setVisibility(View.VISIBLE);
                } else if (categoryChipsLayout != null && categoryChipsLayout.getParent() instanceof View) {
                    ((View) categoryChipsLayout.getParent()).setVisibility(View.VISIBLE);
                }
                findViewById(R.id.layoutStatistics).setVisibility(View.GONE);
                ((TextView) findViewById(R.id.textTitle)).setText("HabitFlow");

                isShowingArchive = false;
                addBtn.setVisibility(View.VISIBLE);
                navigationView.setCheckedItem(R.id.nav_home);
                updateFilterAndSort();

            } else if (id == R.id.nav_achievements) {
                showAchievementsDialog();

            } else if (id == R.id.nav_archive) {
                findViewById(R.id.layoutStatistics).setVisibility(View.GONE);
                findViewById(R.id.recyclerViewHabits).setVisibility(View.VISIBLE);
                findViewById(R.id.layoutFilters).setVisibility(View.VISIBLE);
                if (findViewById(R.id.scrollViewCategories) != null) {
                    findViewById(R.id.scrollViewCategories).setVisibility(View.VISIBLE);
                } else if (categoryChipsLayout != null && categoryChipsLayout.getParent() instanceof View) {
                    ((View) categoryChipsLayout.getParent()).setVisibility(View.VISIBLE);
                }
                ((TextView) findViewById(R.id.textTitle)).setText("Архив");

                isShowingArchive = true;
                addBtn.setVisibility(View.GONE);
                navigationView.setCheckedItem(R.id.nav_archive);
                updateFilterAndSort();

            } else if (id == R.id.nav_statistics) {
                findViewById(R.id.recyclerViewHabits).setVisibility(View.GONE);
                findViewById(R.id.layoutFilters).setVisibility(View.GONE);
                if (findViewById(R.id.scrollViewCategories) != null) {
                    findViewById(R.id.scrollViewCategories).setVisibility(View.GONE);
                } else if (categoryChipsLayout != null && categoryChipsLayout.getParent() instanceof View) {
                    ((View) categoryChipsLayout.getParent()).setVisibility(View.GONE);
                }

                findViewById(R.id.layoutStatistics).setVisibility(View.VISIBLE);
                ((TextView) findViewById(R.id.textTitle)).setText("Статистика");
                addBtn.setVisibility(View.GONE);
                navigationView.setCheckedItem(R.id.nav_statistics);
                updateCategoryChart();
                showHabitSelectionForStats();

            } else if (id == R.id.nav_share) {
                shareMySuccess();

            } else if (id == R.id.nav_clear_data) {
                new AlertDialog.Builder(MainActivity.this)
                        .setTitle("Очистка")
                        .setMessage("Удалить все данные?")
                        .setPositiveButton("Да", (d, w) -> {
                            AppDatabase db = AppDatabase.getInstance(MainActivity.this);
                            int currentUserId = getSharedPreferences("HabitPrefs", MODE_PRIVATE).getInt("loggedUserId", -1);

                            if (currentUserId != -1) {
                                db.habitDao().deleteHabitsByUserId(currentUserId);
                                db.habitDao().deleteAllNotes();
                            }

                            updateFilterAndSort();
                            updateHeaderProgress();
                            if (findViewById(R.id.layoutStatistics).getVisibility() == View.VISIBLE) {
                                updateCategoryChart();
                            }
                            Toast.makeText(MainActivity.this, "БД успешно очищена!", Toast.LENGTH_SHORT).show();
                        })
                        .setNegativeButton("Нет", null).show();

            } else if (id == R.id.nav_logout) {
                getSharedPreferences("HabitPrefs", MODE_PRIVATE).edit()
                        .remove("loggedUserId")
                        .apply();
                startActivity(new Intent(this, LoginActivity.class));
                finish();
            }

            return true;
        });

        searchInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                currentSearchQuery = s.toString();
                updateFilterAndSort();
            }
            @Override
            public void afterTextChanged(Editable s) {}
        });

        sortNameBtn.setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
            isSortByName = !isSortByName;
            if (isSortByName) isSortByStreak = false;
            updateFilterAndSort();
        });

        sortStreakBtn.setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
            isSortByStreak = !isSortByStreak;
            if (isSortByStreak) isSortByName = false;
            updateFilterAndSort();
        });

        addBtn.setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
            showAddHabitDialog();
        });

        debugTimeBtn.setText("День +" + HabitManager.timeOffsetDays);
        debugTimeBtn.setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
            HabitManager.timeOffsetDays++;
            debugTimeBtn.setText("День +" + HabitManager.timeOffsetDays);
            updateFilterAndSort();
            updateHeaderProgress();

            if (findViewById(R.id.layoutStatistics).getVisibility() == View.VISIBLE) {
                updateCategoryChart();
            }
        });

        debugTimeBtn.setOnLongClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            HabitManager.timeOffsetDays = 0;
            debugTimeBtn.setText("День +0");
            updateFilterAndSort();
            updateHeaderProgress();

            if (findViewById(R.id.layoutStatistics).getVisibility() == View.VISIBLE) {
                updateCategoryChart();
            }
            return true;
        });

        clearBtn.setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
            new AlertDialog.Builder(this)
                    .setTitle("Очистка")
                    .setMessage("Удалить все данные?")
                    .setPositiveButton("Да", (d, w) -> {

                        manager.clear();

                        updateFilterAndSort();
                        updateHeaderProgress();
                        if (findViewById(R.id.layoutStatistics).getVisibility() == View.VISIBLE) {
                            updateCategoryChart();
                        }
                        Toast.makeText(MainActivity.this, "Данные успешно удалены", Toast.LENGTH_SHORT).show();
                    })
                    .setNegativeButton("Нет", null).show();
        });

        navigationView.setCheckedItem(R.id.nav_home);

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            if (androidx.core.content.ContextCompat.checkSelfPermission(this,
                    android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {

                androidx.core.app.ActivityCompat.requestPermissions(this,
                        new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, 101);
            }
        }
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

    public void showOptionsDialog(int habitId, boolean isArchived) {
        String archiveOptionText = isArchived ? "Вернуть из архива" : "В архив";
        CharSequence[] options;

        if (isArchived) {
            options = new CharSequence[]{
                    android.text.Html.fromHtml("<font color='#94A3B8'>Уменьшить (-1)</font>"),
                    android.text.Html.fromHtml("<font color='#94A3B8'>Редактировать</font>"),
                    "Статистика",
                    archiveOptionText,
                    android.text.Html.fromHtml("<font color='#EF4444'>Удалить навсегда</font>")
            };
        } else {
            options = new CharSequence[]{
                    "Уменьшить (-1)",
                    "Редактировать",
                    "Статистика",
                    archiveOptionText,
                    android.text.Html.fromHtml("<font color='#EF4444'>Удалить навсегда</font>")
            };
        }

        new AlertDialog.Builder(this)
                .setTitle("Управление")
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        if (isArchived) showArchiveWarning();
                        else {
                            manager.decrementHabit(habitId);
                            new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(this::saveAndRefresh, 50);
                        }
                    }
                    else if (which == 1) {
                        if (isArchived) showArchiveWarning();
                        else showEditDialog(habitId);
                    }
                    else if (which == 2) showStats(habitId);
                    else if (which == 3) {
                        manager.archiveHabit(habitId, !isArchived);
                        new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(this::saveAndRefresh, 100);
                    }
                    else if (which == 4) {
                        new AlertDialog.Builder(this)
                                .setTitle("Удаление")
                                .setMessage("Удалить привычку и ВСЮ её статистику безвозвратно?")
                                .setPositiveButton("Да", (d, w) -> {
                                    manager.removeHabit(habitId);
                                    new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(this::saveAndRefresh, 100);
                                })
                                .setNegativeButton("Нет", null).show();
                    }
                }).show();
    }

    private void showArchiveWarning() {
        new AlertDialog.Builder(this)
                .setTitle("Внимание")
                .setMessage("Нельзя изменять заархивированную привычку. Сначала верните её из архива.")
                .setPositiveButton("ОК", null).show();
    }

    private void showEditDialog(int habitId) {
        HabitItem foundItem = null;
        for (HabitItem h : manager.getHabits()) {
            if (h.habit.id == habitId) {
                foundItem = h;
                break;
            }
        }
        if (foundItem == null) return;

        final HabitItem item = foundItem;

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Редактирование");

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(45, 20, 45, 20);

        final EditText editName = new EditText(this);
        editName.setText(item.habit.name);
        editName.setHint("Название");
        layout.addView(editName);

        final EditText editTarget = new EditText(this);
        editTarget.setText(String.valueOf(item.habit.targetCount));
        editTarget.setInputType(InputType.TYPE_CLASS_NUMBER);
        editTarget.setHint("Количество повторений в день");
        layout.addView(editTarget);

        final AutoCompleteTextView editCategory = new AutoCompleteTextView(this);
        editCategory.setText(item.habit.category);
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
        editEndDate.setText(item.habit.endDate);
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
        checkNotify.setChecked(item.habit.hasNotification);
        layout.addView(checkNotify);

        final Button buttonTimePicker = new Button(this);
        String currentNotificationTime = (item.habit.notificationTime != null && !item.habit.notificationTime.isEmpty())
                ? item.habit.notificationTime : "12:00";
        buttonTimePicker.setText("Время напоминания: " + currentNotificationTime);

        buttonTimePicker.setVisibility(item.habit.hasNotification ? View.VISIBLE : View.GONE);
        layout.addView(buttonTimePicker);

        final String[] chosenTime = {currentNotificationTime};

        checkNotify.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked) {
                buttonTimePicker.setVisibility(View.VISIBLE);
            } else {
                buttonTimePicker.setVisibility(View.GONE);
            }
        });

        buttonTimePicker.setOnClickListener(v -> {
            int hour = 12;
            int minute = 0;

            if (!chosenTime[0].isEmpty() && chosenTime[0].contains(":")) {
                String[] parts = chosenTime[0].split(":");
                try {
                    hour = Integer.parseInt(parts[0]);
                    minute = Integer.parseInt(parts[1]);
                } catch (NumberFormatException ignored) {}
            }

            new android.app.TimePickerDialog(this, (view, hourOfDay, minuteOfHour) -> {
                chosenTime[0] = String.format(Locale.getDefault(), "%02d:%02d", hourOfDay, minuteOfHour);
                buttonTimePicker.setText("Время напоминания: " + chosenTime[0]);
            }, hour, minute, true).show();
        });

        builder.setView(layout);

        builder.setPositiveButton("Сохранить", (dialog, which) -> {
            String newName = editName.getText().toString().trim();
            String newTargetStr = editTarget.getText().toString().trim();
            String newCategory = editCategory.getText().toString().trim();
            String newEndDate = editEndDate.getText().toString().trim();
            int newTarget = 1;

            if (!newTargetStr.isEmpty()) {
                try {
                    newTarget = Integer.parseInt(newTargetStr);
                } catch (NumberFormatException ignored) {}
            }

            item.habit.name = newName;
            item.habit.targetCount = newTarget;
            item.habit.category = newCategory;
            item.habit.endDate = newEndDate;
            item.habit.hasNotification = checkNotify.isChecked();
            item.habit.notificationTime = item.habit.hasNotification ? chosenTime[0] : "";

            cancelHabitAlarm(habitId);

            if (item.habit.hasNotification) {
                scheduleHabitAlarm(item.habit);
            }

            manager.renameHabit(habitId, newName, newTarget, newCategory, newEndDate);

            new Thread(() -> {
                AppDatabase.getInstance(MainActivity.this).habitDao().updateHabit(item.habit);
            }).start();

            new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(this::saveAndRefresh, 100);
        });

        builder.setNegativeButton("Отмена", null);
        builder.show();
    }

    private void showStats(int habitId) {
        HabitItem item = null;
        for (HabitItem h : manager.getHabits()) {
            if (h.habit.id == habitId) { item = h; break; }
        }
        if (item == null) return;

        ScrollView scrollView = new ScrollView(this);
        LinearLayout listLayout = new LinearLayout(this);
        listLayout.setOrientation(LinearLayout.VERTICAL);
        listLayout.setPadding(0, 16, 0, 16);
        scrollView.addView(listLayout);

        TextView streakHeaderView = new TextView(this);
        streakHeaderView.setText("ТЕКУЩАЯ СЕРИЯ: " + item.getStreak() + " ДН.\nМАКСИМАЛЬНАЯ СЕРИЯ: " + item.getMaxStreak() + " ДН.");
        streakHeaderView.setTextSize(13);
        streakHeaderView.setLineSpacing(4f, 1f);
        streakHeaderView.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        streakHeaderView.setTextColor(Color.parseColor("#1E293B"));
        streakHeaderView.setPadding(45, 16, 45, 12);
        listLayout.addView(streakHeaderView);

        TextView graphHeader = new TextView(this);
        graphHeader.setText("КАРТА АКТИВНОСТИ ЗА 4 НЕДЕЛИ:");
        graphHeader.setTextSize(11);
        graphHeader.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        graphHeader.setTextColor(Color.parseColor("#64748B"));
        graphHeader.setPadding(45, 8, 45, 8);
        listLayout.addView(graphHeader);

        HorizontalScrollView graphScroll = new HorizontalScrollView(this);
        graphScroll.setPadding(45, 0, 45, 16);
        graphScroll.setHorizontalScrollBarEnabled(false);

        android.widget.GridLayout activityGrid = new android.widget.GridLayout(this);
        activityGrid.setRowCount(4);
        activityGrid.setColumnCount(7);
        graphScroll.addView(activityGrid);
        listLayout.addView(graphScroll);

        Map<String, Integer> gridCounts = new java.util.HashMap<>();
        SimpleDateFormat dayFormat = new SimpleDateFormat("dd.MM.yyyy", Locale.getDefault());
        Calendar cal = Calendar.getInstance();
        for (Long time : item.completionDates) {
            cal.setTimeInMillis(time);
            String dayKey = dayFormat.format(cal.getTime());
            gridCounts.put(dayKey, gridCounts.getOrDefault(dayKey, 0) + 1);
        }

        Calendar minCal = Calendar.getInstance();
        if (!item.completionDates.isEmpty()) {
            long minTime = java.util.Collections.min(item.completionDates);
            minCal.setTimeInMillis(minTime);
            minCal.set(Calendar.HOUR_OF_DAY, 0);
            minCal.set(Calendar.MINUTE, 0);
            minCal.set(Calendar.SECOND, 0);
            minCal.set(Calendar.MILLISECOND, 0);
        }

        float density = getResources().getDisplayMetrics().density;
        int sizePx = (int) (16 * density);
        int marginPx = (int) (2 * density);
        int radiusPx = (int) (3 * density);

        for (int i = -27; i <= 0; i++) {
            Calendar tempCal = HabitManager.getMockCalendar();
            tempCal.add(Calendar.DAY_OF_YEAR, i);
            String dayKey = dayFormat.format(tempCal.getTime());
            int count = gridCounts.getOrDefault(dayKey, 0);

            Calendar compareCal = (Calendar) tempCal.clone();
            compareCal.set(Calendar.HOUR_OF_DAY, 0);
            compareCal.set(Calendar.MINUTE, 0);
            compareCal.set(Calendar.SECOND, 0);
            compareCal.set(Calendar.MILLISECOND, 0);
            boolean isBeforeStart = !item.completionDates.isEmpty() && compareCal.before(minCal);

            com.google.android.material.card.MaterialCardView dayCard = new com.google.android.material.card.MaterialCardView(this);
            android.widget.GridLayout.LayoutParams params = new android.widget.GridLayout.LayoutParams();
            params.width = sizePx;
            params.height = sizePx;
            params.setMargins(marginPx, marginPx, marginPx, marginPx);
            dayCard.setLayoutParams(params);
            dayCard.setRadius(radiusPx);
            dayCard.setCardElevation(0f);
            dayCard.setStrokeWidth(0);

            if (count >= item.habit.targetCount) {
                dayCard.setCardBackgroundColor(Color.parseColor("#22C55E"));
            } else {
                if (i == 0 && count == 0) {
                    dayCard.setCardBackgroundColor(Color.parseColor("#F1F5F9"));
                    dayCard.setStrokeColor(Color.parseColor("#3B82F6"));
                    dayCard.setStrokeWidth((int)(1.5f * density));
                } else if (isBeforeStart || item.completionDates.isEmpty()) {
                    dayCard.setCardBackgroundColor(Color.parseColor("#E2E8F0"));
                } else {
                    dayCard.setCardBackgroundColor(Color.parseColor("#EF4444"));
                }
            }

            final String tooltip = dayKey + ": " + count + " из " + item.habit.targetCount;
            dayCard.setOnClickListener(v ->
                    android.widget.Toast.makeText(MainActivity.this, tooltip, android.widget.Toast.LENGTH_SHORT).show()
            );

            activityGrid.addView(dayCard);
        }

        View divider = new View(this);
        LinearLayout.LayoutParams divParams = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 2);
        divParams.setMargins(45, 8, 45, 16);
        divider.setLayoutParams(divParams);
        divider.setBackgroundColor(Color.parseColor("#E2E8F0"));
        listLayout.addView(divider);

        SimpleDateFormat displayFormat = new SimpleDateFormat("dd MMMM (EEEE)", Locale.getDefault());

        Map<String, Integer> dayCounts = new LinkedHashMap<>();
        for (Long time : item.completionDates) {
            cal.setTimeInMillis(time);
            String dayKey = dayFormat.format(cal.getTime());
            dayCounts.put(dayKey, dayCounts.getOrDefault(dayKey, 0) + 1);
        }

        for (int i = -30; i <= 2; i++) {
            Calendar tempCal = HabitManager.getMockCalendar();
            tempCal.add(Calendar.DAY_OF_YEAR, i);
            String dayKey = dayFormat.format(tempCal.getTime());

            String noteCheck = manager.getNoteForDay(item.habit.id, dayKey);
            if (!noteCheck.isEmpty() && !dayCounts.containsKey(dayKey)) {
                dayCounts.put(dayKey, 0);
            }
        }

        if (dayCounts.isEmpty()) {
            TextView emptyText = new TextView(this);
            emptyText.setText("История активности пуста.");
            emptyText.setPadding(45, 30, 45, 30);
            emptyText.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 14);
            emptyText.setTextColor(Color.parseColor("#64748B"));
            listLayout.addView(emptyText);
        } else {
            LayoutInflater inflater = LayoutInflater.from(this);

            List<String> sortedDays = new ArrayList<>(dayCounts.keySet());
            Collections.sort(sortedDays, (d1, d2) -> {
                try {
                    return dayFormat.parse(d2).compareTo(dayFormat.parse(d1));
                } catch (ParseException e) { return 0; }
            });

            for (String dateStr : sortedDays) {
                View itemView = inflater.inflate(R.layout.stats_item, listLayout, false);
                TextView textDate = itemView.findViewById(R.id.textStatsDate);
                TextView textProgress = itemView.findViewById(R.id.textStatsProgress);
                MaterialCardView cardStatus = itemView.findViewById(R.id.cardStatsStatus);
                TextView textStatusLabel = itemView.findViewById(R.id.textStatsStatusLabel);

                int count = dayCounts.get(dateStr);

                try {
                    Date date = dayFormat.parse(dateStr);
                    if (date != null) textDate.setText(displayFormat.format(date));
                } catch (ParseException e) { textDate.setText(dateStr); }

                textProgress.setText(count + " из " + item.habit.targetCount);

                if (count >= item.habit.targetCount) {
                    cardStatus.setCardBackgroundColor(Color.parseColor("#DCFCE7"));
                    textStatusLabel.setText("ВЫПОЛНЕНО");
                    textStatusLabel.setTextColor(Color.parseColor("#15803D"));
                } else {
                    cardStatus.setCardBackgroundColor(Color.parseColor("#FEE2E2"));
                    textStatusLabel.setText("НЕ В НОРМЕ");
                    textStatusLabel.setTextColor(Color.parseColor("#B91C1C"));
                }

                String dayNote = manager.getNoteForDay(item.habit.id, dateStr);
                if (!dayNote.isEmpty()) {
                    TextView textNoteView = new TextView(this);
                    textNoteView.setText("ЗАМЕТКА: " + dayNote);
                    textNoteView.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 12);
                    textNoteView.setTextColor(Color.parseColor("#475569"));
                    textNoteView.setTypeface(android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.NORMAL));
                    textNoteView.setPadding(45, 0, 45, 24);

                    listLayout.addView(itemView);
                    listLayout.addView(textNoteView);
                } else {
                    listLayout.addView(itemView);
                }
            }
        }

        new AlertDialog.Builder(this)
                .setTitle("Статистика: " + item.habit.name.toUpperCase())
                .setView(scrollView)
                .setPositiveButton("Закрыть", null).show();
    }

    private void showAchievementsDialog() {
        List<Achievement> achievements = new ArrayList<>();
        int maxStreak = 0;
        int totalCompletions = 0;
        int studyCategoryCompletions = 0;

        for (HabitItem item : manager.getHabits()) {
            int streak = item.getStreak();
            if (streak > maxStreak) maxStreak = streak;

            totalCompletions += item.completionDates.size();

            if (item.habit.category != null && item.habit.category.equalsIgnoreCase("Учеба")) {
                studyCategoryCompletions += item.completionDates.size();
            }
        }

        achievements.add(new Achievement("Первые шаги", "Выполнить любое действие 5 раз", totalCompletions, 5));
        achievements.add(new Achievement("Опытный боец", "Выполнить любые действия 50 раз", totalCompletions, 50));
        achievements.add(new Achievement("Дисциплина", "Удерживать серию выполнения в 3 дня", maxStreak, 3));
        achievements.add(new Achievement("Железная воля", "Удерживать серию выполнения в 7 дней", maxStreak, 7));
        achievements.add(new Achievement("Гранит науки", "Выполнить привычки из категории 'Учеба' 15 раз", studyCategoryCompletions, 15));

        ScrollView scrollView = new ScrollView(this);
        LinearLayout rootLayout = new LinearLayout(this);
        rootLayout.setOrientation(LinearLayout.VERTICAL);
        rootLayout.setPadding(30, 20, 30, 20);
        scrollView.addView(rootLayout);

        for (Achievement ach : achievements) {
            MaterialCardView card = new MaterialCardView(this);
            LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            cardParams.setMargins(0, 0, 0, 16);
            card.setLayoutParams(cardParams);
            card.setRadius(16f);
            card.setStrokeWidth(2);

            LinearLayout mainRow = new LinearLayout(this);
            mainRow.setOrientation(LinearLayout.HORIZONTAL);
            mainRow.setGravity(android.view.Gravity.CENTER_VERTICAL);
            mainRow.setPadding(24, 20, 24, 20);

            ImageView starIcon = new ImageView(this);
            int iconSize = (int) (32 * getResources().getDisplayMetrics().density);
            LinearLayout.LayoutParams iconParams = new LinearLayout.LayoutParams(iconSize, iconSize);
            iconParams.setMargins(0, 0, 24, 0);
            starIcon.setLayoutParams(iconParams);

            LinearLayout textLayout = new LinearLayout(this);
            textLayout.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams textParams = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            textLayout.setLayoutParams(textParams);

            TextView titleTxt = new TextView(this);
            titleTxt.setText(ach.title.toUpperCase());
            titleTxt.setTextSize(14);
            titleTxt.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);

            TextView descTxt = new TextView(this);
            descTxt.setText(ach.desc);
            descTxt.setTextSize(11);
            descTxt.setPadding(0, 4, 0, 12);
            descTxt.setTextColor(Color.parseColor("#64748B"));

            LinearProgressIndicator progressIndicator = new LinearProgressIndicator(this);
            progressIndicator.setMax(ach.maxTarget);
            progressIndicator.setProgress(ach.currentProgress);

            TextView progressTxt = new TextView(this);
            progressTxt.setText("Прогресс: " + ach.currentProgress + " / " + ach.maxTarget);
            progressTxt.setTextSize(10);
            progressTxt.setPadding(0, 6, 0, 0);

            if (ach.currentProgress >= ach.maxTarget) {
                starIcon.setImageResource(R.drawable.ic_star);

                card.setCardBackgroundColor(Color.parseColor("#DCFCE7"));
                card.setStrokeColor(Color.parseColor("#22C55E"));
                titleTxt.setTextColor(Color.parseColor("#15803D"));
                progressIndicator.setIndicatorColor(Color.parseColor("#22C55E"));
                progressTxt.setTextColor(Color.parseColor("#166534"));
                progressTxt.setText("ДОСТИГНУТО!");
            } else {
                starIcon.setImageResource(R.drawable.ic_star_border);

                card.setCardBackgroundColor(Color.parseColor("#F8FAFC"));
                card.setStrokeColor(Color.parseColor("#E2E8F0"));
                titleTxt.setTextColor(Color.parseColor("#1E293B"));
                progressIndicator.setIndicatorColor(Color.parseColor("#3B82F6"));
                progressTxt.setTextColor(Color.parseColor("#64748B"));
            }

            textLayout.addView(titleTxt);
            textLayout.addView(descTxt);
            textLayout.addView(progressIndicator);
            textLayout.addView(progressTxt);

            mainRow.addView(starIcon);
            mainRow.addView(textLayout);

            card.addView(mainRow);
            rootLayout.addView(card);
        }

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("НАГРАДЫ И ДОСТИЖЕНИЯ")
                .setView(scrollView)
                .setPositiveButton("Отлично", null)
                .create();

        dialog.setOnDismissListener(d -> {
            if (!isShowingArchive) {
                navigationView.setCheckedItem(R.id.nav_home);
            }
        });

        dialog.show();
    }

    private void showHabitSelectionForStats() {
        LinearLayout githubContainer = findViewById(R.id.layoutGitHubGridContainer);
        if (githubContainer == null) return;

        List<HabitItem> activeHabits = new ArrayList<>();
        List<String> habitNames = new ArrayList<>();

        if (manager != null && manager.getHabits() != null) {
            for (HabitItem item : manager.getHabits()) {
                if (item.habit != null && !item.habit.isArchived) {
                    activeHabits.add(item);
                    habitNames.add(item.habit.name);
                }
            }
        }

        if (activeHabits.isEmpty()) {
            githubContainer.removeAllViews();
            TextView tvEmpty = new TextView(this);
            tvEmpty.setText("Нет активных привычек для отображения календаря");
            tvEmpty.setTextColor(Color.parseColor("#94A3B8"));
            githubContainer.addView(tvEmpty);
            return;
        }

        githubContainer.removeAllViews();

        TextView label = new TextView(this);
        label.setText("Выберите привычку для просмотра календаря:");
        label.setTextColor(Color.parseColor("#475569"));
        label.setTextSize(14f);
        label.setPadding(0, 0, 0, 8);
        githubContainer.addView(label);

        Spinner spinner = new Spinner(this);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, habitNames);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
        spinner.setPadding(0, 0, 0, 16);
        githubContainer.addView(spinner);

        LinearLayout gridHolder = new LinearLayout(this);
        gridHolder.setOrientation(LinearLayout.VERTICAL);
        githubContainer.addView(gridHolder);

        spinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                HabitItem selectedItem = activeHabits.get(position);

                gridHolder.removeAllViews();

                TextView streakHeaderView = new TextView(MainActivity.this);
                streakHeaderView.setText("ТЕКУЩАЯ СЕРИЯ: " + selectedItem.getStreak() + " ДН.\nМАКСИМАЛЬНАЯ СЕРИЯ: " + selectedItem.getMaxStreak() + " ДН.");
                streakHeaderView.setTextSize(13);
                streakHeaderView.setLineSpacing(4f, 1f);
                streakHeaderView.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
                streakHeaderView.setTextColor(Color.parseColor("#1E293B"));
                streakHeaderView.setPadding(0, 16, 0, 12);
                gridHolder.addView(streakHeaderView);

                TextView graphHeader = new TextView(MainActivity.this);
                graphHeader.setText("КАРТА АКТИВНОСТИ ЗА 4 НЕДЕЛИ:");
                graphHeader.setTextSize(11);
                graphHeader.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
                graphHeader.setTextColor(Color.parseColor("#64748B"));
                graphHeader.setPadding(0, 8, 0, 8);
                gridHolder.addView(graphHeader);

                View githubGridView = createGitHubStyleGridView(selectedItem);
                if (githubGridView != null) {
                    gridHolder.addView(githubGridView);
                }

                View divider = new View(MainActivity.this);
                LinearLayout.LayoutParams divParams = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 2);
                divParams.setMargins(0, 24, 0, 16);
                divider.setLayoutParams(divParams);
                divider.setBackgroundColor(Color.parseColor("#E2E8F0"));
                gridHolder.addView(divider);

                SimpleDateFormat dayFormat = new SimpleDateFormat("dd.MM.yyyy", Locale.getDefault());
                SimpleDateFormat displayFormat = new SimpleDateFormat("dd MMMM (EEEE)", Locale.getDefault());
                Calendar cal = Calendar.getInstance();

                Map<String, Integer> dayCounts = new LinkedHashMap<>();
                for (Long time : selectedItem.completionDates) {
                    cal.setTimeInMillis(time);
                    String dayKey = dayFormat.format(cal.getTime());
                    dayCounts.put(dayKey, dayCounts.getOrDefault(dayKey, 0) + 1);
                }

                for (int i = -30; i <= 2; i++) {
                    Calendar tempCal = HabitManager.getMockCalendar();
                    tempCal.add(Calendar.DAY_OF_YEAR, i);
                    String dayKey = dayFormat.format(tempCal.getTime());

                    String noteCheck = manager.getNoteForDay(selectedItem.habit.id, dayKey);
                    if (!noteCheck.isEmpty() && !dayCounts.containsKey(dayKey)) {
                        dayCounts.put(dayKey, 0);
                    }
                }

                if (dayCounts.isEmpty()) {
                    TextView emptyText = new TextView(MainActivity.this);
                    emptyText.setText("История активности пуста.");
                    emptyText.setPadding(0, 30, 0, 30);
                    emptyText.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 14);
                    emptyText.setTextColor(Color.parseColor("#64748B"));
                    gridHolder.addView(emptyText);
                } else {
                    LayoutInflater inflater = LayoutInflater.from(MainActivity.this);

                    List<String> sortedDays = new ArrayList<>(dayCounts.keySet());
                    Collections.sort(sortedDays, (d1, d2) -> {
                        try {
                            return dayFormat.parse(d2).compareTo(dayFormat.parse(d1));
                        } catch (java.text.ParseException e) { return 0; }
                    });

                    for (String dateStr : sortedDays) {
                        View itemView = inflater.inflate(R.layout.stats_item, gridHolder, false);
                        TextView textDate = itemView.findViewById(R.id.textStatsDate);
                        TextView textProgress = itemView.findViewById(R.id.textStatsProgress);
                        com.google.android.material.card.MaterialCardView cardStatus = itemView.findViewById(R.id.cardStatsStatus);
                        TextView textStatusLabel = itemView.findViewById(R.id.textStatsStatusLabel);

                        int count = dayCounts.get(dateStr);

                        try {
                            java.util.Date date = dayFormat.parse(dateStr);
                            if (date != null) textDate.setText(displayFormat.format(date));
                        } catch (java.text.ParseException e) {
                            textDate.setText(dateStr);
                        }

                        textProgress.setText(count + " из " + selectedItem.habit.targetCount);

                        if (count >= selectedItem.habit.targetCount) {
                            cardStatus.setCardBackgroundColor(Color.parseColor("#DCFCE7"));
                            textStatusLabel.setText("ВЫПОЛНЕНО");
                            textStatusLabel.setTextColor(Color.parseColor("#15803D"));
                        } else {
                            cardStatus.setCardBackgroundColor(Color.parseColor("#FEE2E2"));
                            textStatusLabel.setText("НЕ В НОРМЕ");
                            textStatusLabel.setTextColor(Color.parseColor("#B91C1C"));
                        }

                        gridHolder.addView(itemView);

                        String dayNote = manager.getNoteForDay(selectedItem.habit.id, dateStr);
                        if (!dayNote.isEmpty()) {
                            TextView textNoteView = new TextView(MainActivity.this);
                            textNoteView.setText("ЗАМЕТКА: " + dayNote);
                            textNoteView.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 12);
                            textNoteView.setTextColor(Color.parseColor("#475569"));
                            textNoteView.setTypeface(android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.NORMAL));
                            textNoteView.setPadding(0, 0, 0, 24);
                            gridHolder.addView(textNoteView);
                        }
                    }
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });
    }

    private View createGitHubStyleGridView(HabitItem item) {
        HorizontalScrollView scrollView = new HorizontalScrollView(this);
        scrollView.setScrollBarStyle(View.SCROLLBARS_INSIDE_OVERLAY);
        scrollView.setPadding(0, 8, 0, 16);

        LinearLayout gridLayout = new LinearLayout(this);
        gridLayout.setOrientation(LinearLayout.VERTICAL);
        gridLayout.setPadding(8, 8, 8, 8);

        int totalDaysToDisplay = 63;
        int daysInWeek = 7;
        int totalWeeks = totalDaysToDisplay / daysInWeek;

        Map<String, Integer> gridCounts = new java.util.HashMap<>();
        SimpleDateFormat dayFormat = new SimpleDateFormat("dd.MM.yyyy", Locale.getDefault());
        Calendar cal = Calendar.getInstance();
        for (Long time : item.completionDates) {
            cal.setTimeInMillis(time);
            String dayKey = dayFormat.format(cal.getTime());
            gridCounts.put(dayKey, gridCounts.getOrDefault(dayKey, 0) + 1);
        }

        Calendar minCal = Calendar.getInstance();
        if (!item.completionDates.isEmpty()) {
            long minTime = java.util.Collections.min(item.completionDates);
            minCal.setTimeInMillis(minTime);
            minCal.set(Calendar.HOUR_OF_DAY, 0);
            minCal.set(Calendar.MINUTE, 0);
            minCal.set(Calendar.SECOND, 0);
            minCal.set(Calendar.MILLISECOND, 0);
        }

        Calendar gridCal = HabitManager.getMockCalendar();
        Calendar mockToday = HabitManager.getMockCalendar();
        gridCal.add(Calendar.DAY_OF_YEAR, -totalDaysToDisplay + 1);

        float density = getResources().getDisplayMetrics().density;

        for (int w = 0; w < totalWeeks; w++) {
            LinearLayout weekRow = new LinearLayout(this);
            weekRow.setOrientation(LinearLayout.HORIZONTAL);
            weekRow.setPadding(0, 4, 0, 4);

            for (int d = 0; d < daysInWeek; d++) {
                String dayKey = dayFormat.format(gridCal.getTime());
                int count = gridCounts.getOrDefault(dayKey, 0);

                boolean isToday = dayKey.equals(dayFormat.format(mockToday.getTime()));

                Calendar compareCal = (Calendar) gridCal.clone();
                compareCal.set(Calendar.HOUR_OF_DAY, 0);
                compareCal.set(Calendar.MINUTE, 0);
                compareCal.set(Calendar.SECOND, 0);
                compareCal.set(Calendar.MILLISECOND, 0);
                boolean isBeforeStart = !item.completionDates.isEmpty() && compareCal.before(minCal);

                View daySquare = new View(this);
                int squareSize = (int) (18 * density);
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(squareSize, squareSize);
                params.setMargins(4, 0, 4, 0);
                daySquare.setLayoutParams(params);

                if (count >= item.habit.targetCount) {
                    daySquare.setBackgroundColor(Color.parseColor("#22C55E"));
                } else {
                    if (isToday && count == 0) {
                        daySquare.setBackgroundColor(Color.parseColor("#E2E8F0"));
                    } else if (isBeforeStart || item.completionDates.isEmpty()) {
                        daySquare.setBackgroundColor(Color.parseColor("#E2E8F0"));
                    } else {
                        daySquare.setBackgroundColor(Color.parseColor("#EF4444"));
                    }
                }

                final String tooltipText = dayKey + ": выполнено " + count + "/" + item.habit.targetCount;
                daySquare.setOnClickListener(v ->
                        Toast.makeText(MainActivity.this, tooltipText, Toast.LENGTH_SHORT).show()
                );

                weekRow.addView(daySquare);
                gridCal.add(Calendar.DAY_OF_YEAR, 1);
            }
            gridLayout.addView(weekRow);
        }

        scrollView.addView(gridLayout);
        return scrollView;
    }

    private void updateCategoryChart() {
        CategoryPieChartView pieChart = findViewById(R.id.categoryPieChart);
        LinearLayout layoutLegend = findViewById(R.id.layoutChartLegend);

        if (pieChart == null || layoutLegend == null) return;

        layoutLegend.removeAllViews();

        Map<String, Integer> categoryMap = new HashMap<>();

        if (manager != null && manager.getHabits() != null) {
            for (HabitItem item : manager.getHabits()) {
                if (item.habit != null && !item.habit.isArchived) {
                    String category = item.habit.category;
                    if (category == null || category.trim().isEmpty()) {
                        category = "Общее";
                    }

                    int count = categoryMap.containsKey(category) ? categoryMap.get(category) : 0;
                    categoryMap.put(category, count + 1);
                }
            }
        }

        pieChart.setData(categoryMap);

        final String[] hexColors = {"#3B82F6", "#10B981", "#F59E0B", "#EC4899", "#8B5CF6", "#06B6D4"};
        int colorIndex = 0;

        for (Map.Entry<String, Integer> entry : categoryMap.entrySet()) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(android.view.Gravity.CENTER_VERTICAL);
            row.setPadding(0, 4, 0, 4);

            View colorMarker = new View(this);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(24, 24);
            params.setMargins(0, 0, 16, 0);
            colorMarker.setLayoutParams(params);
            colorMarker.setBackgroundColor(Color.parseColor(hexColors[colorIndex % hexColors.length]));
            row.addView(colorMarker);

            TextView textLegend = new TextView(this);
            textLegend.setText(entry.getKey() + ": " + entry.getValue());
            textLegend.setTextColor(Color.parseColor("#475569"));
            textLegend.setTextSize(14f);
            row.addView(textLegend);

            layoutLegend.addView(row);
            colorIndex++;
        }
    }

    private void updateHeaderProgress() {
        View headerView = navigationView.getHeaderView(0);
        TextView progressText = headerView.findViewById(R.id.headerProgressText);
        ProgressBar progressBar = headerView.findViewById(R.id.headerProgressBar);

        List<HabitItem> allHabits = manager.getHabits();
        if (allHabits.isEmpty()) {
            progressText.setText("Нет активных привычек");
            progressBar.setProgress(0);
            return;
        }

        int completed = 0;
        for (HabitItem item : allHabits) {
            if (item.isCompletedToday()) {
                completed++;
            }
        }

        int percent = (int) (((float) completed / allHabits.size()) * 100);
        progressText.setText(completed + " из " + allHabits.size() + " выполнено (" + percent + "%)");
        progressBar.setProgress(percent);
    }

    private void shareMySuccess() {
        List<HabitItem> habits = manager.getHabits();
        if (habits.isEmpty()) {
            Toast.makeText(this, "Сначала добавьте хотя бы одну привычку!", Toast.LENGTH_SHORT).show();
            return;
        }

        HabitItem item = habits.get(0);
        int streak = item.getStreak();

        String messageText = "Мой успех в приложении HabitFlow!\n" +
                "Я удерживаю серию выполнения уже " + streak + " дн. в привычке \"" + item.habit.name.toUpperCase() + "\".\n" +
                "Дисциплина решает! Присоединяйся к трекингу привычек.";

        Intent sendIntent = new Intent();
        sendIntent.setAction(Intent.ACTION_SEND);
        sendIntent.putExtra(Intent.EXTRA_TEXT, messageText);
        sendIntent.setType("text/plain");

        Intent shareIntent = Intent.createChooser(sendIntent, "Поделиться успехом через");
        startActivity(shareIntent);
    }

    private void scheduleDailyNotification() {
        Intent intent = new Intent(this, AlarmReceiver.class);
        PendingIntent pi = PendingIntent.getBroadcast(
                this, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        AlarmManager am = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.HOUR_OF_DAY, 20);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);

        if (calendar.getTimeInMillis() < System.currentTimeMillis()) {
            calendar.add(Calendar.DAY_OF_YEAR, 1);
        }
        if (am != null) {
            am.setRepeating(AlarmManager.RTC_WAKEUP, calendar.getTimeInMillis(), AlarmManager.INTERVAL_DAY, pi);
        }
    }

    private void scheduleHabitAlarm(Habit habit) {
        if (!habit.hasNotification || habit.notificationTime == null || habit.notificationTime.isEmpty()) return;

        String[] timeParts = habit.notificationTime.split(":");
        int hour = Integer.parseInt(timeParts[0]);
        int minute = Integer.parseInt(timeParts[1]);

        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.HOUR_OF_DAY, hour);
        calendar.set(Calendar.MINUTE, minute);
        calendar.set(Calendar.SECOND, 0);

        if (calendar.getTimeInMillis() <= System.currentTimeMillis()) {
            calendar.add(Calendar.DAY_OF_YEAR, 1);
        }

        AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
        Intent intent = new Intent(this, AlarmReceiver.class);
        intent.putExtra("HABIT_ID", habit.id);
        intent.putExtra("HABIT_NAME", habit.name);

        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                this,
                habit.id,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        if (alarmManager != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, calendar.getTimeInMillis(), pendingIntent);
            } else {
                alarmManager.setExact(AlarmManager.RTC_WAKEUP, calendar.getTimeInMillis(), pendingIntent);
            }
        }
    }

    private void cancelHabitAlarm(int habitId) {
        AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
        Intent intent = new Intent(this, AlarmReceiver.class);

        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                this,
                habitId,
                intent,
                PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE
        );

        if (alarmManager != null && pendingIntent != null) {
            alarmManager.cancel(pendingIntent);
            pendingIntent.cancel();
        }
    }

    private List<String> getExistingCategories() {
        List<String> categories = new ArrayList<>();
        if (manager != null && manager.getHabits() != null) {
            for (HabitItem item : manager.getHabits()) {
                if (item.habit != null && item.habit.category != null) {
                    String cat = item.habit.category.trim();
                    if (!cat.isEmpty() && !categories.contains(cat)) {
                        categories.add(cat);
                    }
                }
            }
        }
        if (categories.isEmpty()) {
            categories.add("Спорт");
            categories.add("Учеба");
            categories.add("Здоровье");
            categories.add("Общее");
        }
        return categories;
    }

    private List<String> getExistingCategories() {
        List<String> categories = new ArrayList<>();
        if (manager != null && manager.getHabits() != null) {
            for (HabitItem item : manager.getHabits()) {
                if (item.habit != null && item.habit.category != null) {
                    String cat = item.habit.category.trim();
                    if (!cat.isEmpty() && !categories.contains(cat)) {
                        categories.add(cat);
                    }
                }
            }
        }
        if (categories.isEmpty()) {
            categories.add("Спорт");
            categories.add("Учеба");
            categories.add("Здоровье");
            categories.add("Общее");
        }
        return categories;
    }

    public void logout() {
        getSharedPreferences("HabitPrefs", MODE_PRIVATE).edit().clear().apply();
        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private static class Achievement {
        String title;
        String desc;
        int currentProgress;
        int maxTarget;

        Achievement(String title, String desc, int currentProgress, int maxTarget) {
            this.title = title;
            this.desc = desc;
            this.currentProgress = currentProgress;
            this.maxTarget = maxTarget;
        }
    }


    public void saveAndRefresh() {
        updateFilterAndSort();
    }
}