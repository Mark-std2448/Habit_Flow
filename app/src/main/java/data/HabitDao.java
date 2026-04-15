package data;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface HabitDao {

    @Insert
    long insertHabit(Habit habit);

    @Update
    void updateHabit(Habit habit);

    @Delete
    void deleteHabit(Habit habit);

    @Query("SELECT * FROM habits")
    List<Habit> getAllHabits();

    @Query("DELETE FROM habits")
    void deleteAllHabits();

    @Query("UPDATE habits SET isArchived = :archive WHERE id = :habitId")
    void updateArchiveStatus(int habitId, boolean archive);

    @Query("SELECT * FROM habits WHERE userId = :userId")
    List<Habit> getHabitsForUser(int userId);

    @Query("DELETE FROM habits WHERE userId = :userId")
    void deleteHabitsByUserId(int userId);

    @Insert
    void insertCompletion(HabitCompletion completion);

    @Query("SELECT * FROM habit_completions WHERE habitId = :habitId")
    List<HabitCompletion> getCompletionsForHabit(int habitId);

    @Query("DELETE FROM habit_completions WHERE habitId = :habitId AND id = (SELECT MAX(id) FROM habit_completions WHERE habitId = :habitId)")
    void deleteLastCompletionForHabit(int habitId);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertOrUpdateNote(HabitNote note);

    @Query("SELECT noteText FROM habit_notes WHERE habitId = :habitId AND dayKey = :dayKey LIMIT 1")
    String getNoteText(int habitId, String dayKey);

    @Query("DELETE FROM habit_notes")
    void deleteAllNotes();
}