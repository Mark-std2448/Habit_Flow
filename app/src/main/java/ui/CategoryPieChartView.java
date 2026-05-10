package ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import java.util.HashMap;
import java.util.Map;

public class CategoryPieChartView extends View {

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rectF = new RectF();
    private Map<String, Integer> categoryData = new HashMap<>();
    private int totalCount = 0;

    private final int[] colors = {
            Color.parseColor("#3B82F6"), // Синий
            Color.parseColor("#10B981"), // Зеленый
            Color.parseColor("#F59E0B"), // Оранжевый
            Color.parseColor("#EC4899"), // Розовый
            Color.parseColor("#8B5CF6"), // Фиолетовый
            Color.parseColor("#06B6D4")  // Голубой
    };

    public CategoryPieChartView(Context context, AttributeSet attrs) {
        super(context, attrs);
        paint.setStyle(Paint.Style.FILL);
    }

    public void setData(Map<String, Integer> data) {
        this.categoryData = data;
        this.totalCount = 0;
        for (int count : data.values()) {
            this.totalCount += count;
        }
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        if (categoryData == null || categoryData.isEmpty() || totalCount == 0) {
            paint.setColor(Color.parseColor("#E2E8F0"));
            int size = Math.min(getWidth(), getHeight());
            rectF.set(20, 20, size - 20, size - 20);
            canvas.drawOval(rectF, paint);
            return;
        }

        int size = Math.min(getWidth(), getHeight());
        rectF.set(20, 20, size - 20, size - 20);

        float startAngle = 0f;
        int colorIndex = 0;

        for (Map.Entry<String, Integer> entry : categoryData.entrySet()) {
            float sweepAngle = ((float) entry.getValue() / totalCount) * 360f;

            paint.setColor(colors[colorIndex % colors.length]);

            canvas.drawArc(rectF, startAngle, sweepAngle, true, paint);

            startAngle += sweepAngle;
            colorIndex++;
        }
    }
}