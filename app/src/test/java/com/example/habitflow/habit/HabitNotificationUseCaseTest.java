package com.example.habitflow.habit;

import org.junit.Test;
import static org.junit.Assert.*;
import data.Habit;

public class HabitNotificationUseCaseTest {

    @Test
    public void shouldDisableNotificationByDefaulOnCreation() {
        Habit habit = new Habit(1, "Сон", 1, "Здоровье", "2026-12-31");

        assertFalse(habit.hasNotification);
        assertEquals("", habit.notificationTime);
    }

    @Test
    public void shouldAllowSettingValidNotificationTime() {
        Habit habit = new Habit(1, "Зарядка", 1, "Спорт", "2026-12-31");

        habit.hasNotification = true;
        habit.notificationTime = "08:30";

        assertTrue(habit.hasNotification);
        assertEquals("08:30", habit.notificationTime);
    }
}