package org.telegram.ui.Components;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.text.TextPaint;
import android.text.style.DynamicDrawableSpan;
import android.graphics.drawable.Drawable;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FileLog;
import org.telegram.ui.ActionBar.Theme;

/**
 * Custom span for rendering data tables with proper styling
 */
public class TableRenderSpan extends DynamicDrawableSpan {

    private final MarkdownTableParser.MarkdownTable table;
    private final int maxWidth;
    private TableDrawable drawable;

    public TableRenderSpan(MarkdownTableParser.MarkdownTable table, int maxWidth) {
        super(ALIGN_BASELINE);
        this.table = table;
        this.maxWidth = maxWidth > 0 ? maxWidth : AndroidUtilities.displaySize.x - AndroidUtilities.dp(32);
    }

    @Override
    public Drawable getDrawable() {
        if (drawable == null && table != null) {
            drawable = new TableDrawable(table, maxWidth);
        }
        return drawable;
    }

    public static class TableDrawable extends Drawable {

        private final MarkdownTableParser.MarkdownTable table;
        private final int maxWidth;
        private int tableWidth;
        private int tableHeight;

        public TableDrawable(MarkdownTableParser.MarkdownTable table, int maxWidth) {
            this.table = table;
            this.maxWidth = maxWidth;
            calculateDimensions();
        }

        private void calculateDimensions() {
            if (table == null || table.headers == null) {
                return;
            }

            int[] colWidths = calculateColumnWidths();
            tableWidth = 0;
            for (int w : colWidths) {
                tableWidth += w;
            }

            int cellHeight = AndroidUtilities.dp(32);
            int rowCount = 1; // header
            if (table.rows != null) {
                rowCount += table.rows.length;
            }
            tableHeight = rowCount * cellHeight;

            setBounds(0, 0, tableWidth, tableHeight);
        }

        private int[] calculateColumnWidths() {
            if (table == null || table.headers == null) {
                return new int[0];
            }

            int[] widths = new int[table.headers.length];
            int availableWidth = maxWidth;
            int padding = AndroidUtilities.dp(12);

            // Calculate based on content
            for (int i = 0; i < table.headers.length; i++) {
                String header = table.headers[i] != null ? table.headers[i].trim() : "";
                widths[i] = (header.length() * 7) + padding;
            }

            if (table.rows != null) {
                for (String[] row : table.rows) {
                    if (row != null) {
                        for (int i = 0; i < Math.min(row.length, widths.length); i++) {
                            String cell = row[i] != null ? row[i].trim() : "";
                            int cellWidth = (cell.length() * 7) + padding;
                            widths[i] = Math.max(widths[i], cellWidth);
                        }
                    }
                }
            }

            // Ensure minimum width
            for (int i = 0; i < widths.length; i++) {
                widths[i] = Math.max(widths[i], AndroidUtilities.dp(40));
            }

            // Distribute if exceeds max
            int total = 0;
            for (int w : widths) {
                total += w;
            }

            if (total > availableWidth && widths.length > 0) {
                int colWidth = availableWidth / widths.length;
                for (int i = 0; i < widths.length; i++) {
                    widths[i] = colWidth;
                }
            }

            return widths;
        }

        @Override
        public void draw(Canvas canvas) {
            try {
                if (table == null || canvas == null) {
                    return;
                }

                canvas.save();

                int[] colWidths = calculateColumnWidths();
                int cellHeight = AndroidUtilities.dp(32);
                int cellPadding = AndroidUtilities.dp(6);
                int borderColor = Theme.getColor(Theme.key_chat_inBubble);

                Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
                borderPaint.setColor(borderColor);
                borderPaint.setStrokeWidth(1);
                borderPaint.setStyle(Paint.Style.STROKE);

                Paint headerBg = new Paint(Paint.ANTI_ALIAS_FLAG);
                headerBg.setColor(Theme.getColor(Theme.key_chat_inBubbleSelected));
                headerBg.setStyle(Paint.Style.FILL);

                Paint cellBg = new Paint(Paint.ANTI_ALIAS_FLAG);
                cellBg.setColor(Theme.getColor(Theme.key_chat_inBubble));
                cellBg.setStyle(Paint.Style.FILL);

                TextPaint textPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
                textPaint.setTextSize(AndroidUtilities.dp(13));
                textPaint.setColor(Theme.getColor(Theme.key_chat_messageTextIn));

                float currentX = 0;
                float currentY = 0;

                // Draw header row
                for (int col = 0; col < table.headers.length; col++) {
                    float cellWidth = colWidths[col];

                    // Background
                    canvas.drawRect(currentX, currentY, currentX + cellWidth, currentY + cellHeight, headerBg);

                    // Border
                    canvas.drawRect(currentX, currentY, currentX + cellWidth, currentY + cellHeight, borderPaint);

                    // Text
                    if (table.headers[col] != null) {
                        drawCellText(canvas, table.headers[col].trim(), currentX + cellPadding, currentY, cellWidth - cellPadding * 2, cellHeight, textPaint);
                    }

                    currentX += cellWidth;
                }

                currentY += cellHeight;
                currentX = 0;

                // Draw data rows
                if (table.rows != null) {
                    for (String[] row : table.rows) {
                        if (row == null) continue;

                        for (int col = 0; col < table.headers.length; col++) {
                            float cellWidth = colWidths[col];

                            // Background
                            canvas.drawRect(currentX, currentY, currentX + cellWidth, currentY + cellHeight, cellBg);

                            // Border
                            canvas.drawRect(currentX, currentY, currentX + cellWidth, currentY + cellHeight, borderPaint);

                            // Text
                            String cellText = (col < row.length && row[col] != null) ? row[col].trim() : "";
                            drawCellText(canvas, cellText, currentX + cellPadding, currentY, cellWidth - cellPadding * 2, cellHeight, textPaint);

                            currentX += cellWidth;
                        }

                        currentY += cellHeight;
                        currentX = 0;
                    }
                }

                canvas.restore();
            } catch (Exception e) {
                FileLog.e(e);
            }
        }

        private void drawCellText(Canvas canvas, String text, float x, float y, float width, float height, TextPaint paint) {
            try {
                if (text == null || text.isEmpty()) {
                    return;
                }

                Paint.FontMetrics fm = paint.getFontMetrics();
                float textHeight = fm.descent - fm.ascent;
                float textY = y + (height - textHeight) / 2f - fm.ascent;

                float textWidth = paint.measureText(text);
                if (textWidth > width) {
                    while (text.length() > 0 && paint.measureText(text + "...") > width) {
                        text = text.substring(0, text.length() - 1);
                    }
                    text = text + "...";
                }

                canvas.drawText(text, x, textY, paint);
            } catch (Exception e) {
                FileLog.e(e);
            }
        }

        @Override
        public int getIntrinsicWidth() {
            return tableWidth;
        }

        @Override
        public int getIntrinsicHeight() {
            return tableHeight;
        }

        @Override
        public int getOpacity() {
            return android.graphics.PixelFormat.TRANSLUCENT;
        }

        @Override
        public void setAlpha(int alpha) {
            // Not used for tables
        }

        @Override
        public void setColorFilter(android.graphics.ColorFilter colorFilter) {
            // Not used for tables
        }
    }
}
