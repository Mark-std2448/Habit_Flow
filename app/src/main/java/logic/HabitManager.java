package logic;

import android.content.Context;
import data.*;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class HabitManager {

    public static int timeOffsetDays = 0;
    private int currentUserId = -1;

    public void setCurrentUserId(int userId) {
        this.currentUserId = userId;
    }

    public static Calendar getMockCalendar() {
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_YEAR, timeOffsetDays);
        return cal;
    }

    private HabitDao habitDao;

    public void init(Context context) {
        this.habitDao = AppDatabase.getInstance(context).habitDao();
    }

    public void addHabit(String name, int target, String category, String endDate) {
        if (!name.trim().isEmpty() && habitDao != null && currentUserId != -1) {
            new Thread(() -> {
                Habit habit = new Habit(currentUserId, name, target, category, endDate);
                habitDao.insertHabit(habit);
            }).start();
        }
    }

    public void incrementHabit(int habitId) {
        if (habitDao != null) {
            new Thread(() -> {
                Calendar cal = getMockCalendar();
                HabitCompletion completion = new HabitCompletion(habitId, cal.getTimeInMillis());
                habitDao.insertCompletion(completion);
            }).start();
        }
    }

    public void decrementHabit(int habitId) {
        if (habitDao != null) {
            new Thread(() -> habitDao.deleteLastCompletionForHabit(habitId)).start();
        }
    }

    public void renameHabit(int habitId, String newName, int newTarget, String newCategory, String newEndDate) {
        if (habitDao != null && !newName.trim().isEmpty()) {
            new Thread(() -> {
                List<Habit> all = habitDao.getAllHabits();
                for (Habit h : all) {
                    if (h.id == habitId) {
                        h.name = newName.trim();
                        h.targetCount = newTarget > 0 ? newTarget : 1;
                        h.category = newCategory.trim().isEmpty() ? "Общее" : newCategory.trim();
                        h.endDate = newEndDate.trim();
                        habitDao.updateHabit(h);
                        break;
                    }
                }
            }).start();
        }
    }

    public void removeHabit(int habitId) {
        if (habitDao != null) {
            new Thread(() -> {
                List<Habit> all = habitDao.getAllHabits();
                for (Habit h : all) {
                    if (h.id == habitId) {
                        habitDao.deleteHabit(h);
                        break;
                    }
                }
            }).start();
        }
    }

    public void clear() {
        if (habitDao != null && currentUserId != -1) {
            habitDao.deleteHabitsByUserId(currentUserId);
            habitDao.deleteAllNotes();
        }
    }

    public List<HabitItem> getHabits() {
        List<HabitItem> result = new ArrayList<>();
        if (habitDao == null || currentUserId == -1) return result;

        try {
            java.util.concurrent.FutureTask<List<HabitItem>> task = new java.util.concurrent.FutureTask<>(() -> {
                List<HabitItem> list = new ArrayList<>();
                List<Habit> habitsFromDb = habitDao.getHabitsForUser(currentUserId);

                for (Habit h : habitsFromDb) {
                    List<HabitCompletion> completions = habitDao.getCompletionsForHabit(h.id);
                    List<Long> timestamps = new ArrayList<>();
                    for (HabitCompletion c : completions) {
                        timestamps.add(c.timestamp);
                    }
                    list.add(new HabitItem(h, timestamps));
                }
                return list;
            });
            new Thread(task).start();
            return task.get();
        } catch (Exception e) {
            return result;
        }
    }

    public void archiveHabit(int habitId, boolean archive) {
        if (habitDao != null) {
            new Thread(() -> habitDao.updateArchiveStatus(habitId, archive)).start();
        }
    }

    public void saveNoteForDay(int habitId, String dayKey, String text) {
        if (habitDao != null) {
            new Thread(() -> {
                HabitNote note = new HabitNote(habitId, dayKey, text);
                habitDao.insertOrUpdateNote(note);
            }).start();
        }
    }

    public String getNoteForDay(int habitId, String dayKey) {
        if (habitDao == null) return "";
        try {
            java.util.concurrent.FutureTask<String> task = new java.util.concurrent.FutureTask<>(() ->
                    habitDao.getNoteText(habitId, dayKey)
            );
            new Thread(task).start();
            String result = task.get();
            return result != null ? result : "";
        } catch (Exception e) {
            return "";
        }
    }
}