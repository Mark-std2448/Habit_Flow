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
    }

    public void saveAndRefresh() {
        // Заглушка
    }
}