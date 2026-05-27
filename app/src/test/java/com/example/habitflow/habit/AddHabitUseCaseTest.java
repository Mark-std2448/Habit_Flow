package com.example.habitflow.habit;

import org.junit.Test;
import static org.junit.Assert.*;
import data.Habit;

public class AddHabitUseCaseTest {

    @Test
    public void shouldAddHabitSuccessfullyWhenDataIsValid() {
        Habit habit = new Habit(1, "Пить воду", 3, "Здоровье", "2026-12-31");

        assertEquals("Пить воду", habit.name);
        assertEquals(3, habit.targetCount);
        assertEquals("Здоровье", habit.category);
        assertFalse(habit.isArchived);
    }

    @Test
    public void shouldNormalizeCategoryWhenEmptyOrSpaces() {
        Habit habitWithEmptyCat = new Habit(1, "Бег", 1, "", "2026-12-31");
        Habit habitWithSpacesCat = new Habit(1, "Медитация", 1, "   ", "2026-12-31");

        assertEquals("Общее", habitWithEmptyCat.category);
        assertEquals("Общее", habitWithSpacesCat.category);
    }

    @Test
    public void shouldSetDefaultTargetCountWhenZeroOrNegative() {
        Habit habitWithZero = new Habit(1, "Чтение", 0, "Развитие", "2026-12-31");
        Habit habitWithNegative = new Habit(1, "Программирование", -5, "IT", "2026-12-31");

        assertEquals(1, habitWithZero.targetCount);
        assertEquals(1, habitWithNegative.targetCount);
    }
}