package com.example.habitflow.habit;

import org.junit.Test;
import static org.junit.Assert.*;
import data.Habit;

public class HabitExpiryUseCaseTest {

    @Test
    public void shouldRetainValidEndDateWhenHabitIsCreated() {
        String expectedDate = "2026-06-15";
        Habit habit = new Habit(1, "Сдать курсовую", 1, "Вуз", expectedDate);

        assertEquals(expectedDate, habit.endDate);
        assertFalse(habit.endDate.isEmpty());
    }
}