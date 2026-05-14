package ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.habitflow.R;
import com.google.android.material.navigation.NavigationView;

import java.util.ArrayList;
import java.util.List;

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
    public void saveAndRefresh() {
        // Заглушка
    }
}