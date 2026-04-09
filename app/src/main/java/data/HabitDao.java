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

    @Query("SELECT * FROM habits WHERE userId = :userId")
    List<Habit> getHabitsForUser(int userId);

    @Insert
    void insertCompletion(HabitCompletion completion);

    @Query("SELECT * FROM habit_completions WHERE habitId = :habitId")
    List<HabitCompletion> getCompletionsForHabit(int habitId);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertOrUpdateNote(HabitNote note);
}