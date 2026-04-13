package logic;

import data.Habit;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.HashMap;
import java.util.Set;

public class HabitItem {
    public Habit habit;
    public List<Long> completionDates;

    public HabitItem(Habit habit, List<Long> completionDates) {
        this.habit = habit;
        this.completionDates = completionDates != null ? completionDates : new ArrayList<>();
    }

    public int getCountForDay(Calendar day) {
        int count = 0;
        Calendar compDate = Calendar.getInstance();
        for (Long time : completionDates) {
            compDate.setTimeInMillis(time);
            if (compDate.get(Calendar.YEAR) == day.get(Calendar.YEAR) &&
                    compDate.get(Calendar.DAY_OF_YEAR) == day.get(Calendar.DAY_OF_YEAR)) {
                count++;
            }
        }
        return count;
    }

    public int getTodayCount() {
        return getCountForDay(HabitManager.getMockCalendar());
    }

    public boolean isCompletedToday() {
        return getTodayCount() >= habit.targetCount;
    }

    public int getStreak() {
        int streak = 0;
        Calendar checkDay = HabitManager.getMockCalendar();

        boolean completedToday = getCountForDay(checkDay) >= habit.targetCount;
        checkDay.add(Calendar.DAY_OF_YEAR, -1);
        boolean completedYesterday = getCountForDay(checkDay) >= habit.targetCount;

        if (!completedToday && !completedYesterday) return 0;
        streak = !completedToday ? 0 : 1;

        while (true) {
            if (getCountForDay(checkDay) >= habit.targetCount) {
                streak++;
                checkDay.add(Calendar.DAY_OF_YEAR, -1);
            } else {
                break;
            }
        }
        return streak;
    }

    public int getMaxStreak() {
        if (completionDates.isEmpty()) return 0;

        Set<String> successfulDays = new HashSet<>();
        SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMdd", Locale.US);

        Map<String, Integer> counts = new HashMap<>();
        Calendar tempCal = Calendar.getInstance();
        for (Long time : completionDates) {
            tempCal.setTimeInMillis(time);
            String key = sdf.format(tempCal.getTime());
            counts.put(key, counts.getOrDefault(key, 0) + 1);
        }

        for (Map.Entry<String, Integer> entry : counts.entrySet()) {
            if (entry.getValue() >= habit.targetCount) {
                successfulDays.add(entry.getKey());
            }
        }

        if (successfulDays.isEmpty()) return 0;

        List<Long> timestamps = new ArrayList<>(completionDates);
        Collections.sort(timestamps);

        Calendar startCal = Calendar.getInstance();
        startCal.setTimeInMillis(timestamps.get(0));

        Calendar endCal = HabitManager.getMockCalendar();

        int maxStreak = 0;
        int currentStreak = 0;

        while (!startCal.after(endCal)) {
            String key = sdf.format(startCal.getTime());
            if (successfulDays.contains(key)) {
                currentStreak++;
                if (currentStreak > maxStreak) {
                    maxStreak = currentStreak;
                }
            } else {
                currentStreak = 0;
            }
            startCal.add(Calendar.DAY_OF_YEAR, 1);
        }

        return maxStreak;
    }
}