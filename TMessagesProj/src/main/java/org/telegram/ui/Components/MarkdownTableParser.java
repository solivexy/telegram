/*
 * Markdown Table Parser for Telegram
 * Parses and extracts markdown tables from text
 */

package org.telegram.ui.Components;

import android.text.SpannableStringBuilder;

import org.telegram.messenger.FileLog;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MarkdownTableParser {

    private static final Pattern TABLE_PATTERN = Pattern.compile(
        "^(\\|.+)$\\n(\\|[\\s:|-]+)$\\n((?:\\|.+$\\n?)*)",
        Pattern.MULTILINE
    );

    public static class MarkdownTable {
        public String[] headers;
        public String[][] rows;
        public int[] alignment; // 0: left, 1: center, 2: right
        public int startPos;
        public int endPos;

        public MarkdownTable(String[] headers, String[][] rows, int[] alignment, int startPos, int endPos) {
            this.headers = headers;
            this.rows = rows;
            this.alignment = alignment;
            this.startPos = startPos;
            this.endPos = endPos;
        }
    }

    /**
     * Parse all markdown tables from text
     */
    public static List<MarkdownTable> parseTablesFromText(String text) {
        List<MarkdownTable> tables = new ArrayList<>();
        
        if (text == null || text.isEmpty()) {
            return tables;
        }
        
        try {
            String[] lines = text.split("\n");
            for (int i = 0; i < lines.length - 1; i++) {
                String line = lines[i];
                if (line != null && line.trim().startsWith("|")) {
                    MarkdownTable table = tryParseTableAt(lines, i);
                    if (table != null) {
                        // Calculate actual position in original text
                        int pos = 0;
                        for (int j = 0; j < i; j++) {
                            pos += lines[j].length() + 1; // +1 for newline
                        }
                        table.startPos = pos;
                        
                        // Calculate end position
                        pos += table.headers.length;
                        if (table.rows != null) {
                            for (String[] row : table.rows) {
                                if (row != null) {
                                    for (String cell : row) {
                                        pos += (cell != null ? cell.length() : 0) + 3;
                                    }
                                }
                                pos += 1; // newline
                            }
                        }
                        table.endPos = pos;
                        
                        tables.add(table);
                        i += (table.rows != null ? table.rows.length : 0) + 2;
                    }
                }
            }
        } catch (Exception e) {
            FileLog.e(e);
        }
        
        return tables;
    }

    /**
     * Try to parse a table starting at the given line
     */
    private static MarkdownTable tryParseTableAt(String[] lines, int startLine) {
        if (lines == null || startLine + 2 >= lines.length) {
            return null;
        }

        String headerLine = lines[startLine];
        if (headerLine == null) {
            return null;
        }
        
        headerLine = headerLine.trim();
        
        String separatorLine = lines[startLine + 1];
        if (separatorLine == null) {
            return null;
        }
        
        separatorLine = separatorLine.trim();

        // Validate header line starts and ends with |
        if (!headerLine.startsWith("|") || !headerLine.endsWith("|")) {
            return null;
        }

        // Parse headers
        String[] headers = parseTableRow(headerLine);
        if (headers == null || headers.length == 0) {
            return null;
        }

        // Parse and validate separator
        int[] alignment = parseSeparatorRow(separatorLine, headers.length);
        if (alignment == null) {
            return null;
        }

        // Parse rows
        List<String[]> rows = new ArrayList<>();
        for (int i = startLine + 2; i < lines.length; i++) {
            String line = lines[i];
            if (line == null) {
                break;
            }
            
            line = line.trim();
            
            // Stop if line doesn't look like a table row
            if (!line.startsWith("|") || !line.endsWith("|")) {
                break;
            }

            String[] row = parseTableRow(line);
            if (row == null || row.length != headers.length) {
                break;
            }

            rows.add(row);
        }

        if (rows.isEmpty()) {
            return null;
        }

        return new MarkdownTable(
            headers,
            rows.toArray(new String[0][]),
            alignment,
            0, 0
        );
    }

    /**
     * Parse a single table row
     */
    private static String[] parseTableRow(String line) {
        line = line.trim();
        
        if (!line.startsWith("|")) {
            return null;
        }

        // Remove leading and trailing |
        line = line.substring(1);
        if (line.endsWith("|")) {
            line = line.substring(0, line.length() - 1);
        }

        String[] cells = line.split("\\|");
        for (int i = 0; i < cells.length; i++) {
            cells[i] = cells[i].trim();
        }

        return cells.length > 0 ? cells : null;
    }

    /**
     * Parse separator row and return alignment array
     * 0: left, 1: center, 2: right
     * Accept flexible separator formats
     */
    private static int[] parseSeparatorRow(String line, int columnCount) {
        String[] cells = parseTableRow(line);
        
        if (cells == null || cells.length < columnCount) {
            return null;
        }

        int[] alignment = new int[columnCount];
        
        for (int i = 0; i < columnCount; i++) {
            if (i >= cells.length) {
                alignment[i] = 0; // default to left
                continue;
            }
            
            String cell = cells[i];
            if (cell == null || cell.isEmpty()) {
                alignment[i] = 0;
                continue;
            }
            
            // Accept dashes or any non-empty separator
            boolean leftColon = cell.startsWith(":");
            boolean rightColon = cell.endsWith(":");
            
            // More flexible check - accept dashes, hyphens, equals, or other separators
            boolean isValidSeparator = cell.matches(".*[-:=]+.*");
            
            if (!isValidSeparator && !cell.matches(".*\\d+.*")) {
                // If no dashes/colons and no numbers, might not be a separator
                // Still accept it as could be a data row
            }

            if (leftColon && rightColon) {
                alignment[i] = 1; // center
            } else if (rightColon) {
                alignment[i] = 2; // right
            } else {
                alignment[i] = 0; // left (default)
            }
        }

        return alignment;
    }

    /**
     * Escape text for table cells
     */
    public static String escapeTableCell(String text) {
        return text.replace("|", "\\|")
                   .replace("\n", " ");
    }
}
