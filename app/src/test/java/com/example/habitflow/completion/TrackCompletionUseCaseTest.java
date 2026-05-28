package com.example.habitflow.completion;

import org.junit.Test;
import static org.junit.Assert.*;
import data.Habit;
import logic.HabitItem;
import java.util.ArrayList;
import java.util.List;

public class TrackCompletionUseCaseTest {

    @Test
    public void shouldReturnZeroStreakWhenNoCompletionsRegistered() {
        Habit habit = new Habit(1, "Спорт", 1, "Спорт", "2026-12-31");
        List<Long> emptyHistory = new ArrayList<>();

        HabitItem item = new HabitItem(habit, emptyHistory);

        assertEquals(0, item.getStreak());
        assertEquals(0, item.getMaxStreak());
        assertFalse(item.isCompletedToday());
    }

    @Test
    public void shouldCalculateActiveStreakWhenDaysAreConsecutive() {
        Habit habit = new Habit(1, "Английский", 1, "Учеба", "2026-12-31");
        List<Long> history = new ArrayList<>();
        long now = System.currentTimeMillis();
        long oneDayMs = 86400000L;

        history.add(now);
        history.add(now - oneDayMs);
        history.add(now - (2 * oneDayMs));

        HabitItem item = new HabitItem(habit, history);

        assertTrue(item.getStreak() > 0);
        assertTrue(item.getMaxStreak() >= item.getStreak());
    }

    @Test
    public void shouldBreakStreakWhenDayIsSkipped() {
        Habit habit = new Habit(1, "Код", 1, "Work", "2026-12-31");
        List<Long> history = new ArrayList<>();
        long now = System.currentTimeMillis();
        long oneDayMs = 86400000L;

        history.add(now);
        history.add(now - (3 * oneDayMs));

        HabitItem item = new HabitItem(habit, history);

        assertEquals(1, item.getMaxStreak());
    }

    @Test
    public void shouldNotMarkHabitAsCompletedWhenClicksAreLessThanTarget() {
        Habit habit = new Habit(1, "Выпить воду", 3, "Здоровье", "2026-12-31");
        List<Long> history = new ArrayList<>();
        long now = System.currentTimeMillis();

        history.add(now);
        history.add(now + 1000);

        HabitItem item = new HabitItem(habit, history);

        assertFalse(item.isCompletedToday());
    }

    @Test
    public void shouldMarkHabitAsCompletedWhenClicksMeetTargetCount() {
        Habit habit = new Habit(1, "Выпить воду", 3, "Здоровье", "2026-12-31");
        List<Long> history = new ArrayList<>();
        long now = System.currentTimeMillis();

        history.add(now);
        history.add(now + 1000);
        history.add(now + 2000);

        HabitItem item = new HabitItem(habit, history);

        assertTrue(item.isCompletedToday());
    }

    @Test
    public void shouldNotIncreaseStreakIfUserClicksMultipleTimesSameDay() {
        Habit habit = new Habit(1, "Чтение", 1, "Развитие", "2026-12-31");
        List<Long> history = new ArrayList<>();
        long now = System.currentTimeMillis();

        history.add(now);
        history.add(now + 1000);
        history.add(now + 2000);
        history.add(now + 3000);
        history.add(now + 4000);

        HabitItem item = new HabitItem(habit, history);

        assertEquals(1, item.getStreak());
    }

    @Test
    public void shouldIgnoreTimePartWhenComparingTimestampsOnSameDay() {
        Habit habit = new Habit(1, "Медитация", 1, "Духовное", "2026-12-31");
        List<Long> history = new ArrayList<>();

        java.util.Calendar cal = java.util.Calendar.getInstance();

        cal.set(java.util.Calendar.HOUR_OF_DAY, 2);
        long morningClick = cal.getTimeInMillis();

        cal.set(java.util.Calendar.HOUR_OF_DAY, 22);
        long eveningClick = cal.getTimeInMillis();

        history.add(morningClick);
        history.add(eveningClick);

        HabitItem item = new HabitItem(habit, history);

        assertEquals(1, item.getStreak());
    }

    @Test
    public void shouldMaintainStreakWhenYearChanges() {
        Habit habit = new Habit(1, "Почитать", 1, "Саморазвитие", "2026-12-31");
        List<Long> history = new ArrayList<>();

        java.util.Calendar cal = java.util.Calendar.getInstance();

        cal.set(java.util.Calendar.YEAR, 2026);
        cal.set(java.util.Calendar.MONTH, java.util.Calendar.JANUARY);
        cal.set(java.util.Calendar.DAY_OF_MONTH, 1);
        cal.set(java.util.Calendar.HOUR_OF_DAY, 12);
        cal.set(java.util.Calendar.MINUTE, 0);
        cal.set(java.util.Calendar.SECOND, 0);
        cal.set(java.util.Calendar.MILLISECOND, 0);
        long janFirst = cal.getTimeInMillis();

        cal.set(java.util.Calendar.YEAR, 2025);
        cal.set(java.util.Calendar.MONTH, java.util.Calendar.DECEMBER);
        cal.set(java.util.Calendar.DAY_OF_MONTH, 31);
        long decThirtyFirst = cal.getTimeInMillis();

        history.add(janFirst);
        history.add(decThirtyFirst);

        HabitItem item = new HabitItem(habit, history);

        assertEquals(2, item.getMaxStreak());
    }
}