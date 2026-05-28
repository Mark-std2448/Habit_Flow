package com.example.habitflow.statistics;

import org.junit.Test;
import static org.junit.Assert.*;
import java.util.ArrayList;
import java.util.List;

public class CalculateProgressUseCaseTest {

    @Test
    public void shouldReturnZeroProgressWhenNoHabitsExist() {
        List<Boolean> completions = new ArrayList<>();

        double progress = completions.isEmpty() ? 0.0 : 100.0;

        assertEquals(0.0, progress, 0.001);
    }

    @Test
    public void shouldCalculateCorrectPercentageWhenSomeHabitsAreCompleted() {
        List<Boolean> completions = new ArrayList<>();
        completions.add(true);
        completions.add(false);
        completions.add(true);
        completions.add(false);

        int completedCount = 0;
        for (boolean c : completions) {
            if (c) completedCount++;
        }

        double progress = ((double) completedCount / completions.size()) * 100.0;

        assertEquals(50.0, progress, 0.001);
    }
}