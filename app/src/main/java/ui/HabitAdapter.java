package ui;

import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.RecyclerView;
import com.example.habitflow.R;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.progressindicator.LinearProgressIndicator;

import logic.HabitManager;
import logic.HabitItem;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.TimeUnit;


public class HabitAdapter extends RecyclerView.Adapter<HabitAdapter.ViewHolder> {
    private final List<HabitItem> items;
    private final MainActivity activity;
    private final HabitManager manager;

    public HabitAdapter(MainActivity activity, HabitManager manager, List<HabitItem> items) {
        this.activity = activity;
        this.manager = manager;
        this.items = items;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.habit_list_item, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        HabitItem item = items.get(position);
        holder.name.setText(item.habit.name.toUpperCase());
        holder.category.setText(item.habit.category.toUpperCase());

        int today = item.getTodayCount();
        holder.progressText.setText("Выполнено: " + today + " из " + item.habit.targetCount);
        holder.progressBar.setMax(item.habit.targetCount);
        holder.progressBar.setProgress(today);

        holder.streak.setVisibility(View.GONE);
        holder.textNewStreak.setVisibility(View.GONE);
        holder.card.setCardBackgroundColor(Color.parseColor("#FFFFFF"));

        if (item.habit.isArchived) {
            holder.itemView.setAlpha(0.6f);
            holder.btnDecrement.setVisibility(View.GONE);
        } else {
            holder.itemView.setAlpha(1.0f);
            holder.btnDecrement.setVisibility(View.VISIBLE);
        }

        if (item.habit.endDate != null && !item.habit.endDate.isEmpty()) {
            SimpleDateFormat sdf = new SimpleDateFormat("dd.MM.yyyy", Locale.getDefault());
            try {
                Date end = sdf.parse(item.habit.endDate);
                Date current = HabitManager.getMockCalendar().getTime();

                Calendar calEnd = Calendar.getInstance(); calEnd.setTime(end);
                calEnd.set(Calendar.HOUR_OF_DAY, 23); calEnd.set(Calendar.MINUTE, 59);

                long diffInMs = calEnd.getTimeInMillis() - current.getTime();
                long daysLeft = TimeUnit.MILLISECONDS.toDays(diffInMs);

                if (daysLeft < 0) {
                    holder.streak.setText("Срок истек");
                    holder.card.setCardBackgroundColor(Color.parseColor("#FEE2E2"));
                } else {
                    holder.streak.setText("Осталось: " + daysLeft + " дн.");
                }
                holder.streak.setVisibility(View.VISIBLE);
            } catch (ParseException e) {
                holder.streak.setVisibility(View.GONE);
            }
        }

        int streak = item.getStreak();
        if (streak > 0) {
            holder.textNewStreak.setText("Серия: " + streak + " дн.");
            holder.textNewStreak.setVisibility(View.VISIBLE);
        }

        if (item.isCompletedToday()) {
            holder.card.setCardBackgroundColor(Color.parseColor("#E8F5E9"));
            holder.card.setStrokeColor(Color.parseColor("#C8E6C9"));
            holder.progressBar.setIndicatorColor(Color.parseColor("#4CAF50"));
            holder.statusText.setVisibility(View.VISIBLE);
        } else {
            holder.card.setStrokeColor(Color.parseColor("#E0E0E0"));
            holder.progressBar.setIndicatorColor(Color.parseColor("#3B82F6"));
            holder.statusText.setVisibility(View.GONE);
        }

        holder.btnDecrement.setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
            manager.decrementHabit(item.habit.id);
            new Handler(Looper.getMainLooper()).postDelayed(() -> activity.saveAndRefresh(), 50);
        });

        holder.layoutHistoryCircles.removeAllViews();

        SimpleDateFormat keyFormat = new SimpleDateFormat("dd.MM.yyyy", Locale.getDefault());
        SimpleDateFormat dayLabelFormat = new SimpleDateFormat("EE", Locale.getDefault());
        SimpleDateFormat dateLabelFormat = new SimpleDateFormat("dd.MM", Locale.getDefault());

        Map<String, Integer> countsByDay = new LinkedHashMap<>();
        Calendar tempCal = Calendar.getInstance();
        for (Long time : item.completionDates) {
            tempCal.setTimeInMillis(time);
            String dayKey = keyFormat.format(tempCal.getTime());
            countsByDay.put(dayKey, countsByDay.getOrDefault(dayKey, 0) + 1);
        }

        for (int offset = -2; offset <= 2; offset++) {
            Calendar checkCal = HabitManager.getMockCalendar();
            checkCal.add(Calendar.DAY_OF_YEAR, offset);

            String dayKey = keyFormat.format(checkCal.getTime());
            String dayLabel = dayLabelFormat.format(checkCal.getTime()).toUpperCase();
            String dateLabel = dateLabelFormat.format(checkCal.getTime());

            int dayCount = countsByDay.getOrDefault(dayKey, 0);
            boolean isDayDone = dayCount >= item.habit.targetCount;

            LinearLayout dayContainer = new LinearLayout(activity);
            dayContainer.setOrientation(LinearLayout.VERTICAL);
            dayContainer.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams containerParams = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            dayContainer.setLayoutParams(containerParams);

            TextView textDayView = new TextView(activity);
            textDayView.setText(dayLabel);
            textDayView.setTextSize(10);
            textDayView.setTypeface(Typeface.DEFAULT_BOLD);
            textDayView.setTextColor(Color.parseColor("#94A3B8"));
            textDayView.setPadding(0, 0, 0, 4);
            textDayView.setGravity(Gravity.CENTER);
            dayContainer.addView(textDayView);

            MaterialCardView circle = new MaterialCardView(activity);
            int size = (int) (20 * activity.getResources().getDisplayMetrics().density);
            LinearLayout.LayoutParams circleParams = new LinearLayout.LayoutParams(size, size);
            circleParams.gravity = Gravity.CENTER_HORIZONTAL;
            circle.setLayoutParams(circleParams);
            circle.setRadius(size / 2f);
            circle.setStrokeWidth(0);
            circle.setCardElevation(0f);

            if (isDayDone) {
                circle.setCardBackgroundColor(ColorStateList.valueOf(Color.parseColor("#10B981")));
            } else {
                if (offset < 0) {
                    circle.setCardBackgroundColor(ColorStateList.valueOf(Color.parseColor("#EF4444")));
                } else if (offset == 0) {
                    circle.setCardBackgroundColor(ColorStateList.valueOf(Color.parseColor("#F1F5F9")));
                    circle.setStrokeColor(ColorStateList.valueOf(Color.parseColor("#3B82F6")));
                    circle.setStrokeWidth(4);
                } else {
                    circle.setCardBackgroundColor(ColorStateList.valueOf(Color.parseColor("#CBD5E1")));
                }
            }
            dayContainer.addView(circle);

            TextView textDateView = new TextView(activity);
            textDateView.setGravity(Gravity.CENTER);
            textDateView.setPadding(0, 4, 0, 0);

            String textCheck = manager.getNoteForDay(item.habit.id, dayKey);
            if (!textCheck.isEmpty()) {
                textDateView.setText(dateLabel + "\n•");
                textDateView.setTextSize(9);
            } else {
                textDateView.setText(dateLabel);
                textDateView.setTextSize(9);
            }

            if (offset == 0) {
                textDateView.setTypeface(Typeface.DEFAULT_BOLD);
                if (textCheck.isEmpty()) {
                    textDateView.setTextColor(Color.parseColor("#3B82F6"));
                } else {
                    textDateView.setTextColor(Color.parseColor("#475569"));
                }
            } else {
                if (!textCheck.isEmpty()) {
                    textDateView.setTextColor(Color.parseColor("#475569"));
                    textDateView.setTypeface(Typeface.DEFAULT_BOLD);
                } else {
                    textDateView.setTextColor(Color.parseColor("#64748B"));
                }
            }
            dayContainer.addView(textDateView);

            final String finalDayKey = dayKey;
            final String finalDateLabel = dateLabel;
            final HabitItem finalItem = item;

            dayContainer.setOnLongClickListener(v -> {
                v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);

                AlertDialog.Builder noteBuilder = new AlertDialog.Builder(activity);
                noteBuilder.setTitle("Заметка: " + finalItem.habit.name.toUpperCase() + " (" + finalDateLabel + ")");

                LinearLayout inputLayout = new LinearLayout(activity);
                inputLayout.setOrientation(LinearLayout.VERTICAL);
                inputLayout.setPadding(50, 20, 50, 20);

                final EditText inputNote = new EditText(activity);
                inputNote.setHint("Введите текст заметки");
                inputNote.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);

                String existingNote = manager.getNoteForDay(finalItem.habit.id, finalDayKey);
                inputNote.setText(existingNote);
                if (!existingNote.isEmpty()) {
                    inputNote.setSelection(existingNote.length());
                }

                inputLayout.addView(inputNote);
                noteBuilder.setView(inputLayout);

                noteBuilder.setPositiveButton("Сохранить", (dialog, which) -> {
                    String text = inputNote.getText().toString().trim();
                    manager.saveNoteForDay(finalItem.habit.id, finalDayKey, text);
                    new Handler(Looper.getMainLooper()).postDelayed(() -> activity.saveAndRefresh(), 100);
                });

                noteBuilder.setNegativeButton("Отмена", null);
                noteBuilder.show();
                return true;
            });

            holder.layoutHistoryCircles.addView(dayContainer);
        }

        holder.itemView.setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
            if (!item.habit.isArchived) {
                manager.incrementHabit(item.habit.id);
                new Handler(Looper.getMainLooper()).postDelayed(() -> activity.saveAndRefresh(), 50);
            }
        });

        holder.itemView.setOnLongClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            activity.showOptionsDialog(item.habit.id, item.habit.isArchived);
            return true;
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        MaterialCardView card;
        TextView name, category, streak, progressText, statusText, textNewStreak;
        LinearProgressIndicator progressBar;
        LinearLayout layoutHistoryCircles;
        com.google.android.material.button.MaterialButton btnDecrement;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            card = itemView.findViewById(R.id.cardView);
            name = itemView.findViewById(R.id.textItemName);
            category = itemView.findViewById(R.id.textItemCategory);
            streak = itemView.findViewById(R.id.textItemStreak);
            progressText = itemView.findViewById(R.id.textItemProgress);
            statusText = itemView.findViewById(R.id.textItemStatus);
            progressBar = itemView.findViewById(R.id.itemProgressBar);
            textNewStreak = itemView.findViewById(R.id.textItemNewStreak);
            layoutHistoryCircles = itemView.findViewById(R.id.layoutHistoryCircles);
            btnDecrement = itemView.findViewById(R.id.buttonDecrementItem);
        }
    }
}