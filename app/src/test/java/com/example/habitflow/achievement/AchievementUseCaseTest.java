package com.example.habitflow.achievement;

import org.junit.Test;
import static org.junit.Assert.*;
import data.Habit;
import logic.HabitItem;
import java.util.ArrayList;
import java.util.List;

public class AchievementUseCaseTest {

    @Test
    public void shouldUnlockMilestoneWhenStreakReachesSevenDays() {
        Habit habit = new Habit(1, "Бег", 1, "Спорт", "2026-12-31");
        List<Long> history = new ArrayList<>();
        long now = System.currentTimeMillis();
        long oneDayMs = 86400000L;

        for (int i = 0; i < 7; i++) {
            history.add(now - (i * oneDayMs));
        }

        HabitItem item = new HabitItem(habit, history);

        assertEquals(7, item.getMaxStreak());
        assertTrue(item.getMaxStreak() >= 7);
    }
}