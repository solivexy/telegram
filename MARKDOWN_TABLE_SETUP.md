# Markdown Table Support Implementation

## Overview
This implementation adds support for displaying and receiving markdown tables in Telegram chat messages.

## Features
- **Parse markdown tables** from received messages
- **Render tables** with proper formatting, alignment, and styling
- **Support column alignment**: left (default), center `:---:`, right `---:`
- **Auto-sizing** based on message width
- **Dark/Light theme** support with Telegram theming

## Files Added
1. `MarkdownTableParser.java` - Parses markdown table syntax
2. `TableSpan.java` - Custom drawable span for rendering tables
3. `MarkdownTableIntegration.java` - Integration hooks for message processing

## Markdown Table Syntax

```
| Header 1 | Header 2 | Header 3 |
|----------|----------|----------|
| Cell 1   | Cell 2   | Cell 3   |
| Cell 4   | Cell 5   | Cell 6   |
```

### Column Alignment

```
| Left | Center | Right |
|:-----|:------:|------:|
| L1   |   C1   |    R1 |
| L2   |   C2   |    R2 |
```

## Integration with Message Processing

To integrate tables into the message display, add this call in `ChatMessageCell.java` or wherever message text is processed:

```java
import org.telegram.messenger.MarkdownTableIntegration;

// In the method that processes message text:
SpannableStringBuilder messageText = new SpannableStringBuilder(message.messageText);
int maxWidth = getMeasuredWidth(); // or appropriate width for message bubble
MarkdownTableIntegration.processMarkdownTables(messageText, maxWidth);
```

## Usage Examples

### Basic Table in Chat
Simply send messages with markdown table syntax. When received, the table will be automatically parsed and rendered with proper formatting.

### Checking for Tables
```java
String messageText = "Some text\n| A | B |\n|---|---|\n| 1 | 2 |";

// Check if message contains tables
if (MarkdownTableIntegration.containsMarkdownTables(messageText)) {
    // Tables found, process them
    int tableCount = MarkdownTableIntegration.getTableCount(messageText);
}
```

## Customization

### Adjust Cell Styling
Edit `TableDrawable` class in `TableSpan.java`:

```java
private int cellPadding = AndroidUtilities.dp(4);      // Cell padding
private int rowHeight = AndroidUtilities.dp(32);       // Row height
private int borderWidth = 1;                            // Border width
```

### Change Theme Colors
Modify the color keys used in `TableDrawable`:
```java
cellPaint.setColor(Theme.getColor(Theme.key_chat_messagePanelBackground));
borderPaint.setColor(Theme.getColor(Theme.key_divider));
textPaint.setColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
```

## Limitations
- Tables are **display-only** (receive-only, not sendable)
- Complex nested formatting within cells is not supported
- Very long content in cells is truncated with "..."
- Table positioning is approximate for calculation purposes

## Future Enhancements
- Add table editing/composition UI
- Support for more complex table structures
- Performance optimization for large tables
- Export tables to other formats
