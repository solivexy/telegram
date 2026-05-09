/*
 * Table Span for rendering markdown tables in messages
 */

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

public class TableSpan extends DynamicDrawableSpan {

    private final MarkdownTableParser.MarkdownTable table;
    private final int maxWidth;
    private TableDrawable drawable;

    public TableSpan(MarkdownTableParser.MarkdownTable table, int maxWidth) {
        super(ALIGN_BASELINE);
        this.table = table;
        this.maxWidth = maxWidth > 0 ? maxWidth : AndroidUtilities.displaySize.x - AndroidUtilities.dp(32);
    }

    @Override
    public Drawable getDrawable() {
        if (drawable == null) {
            drawable = new TableDrawable(table, maxWidth);
        }
        return drawable;
    }

    public static class TableDrawable extends Drawable {

        private final MarkdownTableParser.MarkdownTable table;
        private final int maxWidth;
        private final Paint cellPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final TextPaint textPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        private final Paint headerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        private int cellPadding;
        private int rowHeight;
        private int borderWidth = 1;
        private int totalWidth;
        private int totalHeight;

        public TableDrawable(MarkdownTableParser.MarkdownTable table, int maxWidth) {
            this.table = table;
            this.maxWidth = maxWidth;
            
            cellPadding = AndroidUtilities.dp(6);
            rowHeight = AndroidUtilities.dp(28);

            cellPaint.setColor(Theme.getColor(Theme.key_chat_messagePanelBackground));
            borderPaint.setColor(Theme.getColor(Theme.key_divider));
            borderPaint.setStyle(Paint.Style.STROKE);
            borderPaint.setStrokeWidth(borderWidth);
            
            textPaint.setTextSize(AndroidUtilities.dp(13));
            textPaint.setColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
            
            headerPaint.setColor(Theme.getColor(Theme.key_chat_inBubbleSelected));

            calculateDimensions();
        }

        private void calculateDimensions() {
            if (table.headers.length > 0) {
                totalWidth = maxWidth;
            } else {
                totalWidth = maxWidth;
            }
            totalHeight = rowHeight * (table.rows.length + 1) + AndroidUtilities.dp(4);
        }

        @Override
        public void draw(Canvas canvas) {
            try {
                RectF bounds = new RectF(getBounds());
                if (bounds.width() <= 0 || bounds.height() <= 0 || canvas == null) {
                    return;
                }

                if (table == null || table.headers == null || table.headers.length == 0) {
                    return;
                }

                float cellW = bounds.width() / Math.max(1, table.headers.length);

                // Draw header row with background
                canvas.drawRect(bounds.left, bounds.top, bounds.right, bounds.top + rowHeight, headerPaint);
                drawRow(canvas, table.headers, 0, cellW, bounds.top, true);

                // Draw data rows
                if (table.rows != null) {
                    for (int i = 0; i < table.rows.length; i++) {
                        float rowTop = bounds.top + rowHeight * (i + 1);
                        
                        // Alternate row background
                        if (i % 2 == 0) {
                            Paint altPaint = new Paint();
                            altPaint.setColor(Theme.getColor(Theme.key_chat_messagePanelBackground));
                            canvas.drawRect(bounds.left, rowTop, bounds.right, rowTop + rowHeight, altPaint);
                        }
                        
                        if (table.rows[i] != null) {
                            drawRow(canvas, table.rows[i], i + 1, cellW, rowTop, false);
                        }
                    }
                }

                // Draw borders
                drawBorders(canvas, bounds, cellW);
            } catch (Exception e) {
                FileLog.e(e);
            }
        }

        private void drawRow(Canvas canvas, String[] cells, int rowIndex, float cellW, float top, boolean isHeader) {
            if (canvas == null || cells == null || table.headers == null) {
                return;
            }
            
            float left = getBounds().left;

            for (int i = 0; i < Math.min(cells.length, table.headers.length); i++) {
                float cellLeft = left + (i * cellW);
                float cellTop = top;
                float cellRight = cellLeft + cellW;
                float cellBottom = cellTop + rowHeight;

                // Draw cell text
                try {
                    int alignment = (table.alignment != null && i < table.alignment.length) ? table.alignment[i] : 0;
                    drawCellText(canvas, cells[i], cellLeft, cellTop, cellW, rowHeight, alignment, isHeader);
                } catch (Exception e) {
                    FileLog.e(e);
                }
            }
        }

        private void drawCellText(Canvas canvas, String text, float left, float top, float width, float height, int alignment, boolean isHeader) {
            try {
                if (text == null || text.isEmpty() || canvas == null || textPaint == null) {
                    return;
                }

                float textY = top + (height / 2) + (textPaint.getTextSize() / 3);

                // Adjust text appearance for header
                textPaint.setFakeBoldText(isHeader);
                if (isHeader) {
                    textPaint.setColor(Theme.getColor(Theme.key_chat_messagePanelText));
                } else {
                    textPaint.setColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
                }

                // Calculate X position based on alignment
                float availableWidth = width - (cellPadding * 2);
                float textWidth = textPaint.measureText(text);

                float textX;
                switch (alignment) {
                    case 1: // center
                        textX = left + (width / 2) - (textWidth / 2);
                        break;
                    case 2: // right
                        textX = left + width - cellPadding - textWidth;
                        break;
                    default: // left
                        textX = left + cellPadding;
                        break;
                }

                // Truncate text if too long
                if (textWidth > availableWidth) {
                    float truncWidth = availableWidth - textPaint.measureText("...");
                    int chars = 0;
                    for (int i = 0; i < text.length(); i++) {
                        if (textPaint.measureText(text.substring(0, i)) < truncWidth) {
                            chars = i;
                        } else {
                            break;
                        }
                    }
                    text = text.substring(0, Math.max(1, chars)) + "...";
                    textX = left + cellPadding;
                }

                canvas.drawText(text, textX, textY, textPaint);
            } catch (Exception e) {
                FileLog.e(e);
            }
        }

        private void drawBorders(Canvas canvas, RectF bounds, float cellW) {
            try {
                if (canvas == null || bounds == null) {
                    return;
                }
                
                float top = bounds.top;
                float bottom = bounds.top + totalHeight;
                float left = bounds.left;
                float right = bounds.right;

                // Horizontal lines
                for (int i = 0; i <= Math.max(0, table.rows == null ? 0 : table.rows.length + 1); i++) {
                    float y = top + (rowHeight * i);
                    canvas.drawLine(left, y, right, y, borderPaint);
                }

                // Vertical lines
                int colCount = table.headers == null ? 1 : Math.max(1, table.headers.length);
                for (int i = 0; i <= colCount; i++) {
                    float x = left + (cellW * i);
                    canvas.drawLine(x, top, x, bottom, borderPaint);
                }
            } catch (Exception e) {
                FileLog.e(e);
            }
        }

        @Override
        public void setAlpha(int alpha) {
            cellPaint.setAlpha(alpha);
            borderPaint.setAlpha(alpha);
            textPaint.setAlpha(alpha);
            headerPaint.setAlpha(alpha);
        }

        @Override
        public void setColorFilter(android.graphics.ColorFilter colorFilter) {
            cellPaint.setColorFilter(colorFilter);
            borderPaint.setColorFilter(colorFilter);
            textPaint.setColorFilter(colorFilter);
            headerPaint.setColorFilter(colorFilter);
        }

        @Override
        public int getOpacity() {
            return android.graphics.PixelFormat.TRANSLUCENT;
        }

        @Override
        public int getIntrinsicWidth() {
            return maxWidth;
        }

        @Override
        public int getIntrinsicHeight() {
            return totalHeight;
        }
    }
}
