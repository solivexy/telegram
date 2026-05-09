/*
 * Markdown Table Integration for Message Display
 * Renders tables graphically as spans
 */

package org.telegram.messenger;

import android.text.Spannable;
import android.text.SpannableStringBuilder;

import org.telegram.ui.Components.MarkdownTableParser;
import org.telegram.ui.Components.TableRenderSpan;

import java.util.ArrayList;
import java.util.List;

public class MarkdownTableIntegration {

    /**
     * Convert tables to graphical rendering
     */
    public static String convertTablesToUnicode(String text) {
        // This method is called from ChatMessageCell with text as String
        // We need to apply table spans, but we can't do that with a String
        // Instead, just return the text and rely on processMarkdownTables to handle spans
        return text;
    }

    /**
     * Apply graphical table rendering spans to Spannable text
     */
    public static boolean processMarkdownTables(Spannable text, int maxWidth) {
        if (text == null || !(text instanceof SpannableStringBuilder)) {
            return false;
        }

        try {
            String plainText = text.toString();
            String[] lines = plainText.split("\n", -1);
            
            boolean found = false;
            int currentPos = 0;
            
            for (int i = 0; i < lines.length; i++) {
                String line = lines[i].trim();
                
                if (line.startsWith("|") && line.endsWith("|")) {
                    // Found table start
                    int tableStartPos = currentPos;
                    List<String[]> tableRows = new ArrayList<>();
                    
                    // Collect all consecutive pipe lines
                    while (i < lines.length) {
                        String curLine = lines[i].trim();
                        if (!curLine.startsWith("|") || !curLine.endsWith("|")) {
                            break;
                        }
                        
                        String[] cells = parseRow(curLine);
                        if (cells != null && cells.length > 0) {
                            tableRows.add(cells);
                        }
                        currentPos += lines[i].length() + 1;
                        i++;
                    }
                    i--; // Back up since loop will increment
                    
                    // Build table if we have at least 2 rows (header + data)
                    if (tableRows.size() >= 2) {
                        String[] headers = tableRows.get(0);
                        String[][] rows = new String[tableRows.size() - 1][];
                        for (int j = 1; j < tableRows.size(); j++) {
                            rows[j - 1] = tableRows.get(j);
                        }
                        
                        int[] alignment = new int[headers.length];
                        for (int j = 0; j < alignment.length; j++) {
                            alignment[j] = 0;
                        }
                        
                        MarkdownTableParser.MarkdownTable table = new MarkdownTableParser.MarkdownTable(
                            headers, rows, alignment, tableStartPos, currentPos
                        );
                        
                        // Apply rendering span
                        TableRenderSpan tableSpan = new TableRenderSpan(table, maxWidth);
                        ((SpannableStringBuilder) text).setSpan(tableSpan, tableStartPos, currentPos, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
                        found = true;
                        FileLog.d("Applied graphical table span");
                    }
                } else {
                    currentPos += lines[i].length() + 1;
                }
            }
            
            return found;
        } catch (Exception e) {
            FileLog.e(e);
            return false;
        }
    }

    private static String[] parseRow(String line) {
        if (line == null) {
            return null;
        }

        line = line.trim();
        if (!line.startsWith("|") || !line.endsWith("|")) {
            return null;
        }

        // Remove leading/trailing pipes
        line = line.substring(1);
        if (line.endsWith("|")) {
            line = line.substring(0, line.length() - 1);
        }

        String[] cells = line.split("\\|");
        for (int i = 0; i < cells.length; i++) {
            cells[i] = cells[i].trim();
        }

        return cells;
    }

    public static boolean containsMarkdownTables(String text) {
        if (text == null || text.isEmpty()) {
            return false;
        }
        
        String[] lines = text.split("\n");
        for (String line : lines) {
            if (line.trim().startsWith("|") && line.trim().endsWith("|")) {
                return true;
            }
        }
        return false;
    }

    public static int getTableCount(String text) {
        if (text == null || text.isEmpty()) {
            return 0;
        }
        
        String[] lines = text.split("\n");
        int count = 0;
        boolean inTable = false;
        
        for (String line : lines) {
            boolean isPipe = line.trim().startsWith("|") && line.trim().endsWith("|");
            
            if (isPipe && !inTable) {
                count++;
                inTable = true;
            } else if (!isPipe && inTable) {
                inTable = false;
            }
        }
        
        return count;
    }
}
