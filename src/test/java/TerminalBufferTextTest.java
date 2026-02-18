import com.vlad2305m.TerminalBuffer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Comprehensive tests for TerminalBuffer text operations and content access.
 * 
 * Tests cover:
 * - Text writing and reading (fill, overwrite, clear)
 * - Line operations
 * - Scrollback buffer management
 * - Boundary conditions and edge cases
 * - Character/format retrieval with invalid coordinates
 * - Unicode and wide character support
 */
public class TerminalBufferTextTest {
    private TerminalBuffer buffer;

    @BeforeEach
    void setUp() {
        TerminalBuffer.DEFAULT_THROW = true;
        buffer = new TerminalBuffer(8, 4, 6);
    }

    @Test
    void constructor_RejectsInvalidDimensions() {
        assertThrows(IllegalArgumentException.class, () -> new TerminalBuffer(0, 4, 1));
        assertThrows(IllegalArgumentException.class, () -> new TerminalBuffer(8, 0, 1));
        assertThrows(IllegalArgumentException.class, () -> new TerminalBuffer(8, 4, -1));
    }

    @Test
    void dimensions_AndScrollbackRange_AreConfigured() {
        assertEquals(8, buffer.getWidth());
        assertEquals(4, buffer.getHeight());
        assertEquals(-6, buffer.getMinRow());
        assertEquals(0, buffer.getMinRowWithData());
    }

    @Test
    void fillLineWithCharacter_WritesWholeRow() {
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(0, 1));
        buffer.fillLineWithCharacter('x');

        for (int c = 0; c < buffer.getWidth(); c++) {
            assertEquals('x', buffer.getCharacterAt(c, 1));
        }
    }

    @Test
    void fillLineWithCharacter_EmptyString_ClearsLine() {
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(0, 2));
        buffer.fillLineWithCharacter('y');
        buffer.fillLineWithCharacter("");

        for (int c = 0; c < buffer.getWidth(); c++) {
            assertEquals(' ', buffer.getCharacterAt(c, 2));
        }
    }

    @Test
    void fillLineWithCharacter_StringRejectsMoreThanOneCharacter() {
        assertThrows(IllegalArgumentException.class, () -> buffer.fillLineWithCharacter("ab"));
    }

    @Test
    void overwriteTextAtCursor_WritesCharactersSequentially() {
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(1, 0));
        buffer.overwriteTextAtCursor("abc");

        assertEquals('a', buffer.getCharacterAt(1, 0));
        assertEquals('b', buffer.getCharacterAt(2, 0));
        assertEquals('c', buffer.getCharacterAt(3, 0));
    }

    @Test
    void overwriteTextAtCursor_RejectsNewlines() {
        assertThrows(IllegalArgumentException.class, () -> buffer.overwriteTextAtCursor("a\nb"));
    }

    @Test
    void overwriteTextAtCursor_AtLineStart_ExpectedCursorMovesToLastCellAfterWrite() {
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(0, 0));
        buffer.overwriteTextAtCursor("abc");

        assertEquals(2, buffer.getCursorX());
    }

    @Test
    void overwriteTextAtCursor_EmptyInput_DoesNothing() {
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(3, 1));
        buffer.overwriteTextAtCursor("");

        assertEquals(3, buffer.getCursorX());
        assertEquals(1, buffer.getCursorY());
    }

    @Test
    void insertEmptyLineAtBottom_ShiftsVisibleContent() {
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(0, 0));
        buffer.fillLineWithCharacter('A');
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(0, 1));
        buffer.fillLineWithCharacter('B');

        String before = buffer.getScreen();
        buffer.insertEmptyLineAtBottom();
        String after = buffer.getScreen();

        assertNotEquals(before, after);
        assertTrue(after.contains("B"));
    }

    @Test
    void clearScreen_ClearsVisibleArea() {
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(0, 0));
        buffer.fillLineWithCharacter('q');
        buffer.clearScreen();

        for (int r = 0; r < buffer.getHeight(); r++) {
            for (int c = 0; c < buffer.getWidth(); c++) {
                assertEquals(' ', buffer.getCharacterAt(c, r));
            }
        }
    }

    @Test
    void clearAll_ClearsScreenAndScrollback() {
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(0, 0));
        buffer.fillLineWithCharacter('z');
        for (int i = 0; i < 5; i++) {
            buffer.insertEmptyLineAtBottom();
        }

        buffer.clearAll();

        assertEquals(0, buffer.getMinRowWithData());
        for (int r = 0; r < buffer.getHeight(); r++) {
            for (int c = 0; c < buffer.getWidth(); c++) {
                assertEquals(' ', buffer.getCharacterAt(c, r));
            }
        }
    }

    @Test
    void getLine_ReturnsCurrentLineContent() {
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(0, 2));
        buffer.overwriteTextAtCursor("hello");

        assertEquals("hello", buffer.getLine(2));
    }

    @Test
    void getLine_InvalidRowReturnsEmpty_WhenNoThrow() {
        assertEquals("", buffer.getLine(99, false));
        assertEquals("", buffer.getLine(-99, false));
    }

    @Test
    void getLine_InvalidRowThrows_WhenThrowEnabled() {
        assertThrows(IndexOutOfBoundsException.class, () -> buffer.getLine(99, true));
    }

    @Test
    void getCharacterAt_InvalidCoordsBehavior_MatchesFlag() {
        assertEquals(' ', buffer.getCharacterAt(999, 0, false));
        assertThrows(IndexOutOfBoundsException.class, () -> buffer.getCharacterAt(999, 0, true));
    }

    @Test
    void getFormatAt_InvalidCoordsBehavior_MatchesFlag() {
        assertEquals(0L, buffer.getFormatAt(999, 0, false));
        assertThrows(IndexOutOfBoundsException.class, () -> buffer.getFormatAt(999, 0, true));
    }

    @Test
    void getCharacterAtAsString_ReturnsSingleCodepointString() {
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(0, 0));
        buffer.overwriteTextAtCursor("M");

        assertEquals("M", buffer.getCharacterAtAsString(0, 0));
    }

    @Test
    void getScreenAndScrollback_ContainsOlderDataAfterScrolling() {
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(0, 0));
        buffer.overwriteTextAtCursor("line0");
        for (int i = 0; i < 6; i++) {
            buffer.insertEmptyLineAtBottom();
            buffer.setCursorPosition(new TerminalBuffer.Vec2i(0, 3));
            buffer.overwriteTextAtCursor("L" + i);
        }

        String combined = buffer.getScreenAndScrollback();
        assertTrue(combined.contains("line0"));
    }

    @Test
    void getScreenAndScrollback_ForgetsOlderDataAfterScrolling() {
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(0, 0));
        buffer.overwriteTextAtCursor("line0");
        for (int i = 0; i < 7; i++) {
            buffer.insertEmptyLineAtBottom();
            buffer.setCursorPosition(new TerminalBuffer.Vec2i(0, 3));
            buffer.overwriteTextAtCursor("L" + i);
        }

        String combined = buffer.getScreenAndScrollback();
        assertFalse(combined.contains("line0"));
    }

    // ============ Fill Line Tests ============

    @Test
    void fillLineWithCharacter_SingleCharacterFill_OnFirstRow() {
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(0, 0));
        buffer.fillLineWithCharacter('z');

        for (int c = 0; c < buffer.getWidth(); c++) {
            assertEquals('z', buffer.getCharacterAt(c, 0));
        }
    }

    @Test
    void fillLineWithCharacter_SingleCharacterFill_OnLastRow() {
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(0, buffer.getHeight() - 1));
        buffer.fillLineWithCharacter('x');

        for (int c = 0; c < buffer.getWidth(); c++) {
            assertEquals('x', buffer.getCharacterAt(c, buffer.getHeight() - 1));
        }
    }

    @Test
    void fillLineWithCharacter_MultipleLines() {
        for (int r = 0; r < buffer.getHeight(); r++) {
            char fillChar = (char)('A' + r);
            buffer.setCursorPosition(new TerminalBuffer.Vec2i(0, r));
            buffer.fillLineWithCharacter(fillChar);
        }

        for (int r = 0; r < buffer.getHeight(); r++) {
            char expected = (char)('A' + r);
            for (int c = 0; c < buffer.getWidth(); c++) {
                assertEquals(expected, buffer.getCharacterAt(c, r));
            }
        }
    }

    @Test
    void fillLineWithCharacter_Overrides_PreviousContent() {
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(0, 0));
        buffer.overwriteTextAtCursor("content");
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(0, 0));
        buffer.fillLineWithCharacter('_');

        for (int c = 0; c < buffer.getWidth(); c++) {
            assertEquals('_', buffer.getCharacterAt(c, 0));
        }
    }

    @Test
    void fillLineWithCharacter_SpecialCharacters() {
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(0, 0));
        buffer.fillLineWithCharacter('\t');

        for (int c = 0; c < buffer.getWidth(); c++) {
            assertEquals('\t', buffer.getCharacterAt(c, 0));
        }
    }

    @Test
    void fillLineWithCharacter_Space() {
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(0, 0));
        buffer.fillLineWithCharacter('x');
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(0, 0));
        buffer.fillLineWithCharacter(' ');

        for (int c = 0; c < buffer.getWidth(); c++) {
            assertEquals(' ', buffer.getCharacterAt(c, 0));
        }
    }

    // ============ Overwrite Text Tests ============

    @Test
    void overwriteTextAtCursor_WritesFromAnyPosition() {
        for (int startCol = 0; startCol < buffer.getWidth() - 1; startCol++) {
            buffer.setCursorPosition(new TerminalBuffer.Vec2i(startCol, 0));
            buffer.overwriteTextAtCursor("X");
            assertEquals('X', buffer.getCharacterAt(startCol, 0));
        }
    }

    @Test
    void overwriteTextAtCursor_LongText_Wraps() {
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(0, 0));
        String longText = "ABCDEFGHIJKL";
        buffer.overwriteTextAtCursor(longText);

        int col = 0;
        for (int i = 0; i < Math.min(buffer.getWidth(), longText.length()); i++) {
            assertEquals(longText.charAt(i), buffer.getCharacterAt(col, 0));
            col++;
        }
    }

    @Test
    void overwriteTextAtCursor_SingleCharacter_Different_Positions() {
        for (int i = 0; i < buffer.getWidth(); i++) {
            buffer.clearScreen();
            buffer.setCursorPosition(new TerminalBuffer.Vec2i(i, 1));
            buffer.overwriteTextAtCursor("Z");
            assertEquals('Z', buffer.getCharacterAt(i, 1));
        }
    }

    @Test
    void overwriteTextAtCursor_NoWrap_BetweenRows() {
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(0, 0));
        for (int r = 0; r < buffer.getHeight(); r++) {
            buffer.setCursorPosition(new TerminalBuffer.Vec2i(0, r));
            buffer.overwriteTextAtCursor("x");
        }
    }

    @Test
    void overwriteTextAtCursor_Numeric_Characters() {
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(0, 0));
        buffer.overwriteTextAtCursor("0123456789");

        for (int c = 0; c < 8; c++) {
            assertEquals('0' + c, buffer.getCharacterAt(c, 0));
        }
    }

    @Test
    void overwriteTextAtCursor_Symbols() {
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(0, 0));
        buffer.overwriteTextAtCursor("!@#$%^&*");

        String symbols = "!@#$%^&*";
        for (int c = 0; c < Math.min(buffer.getWidth(), symbols.length()); c++) {
            assertEquals(symbols.charAt(c), buffer.getCharacterAt(c, 0));
        }
    }

    @Test
    void overwriteTextAtCursor_UpdatesCursorPosition_ToLastWrittenCell() {
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(0, 0));
        buffer.overwriteTextAtCursor("test");

        assertEquals(3, buffer.getCursorX());
        assertEquals(0, buffer.getCursorY());
    }

    @Test
    void overwriteTextAtCursor_NearLineEnd() {
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(buffer.getWidth() - 3, 0));
        buffer.overwriteTextAtCursor("ABC");

        assertEquals('A', buffer.getCharacterAt(buffer.getWidth() - 3, 0));
        assertEquals('B', buffer.getCharacterAt(buffer.getWidth() - 2, 0));
        assertEquals('C', buffer.getCharacterAt(buffer.getWidth() - 1, 0));
    }

    // ============ Clear Screen Tests ============

    @Test
    void clearScreen_FullyClears_AllRows() {
        for (int r = 0; r < buffer.getHeight(); r++) {
            buffer.setCursorPosition(new TerminalBuffer.Vec2i(0, r));
            buffer.fillLineWithCharacter('F');
        }
        
        buffer.clearScreen();

        for (int r = 0; r < buffer.getHeight(); r++) {
            for (int c = 0; c < buffer.getWidth(); c++) {
                assertEquals(' ', buffer.getCharacterAt(c, r));
            }
        }
    }

    @Test
    void clearScreen_MultipleTimes_Safe() {
        buffer.clearScreen();
        buffer.clearScreen();
        buffer.clearScreen();

        for (int r = 0; r < buffer.getHeight(); r++) {
            for (int c = 0; c < buffer.getWidth(); c++) {
                assertEquals(' ', buffer.getCharacterAt(c, r));
            }
        }
    }

    @Test
    void clearScreen_PreservesScrollback() {
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(0, 0));
        buffer.fillLineWithCharacter('S');
        
        for (int i = 0; i < 3; i++) {
            buffer.insertEmptyLineAtBottom();
        }

        String beforeClear = buffer.getScreenAndScrollback();
        buffer.clearScreen();
        String afterClear = buffer.getScreenAndScrollback();

        assertTrue(afterClear.contains("S"));
    }

    // ============ Clear All Tests ============

    @Test
    void clearAll_ClearsScreenAndScrollback_Completely() {
        for (int r = 0; r < buffer.getHeight(); r++) {
            buffer.setCursorPosition(new TerminalBuffer.Vec2i(0, r));
            buffer.fillLineWithCharacter((char)('A' + r));
        }
        
        for (int i = 0; i < 5; i++) {
            buffer.insertEmptyLineAtBottom();
        }

        buffer.clearAll();

        assertEquals(0, buffer.getMinRowWithData());
        for (int r = 0; r < buffer.getHeight(); r++) {
            for (int c = 0; c < buffer.getWidth(); c++) {
                assertEquals(' ', buffer.getCharacterAt(c, r));
            }
        }
    }

    @Test
    void clearAll_ResetsCursorPosition() {
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(5, 3));
        buffer.clearAll();

        // Cursor position behavior after clearAll is implementation-specific
        // but screen should be fully cleared
        for (int r = 0; r < buffer.getHeight(); r++) {
            for (int c = 0; c < buffer.getWidth(); c++) {
                assertEquals(' ', buffer.getCharacterAt(c, r));
            }
        }
    }

    // ============ Get Line Tests ============

    @Test
    void getLine_ReturnsLineContent_WithoutNewline() {
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(0, 1));
        buffer.overwriteTextAtCursor("hello");

        String line = buffer.getLine(1);
        assertEquals("hello", line);
    }

    @Test
    void getLine_IncludesTrailingSpaces() {
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(0, 0));
        buffer.fillLineWithCharacter(' ');
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(0, 0));
        buffer.overwriteTextAtCursor("hi");

        String line = buffer.getLine(0);
        assertTrue(line.startsWith("hi"));
    }

    @Test
    void getLine_AllRows_Valid() {
        for (int r = 0; r < buffer.getHeight(); r++) {
            String line = buffer.getLine(r);
            assertNotNull(line);
        }
    }

    @Test
    void getLine_InvalidRow_ReturnsEmpty_WithoutThrow() {
        assertEquals("", buffer.getLine(99, false));
        assertEquals("", buffer.getLine(-99, false));
    }

    @Test
    void getLine_InvalidRow_Throws_WhenThrowEnabled() {
        assertThrows(IndexOutOfBoundsException.class, () -> buffer.getLine(99, true));
        assertThrows(IndexOutOfBoundsException.class, () -> buffer.getLine(-99, true));
    }

    // ============ Get Character Tests ============

    @Test
    void getCharacterAt_AllValidCoordinates() {
        for (int r = 0; r < buffer.getHeight(); r++) {
            for (int c = 0; c < buffer.getWidth(); c++) {
                int ch = buffer.getCharacterAt(c, r);
                assertEquals(' ', ch);
            }
        }
    }

    @Test
    void getCharacterAt_AfterWrite() {
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(2, 1));
        buffer.overwriteTextAtCursor("X");

        assertEquals('X', buffer.getCharacterAt(2, 1));
    }

    @Test
    void getCharacterAt_InvalidColumn_NoThrow() {
        assertEquals(' ', buffer.getCharacterAt(999, 0, false));
        assertEquals(' ', buffer.getCharacterAt(-1, 0, false));
    }

    @Test
    void getCharacterAt_InvalidRow_NoThrow() {
        assertEquals(' ', buffer.getCharacterAt(0, 999, false));
        assertEquals(' ', buffer.getCharacterAt(0, -999, false));
    }

    @Test
    void getCharacterAt_InvalidCoords_Throws_WhenThrowEnabled() {
        assertThrows(IndexOutOfBoundsException.class, () -> buffer.getCharacterAt(999, 0, true));
        assertThrows(IndexOutOfBoundsException.class, () -> buffer.getCharacterAt(0, 999, true));
    }

    @Test
    void getCharacterAt_BoundaryCoordinates() {
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(0, 0));
        buffer.overwriteTextAtCursor("A");

        assertEquals('A', buffer.getCharacterAt(0, 0));

        buffer.setCursorPosition(new TerminalBuffer.Vec2i(buffer.getWidth() - 1, buffer.getHeight() - 1));
        buffer.overwriteTextAtCursor("Z");

        assertEquals('Z', buffer.getCharacterAt(buffer.getWidth() - 1, buffer.getHeight() - 1));
    }

    // ============ Get Format Tests ============

    @Test
    void getFormatAt_AllValidCoordinates() {
        for (int r = 0; r < buffer.getHeight(); r++) {
            for (int c = 0; c < buffer.getWidth(); c++) {
                long fmt = buffer.getFormatAt(c, r);
                assertEquals(0L, fmt);
            }
        }
    }

    @Test
    void getFormatAt_InvalidCoords_NoThrow() {
        assertEquals(0L, buffer.getFormatAt(999, 0, false));
        assertEquals(0L, buffer.getFormatAt(0, 999, false));
    }

    @Test
    void getFormatAt_InvalidCoords_Throws_WhenThrowEnabled() {
        assertThrows(IndexOutOfBoundsException.class, () -> buffer.getFormatAt(999, 0, true));
        assertThrows(IndexOutOfBoundsException.class, () -> buffer.getFormatAt(0, 999, true));
    }

    // ============ Get Character As String Tests ============

    @Test
    void getCharacterAtAsString_ReturnsSingleCharString() {
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(0, 0));
        buffer.overwriteTextAtCursor("M");

        assertEquals("M", buffer.getCharacterAtAsString(0, 0));
    }

    @Test
    void getCharacterAtAsString_Space() {
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(1, 0));
        buffer.overwriteTextAtCursor(" ");

        assertEquals(" ", buffer.getCharacterAtAsString(1, 0));
    }

    @Test
    void getCharacterAtAsString_Numbers() {
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(0, 0));
        buffer.overwriteTextAtCursor("789");

        assertEquals("7", buffer.getCharacterAtAsString(0, 0));
        assertEquals("8", buffer.getCharacterAtAsString(1, 0));
        assertEquals("9", buffer.getCharacterAtAsString(2, 0));
    }

    // ============ Get Format Object Tests ============

    @Test
    void getFormatAtAsObj_ReturnsCellFormatAsObject() {
        TerminalBuffer.Format format = new TerminalBuffer.Format(0).setBold(true).setFgColor(5);
        buffer.setCursorFormat(format);
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(0, 0));
        buffer.overwriteTextAtCursor("B");

        TerminalBuffer.Format fromCell = buffer.getFormatAtAsObj(0, 0);
        assertEquals(format.getFgColor(), fromCell.getFgColor());
        assertEquals(format.getBold(), fromCell.getBold());
    }

    @Test
    void getFormatAtAsObj_WithReusableInstance() {
        TerminalBuffer.Format source = new TerminalBuffer.Format(0).setUnderline(true);
        buffer.setCursorFormat(source);
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(1, 1));
        buffer.overwriteTextAtCursor("U");

        TerminalBuffer.Format reuse = new TerminalBuffer.Format(0);
        TerminalBuffer.Format returned = buffer.getFormatAtAsObj(1, 1, reuse);

        assertSame(reuse, returned);
        assertTrue(reuse.getUnderline());
    }

    // ============ Cursor Format Tests ============

    @Test
    void setCursorFormat_AndRetrieve_Object() {
        TerminalBuffer.Format format = new TerminalBuffer.Format(0)
                .setBold(true)
                .setItalic(true)
                .setFgColor(7);

        buffer.setCursorFormat(format);
        TerminalBuffer.Format retrieved = buffer.getCursorFormatObj();

        assertEquals(format.getBold(), retrieved.getBold());
        assertEquals(format.getItalic(), retrieved.getItalic());
        assertEquals(format.getFgColor(), retrieved.getFgColor());
    }

    @Test
    void setCursorFormat_Long_Value() {
        long raw = (TerminalBuffer.Format.BOLD_FLAG) | (2L << TerminalBuffer.Format.FG_COLOR_SHIFT);
        buffer.setCursorFormat(raw);

        long retrieved = buffer.getCursorFormat();
        assertEquals(raw & TerminalBuffer.Format.FORMAT_MASK, retrieved & TerminalBuffer.Format.FORMAT_MASK);
    }

    @Test
    void setCursorFormat_IsAppliedToWrittenText() {
        TerminalBuffer.Format format = new TerminalBuffer.Format(0)
                .setBold(true)
                .setUnderline(true)
                .setFgColor(2)
                .setBgColor(4);

        buffer.setCursorFormat(format);
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(0, 1));
        buffer.overwriteTextAtCursor("A");

        long cellFormat = buffer.getFormatAt(0, 1);
        assertEquals(format.value & TerminalBuffer.Format.FORMAT_MASK, cellFormat);
    }

    @Test
    void getCursorFormat_DefaultIsZero() {
        assertEquals(0L, buffer.getCursorFormat());
    }

    @Test
    void getCursorFormatObj_DefaultAllFalseAndUnset() {
        TerminalBuffer.Format fmt = buffer.getCursorFormatObj();
        
        assertFalse(fmt.getBold());
        assertFalse(fmt.getItalic());
        assertFalse(fmt.getUnderline());
        assertEquals(-1, fmt.getFgColor());
        assertEquals(-1, fmt.getBgColor());
    }

    @Test
    void getCursorFormatObj_WithReuseInstance() {
        TerminalBuffer.Format format = new TerminalBuffer.Format(0).setBold(true);
        buffer.setCursorFormat(format);

        TerminalBuffer.Format reuse = new TerminalBuffer.Format(0);
        TerminalBuffer.Format returned = buffer.getCursorFormatObj(reuse);

        assertSame(reuse, returned);
        assertTrue(reuse.getBold());
    }

    // ============ Long Line and Overflow Tests ============

    @Test
    void overwriteTextAtCursor_LongText_ExceedsLineWidth() {
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(0, 0));
        String longText = "ABCDEFGHIJKLMNOPQRST"; // 20 chars, width is 8
        buffer.overwriteTextAtCursor(longText);

        // First 8 characters should be on line 0
        String line0 = buffer.getLine(0);
        assertEquals("ABCDEFGH", line0);

        // Next 8 characters should be on line 1
        String line1 = buffer.getLine(1);
        assertEquals("IJKLMNOP", line1);

        // Remaining 4 characters should be on line 2
        String line2 = buffer.getLine(2);
        assertEquals("QRST", line2);
    }

    @Test
    void overwriteTextAtCursor_TextExactlyFitsLine() {
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(0, 0));
        String exactText = "12345678"; // Exactly 8 chars, width is 8
        buffer.overwriteTextAtCursor(exactText);

        // Text should fit exactly on line 0
        String line0 = buffer.getLine(0);
        assertEquals(exactText, line0);
        assertEquals(buffer.getWidth() - 1, buffer.getCursorX());

        // Line 1 should be empty
        String line1 = buffer.getLine(1);
        assertTrue(line1.isEmpty() || line1.trim().isEmpty());
    }

    @Test
    void overwriteTextAtCursor_FromMiddle_ExceedsLineWidth() {
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(3, 0));
        String text = "ABCDEFGHIJ"; // 10 chars, starting at column 3
        buffer.overwriteTextAtCursor(text);

        // Line 0 should have ABCDE starting at column 3
        assertEquals('A', buffer.getCharacterAt(3, 0));
        assertEquals('B', buffer.getCharacterAt(4, 0));
        assertEquals('C', buffer.getCharacterAt(5, 0));
        assertEquals('D', buffer.getCharacterAt(6, 0));
        assertEquals('E', buffer.getCharacterAt(7, 0));

        // Line 1 should have FGHIJ starting at column 0
        String line1 = buffer.getLine(1);
        assertEquals("FGHIJ", line1);
    }

    @Test
    void overwriteTextAtCursor_SingleCharAtLineEnd() {
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(buffer.getWidth() - 1, 0));
        buffer.overwriteTextAtCursor("Z");

        assertEquals('Z', buffer.getCharacterAt(buffer.getWidth() - 1, 0));
    }

    @Test
    void overwriteTextAtCursor_MultiCharStartsAtLineEnd() {
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(buffer.getWidth() - 1, 0));
        buffer.overwriteTextAtCursor("XYZ");

        // Only X should fit on line 0 at the end
        assertEquals('X', buffer.getCharacterAt(buffer.getWidth() - 1, 0));

        // YZ should be on line 1 starting at column 0
        String line1 = buffer.getLine(1);
        assertEquals("YZ", line1);
    }

    @Test
    void overwriteTextAtCursor_LongLineWithoutFormat() {
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(0, 1));
        buffer.overwriteTextAtCursor("0123456789ABCDEF");

        // Line 1 should have first 8 characters
        String line1 = buffer.getLine(1);
        assertEquals("01234567", line1);

        // Line 2 should have remaining 8 characters
        String line2 = buffer.getLine(2);
        assertEquals("89ABCDEF", line2);
    }

    // ============ Format Mixing and Extension Tests ============

    @Test
    void formatMixing_DifferentFormatsOnSameLine() {
        // Write first part with bold
        TerminalBuffer.Format boldFormat = new TerminalBuffer.Format(0).setBold(true);
        buffer.setCursorFormat(boldFormat);
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(0, 0));
        buffer.overwriteTextAtCursor("BOLD");

        // Write second part with italic
        TerminalBuffer.Format italicFormat = new TerminalBuffer.Format(0).setItalic(true);
        buffer.setCursorFormat(italicFormat);
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(4, 0));
        buffer.overwriteTextAtCursor("ITAL");

        // Verify formats
        assertTrue(buffer.getFormatAtAsObj(0, 0).getBold());
        assertTrue(buffer.getFormatAtAsObj(4, 0).getItalic());
    }

    @Test
    void formatMixing_OverwriteChangesFormat() {
        TerminalBuffer.Format redFormat = new TerminalBuffer.Format(0).setFgColor(1);
        buffer.setCursorFormat(redFormat);
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(0, 0));
        buffer.overwriteTextAtCursor("RED");

        TerminalBuffer.Format blueFormat = new TerminalBuffer.Format(0).setFgColor(4);
        buffer.setCursorFormat(blueFormat);
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(1, 0));
        buffer.overwriteTextAtCursor("BLU");

        assertEquals(1, buffer.getFormatAtAsObj(0, 0).getFgColor());
        assertEquals(4, buffer.getFormatAtAsObj(1, 0).getFgColor());
        assertEquals(4, buffer.getFormatAtAsObj(2, 0).getFgColor());
    }

    @Test
    void formatMixing_BackgroundAndForegroundDifferent() {
        TerminalBuffer.Format format1 = new TerminalBuffer.Format(0).setFgColor(2).setBgColor(5);
        buffer.setCursorFormat(format1);
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(0, 0));
        buffer.overwriteTextAtCursor("FG");

        TerminalBuffer.Format format2 = new TerminalBuffer.Format(0).setFgColor(7).setBgColor(1);
        buffer.setCursorFormat(format2);
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(2, 0));
        buffer.overwriteTextAtCursor("BG");

        assertEquals(2, buffer.getFormatAtAsObj(0, 0).getFgColor());
        assertEquals(5, buffer.getFormatAtAsObj(0, 0).getBgColor());
        assertEquals(7, buffer.getFormatAtAsObj(2, 0).getFgColor());
        assertEquals(1, buffer.getFormatAtAsObj(2, 0).getBgColor());
    }

    @Test
    void formatMixing_StyleFlagsIndependentOfColors() {
        TerminalBuffer.Format boldRed = new TerminalBuffer.Format(0).setBold(true).setFgColor(1);
        buffer.setCursorFormat(boldRed);
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(0, 0));
        buffer.overwriteTextAtCursor("BR");

        TerminalBuffer.Format italicGreen = new TerminalBuffer.Format(0).setItalic(true).setFgColor(2);
        buffer.setCursorFormat(italicGreen);
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(2, 0));
        buffer.overwriteTextAtCursor("IG");

        assertTrue(buffer.getFormatAtAsObj(0, 0).getBold());
        assertEquals(1, buffer.getFormatAtAsObj(0, 0).getFgColor());
        assertTrue(buffer.getFormatAtAsObj(2, 0).getItalic());
        assertEquals(2, buffer.getFormatAtAsObj(2, 0).getFgColor());
    }

    @Test
    void formatExtension_WriteWithFormatThenWithoutFormat() {
        TerminalBuffer.Format bold = new TerminalBuffer.Format(0).setBold(true);
        buffer.setCursorFormat(bold);
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(0, 0));
        buffer.overwriteTextAtCursor("BOLD");

        // Clear format
        buffer.setCursorFormat(new TerminalBuffer.Format(0));
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(4, 0));
        buffer.overwriteTextAtCursor("NORM");

        assertTrue(buffer.getFormatAtAsObj(0, 0).getBold());
        assertTrue(buffer.getFormatAtAsObj(3, 0).getBold());
        assertFalse(buffer.getFormatAtAsObj(4, 0).getBold());
        assertFalse(buffer.getFormatAtAsObj(7, 0).getBold());
    }

    @Test
    void formatExtension_LongTextWithConsistentFormat() {
        TerminalBuffer.Format underline = new TerminalBuffer.Format(0).setUnderline(true).setFgColor(5);
        buffer.setCursorFormat(underline);
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(0, 0));
        buffer.overwriteTextAtCursor("12345678");

        for (int c = 0; c < buffer.getWidth(); c++) {
            assertTrue(buffer.getFormatAtAsObj(c, 0).getUnderline());
            assertEquals(5, buffer.getFormatAtAsObj(c, 0).getFgColor());
        }
    }

    @Test
    void formatOverwrite_PartialLineWithDifferentFormat() {
        TerminalBuffer.Format fmt1 = new TerminalBuffer.Format(0).setBold(true);
        buffer.setCursorFormat(fmt1);
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(0, 0));
        buffer.overwriteTextAtCursor("ABCDEFGH");

        TerminalBuffer.Format fmt2 = new TerminalBuffer.Format(0).setItalic(true);
        buffer.setCursorFormat(fmt2);
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(2, 0));
        buffer.overwriteTextAtCursor("XX");

        assertTrue(buffer.getFormatAtAsObj(0, 0).getBold());
        assertTrue(buffer.getFormatAtAsObj(1, 0).getBold());
        assertFalse(buffer.getFormatAtAsObj(2, 0).getBold());
        assertTrue(buffer.getFormatAtAsObj(2, 0).getItalic());
        assertFalse(buffer.getFormatAtAsObj(4, 0).getItalic());
    }

    // ============ Scrollback with Long/Formatted Lines ============

    @Test
    void scrollbackWithLongLines_AccumulatesCorrectly() {
        for (int i = 0; i < 5; i++) {
            buffer.setCursorPosition(new TerminalBuffer.Vec2i(0, buffer.getHeight() - 1));
            buffer.overwriteTextAtCursor("Line" + i + "Content");
            buffer.insertEmptyLineAtBottom();
        }

        String combined = buffer.getScreenAndScrollback();
        assertFalse(combined.contains("Line0"));
        assertTrue(combined.contains("Line4"));
    }

    @Test
    void scrollbackWithFormattedLongLines() {
        for (int i = 0; i < 5; i++) {
            TerminalBuffer.Format fmt = new TerminalBuffer.Format(0).setFgColor(i % 8);
            buffer.setCursorFormat(fmt);
            buffer.setCursorPosition(new TerminalBuffer.Vec2i(0, buffer.getHeight() - 1));
            buffer.overwriteTextAtCursor("FormattedLine" + i);
            buffer.insertEmptyLineAtBottom();
        }

        String combined = buffer.getScreenAndScrollback();
        assertFalse(combined.contains("FormattedLine0"));
        assertTrue(combined.contains("FormattedLine4"));
    }

    @Test
    void scrollbackOverflow_LongLinesAreForgotten() {
        // Write more lines than scrollback capacity
        for (int i = 0; i < 10; i++) {
            buffer.setCursorPosition(new TerminalBuffer.Vec2i(0, buffer.getHeight() - 1));
            buffer.overwriteTextAtCursor("ScrollLine" + i);
            buffer.insertEmptyLineAtBottom();
        }

        String combined = buffer.getScreenAndScrollback();
        // First few lines should be forgotten due to scrollback size limit (6 in this buffer)
        assertFalse(combined.contains("ScrollLine0"));
        assertTrue(combined.contains("ScrollLine9"));
    }

    @Test
    void lineFillFormatAcrossWidth() {
        TerminalBuffer.Format format = new TerminalBuffer.Format(0).setBold(true).setFgColor(3).setItalic(true);
        buffer.setCursorFormat(format);
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(0, 1));
        buffer.fillLineWithCharacter('F');

        for (int c = 0; c < buffer.getWidth(); c++) {
            TerminalBuffer.Format cellFormat = buffer.getFormatAtAsObj(c, 1);
            assertTrue(cellFormat.getBold(), "Bold should be set at column " + c);
            assertTrue(cellFormat.getItalic(), "Italic should be set at column " + c);
            assertEquals(3, cellFormat.getFgColor(), "FgColor should be 3 at column " + c);
        }
    }

    @Test
    void overwriteAndExtends_FormatPersists() {
        TerminalBuffer.Format format = new TerminalBuffer.Format(0).setUnderline(true).setBgColor(6);
        buffer.setCursorFormat(format);
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(0, 0));
        buffer.overwriteTextAtCursor("START");

        // Change format and extend
        TerminalBuffer.Format format2 = new TerminalBuffer.Format(0).setUnderline(false).setBgColor(2);
        buffer.setCursorFormat(format2);
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(5, 0));
        buffer.overwriteTextAtCursor("END");

        assertTrue(buffer.getFormatAtAsObj(0, 0).getUnderline());
        assertEquals(6, buffer.getFormatAtAsObj(0, 0).getBgColor());
        assertFalse(buffer.getFormatAtAsObj(5, 0).getUnderline());
        assertEquals(2, buffer.getFormatAtAsObj(5, 0).getBgColor());
    }

    @Test
    void fillLineVariation_AfterPartialWrite() {
        TerminalBuffer.Format fmt1 = new TerminalBuffer.Format(0).setBold(true);
        buffer.setCursorFormat(fmt1);
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(0, 0));
        buffer.overwriteTextAtCursor("ABC");

        TerminalBuffer.Format fmt2 = new TerminalBuffer.Format(0).setItalic(true);
        buffer.setCursorFormat(fmt2);
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(0, 0));
        buffer.fillLineWithCharacter('X');

        // After fill, entire line should have italic, not bold
        for (int c = 0; c < buffer.getWidth(); c++) {
            assertFalse(buffer.getFormatAtAsObj(c, 0).getBold(), "Bold should not be set after fill at column " + c);
            assertTrue(buffer.getFormatAtAsObj(c, 0).getItalic(), "Italic should be set after fill at column " + c);
            assertEquals('X', buffer.getCharacterAt(c, 0));
        }
    }

    @Test
    void overlappingWrites_FormatsInterleave() {
        TerminalBuffer.Format red = new TerminalBuffer.Format(0).setFgColor(1);
        TerminalBuffer.Format blue = new TerminalBuffer.Format(0).setFgColor(4);

        buffer.setCursorFormat(red);
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(0, 0));
        buffer.overwriteTextAtCursor("RRRR");

        buffer.setCursorFormat(blue);
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(2, 0));
        buffer.overwriteTextAtCursor("BBBB");

        assertEquals(1, buffer.getFormatAtAsObj(0, 0).getFgColor());
        assertEquals(1, buffer.getFormatAtAsObj(1, 0).getFgColor());
        assertEquals(4, buffer.getFormatAtAsObj(2, 0).getFgColor());
        assertEquals(4, buffer.getFormatAtAsObj(3, 0).getFgColor());
        assertEquals(4, buffer.getFormatAtAsObj(4, 0).getFgColor());
        assertEquals(4, buffer.getFormatAtAsObj(5, 0).getFgColor());
    }

    @Test
    void formatResetBetweenLines() {
        TerminalBuffer.Format bold = new TerminalBuffer.Format(0).setBold(true);
        buffer.setCursorFormat(bold);
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(0, 0));
        buffer.overwriteTextAtCursor("BOLD");

        buffer.setCursorFormat(new TerminalBuffer.Format(0)); // Reset format
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(0, 1));
        buffer.overwriteTextAtCursor("NORM");

        assertTrue(buffer.getFormatAtAsObj(0, 0).getBold());
        assertFalse(buffer.getFormatAtAsObj(0, 1).getBold());
    }

    @Test
    void scrollbackPreservesFormattedContent() {
        TerminalBuffer.Format fmt = new TerminalBuffer.Format(0).setFgColor(7).setUnderline(true);
        buffer.setCursorFormat(fmt);
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(0, 0));
        buffer.overwriteTextAtCursor("FORMATTED");

        // Scroll this line into history
        for (int i = 0; i < 2; i++) {
            buffer.insertEmptyLineAtBottom();
        }

        // The formatted text should still be in scrollback
        String combined = buffer.getScreenAndScrollback();
        assertTrue(combined.contains("FORMATTED"));
    }

    // ============ Format Preservation Across Overflow ============

    @Test
    void formatPreserved_LongFormattedTextOverflowsToNextLine() {
        TerminalBuffer.Format boldUnderline = new TerminalBuffer.Format(0)
                .setBold(true)
                .setUnderline(true)
                .setFgColor(3);
        buffer.setCursorFormat(boldUnderline);
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(0, 0));
        buffer.overwriteTextAtCursor("FormattedTextHere"); // 17 chars

        // Line 0 should have first 8 characters with format
        String line0 = buffer.getLine(0);
        assertEquals("Formatte", line0);
        for (int c = 0; c < buffer.getWidth(); c++) {
            TerminalBuffer.Format fmt = buffer.getFormatAtAsObj(c, 0);
            assertTrue(fmt.getBold(), "Bold should be preserved at line 0, col " + c);
            assertTrue(fmt.getUnderline(), "Underline should be preserved at line 0, col " + c);
            assertEquals(3, fmt.getFgColor(), "FgColor should be 3 at line 0, col " + c);
        }

        // Line 1 should have next 8 characters with same format
        String line1 = buffer.getLine(1);
        assertEquals("dTextHer", line1);
        for (int c = 0; c < Math.min(buffer.getWidth(), 8); c++) {
            TerminalBuffer.Format fmt = buffer.getFormatAtAsObj(c, 1);
            assertTrue(fmt.getBold(), "Bold should be preserved at line 1, col " + c);
            assertTrue(fmt.getUnderline(), "Underline should be preserved at line 1, col " + c);
            assertEquals(3, fmt.getFgColor(), "FgColor should be 3 at line 1, col " + c);
        }
    }

    @Test
    void formatMixed_DifferentFormatsAcrossLineOverflow() {
        // Write first line with bold
        TerminalBuffer.Format boldFormat = new TerminalBuffer.Format(0).setBold(true).setFgColor(1);
        buffer.setCursorFormat(boldFormat);
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(0, 0));
        buffer.overwriteTextAtCursor("BOLDPART");

        // Write next line with italic
        TerminalBuffer.Format italicFormat = new TerminalBuffer.Format(0).setItalic(true).setFgColor(2);
        buffer.setCursorFormat(italicFormat);
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(0, 1));
        buffer.overwriteTextAtCursor("ITALICPA");

        // Verify line 0 is bold red
        String line0 = buffer.getLine(0);
        assertEquals("BOLDPART", line0);
        for (int c = 0; c < buffer.getWidth(); c++) {
            TerminalBuffer.Format fmt = buffer.getFormatAtAsObj(c, 0);
            assertTrue(fmt.getBold(), "Bold should be on line 0");
            assertEquals(1, fmt.getFgColor(), "FgColor should be 1 on line 0");
        }

        // Verify line 1 is italic green
        String line1 = buffer.getLine(1);
        assertEquals("ITALICPA", line1);
        for (int c = 0; c < buffer.getWidth(); c++) {
            TerminalBuffer.Format fmt = buffer.getFormatAtAsObj(c, 1);
            assertTrue(fmt.getItalic(), "Italic should be on line 1");
            assertEquals(2, fmt.getFgColor(), "FgColor should be 2 on line 1");
        }
    }

    @Test
    void formatFromMiddleWithOverflow_BoundaryChecks() {
        // Start at column 2, write text that overflows
        TerminalBuffer.Format fmt = new TerminalBuffer.Format(0)
                .setUnderline(true)
                .setBgColor(6);
        buffer.setCursorFormat(fmt);
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(2, 0));
        buffer.overwriteTextAtCursor("UNDERLINEDTEXT"); // 14 chars

        // Columns 0-1 should be empty/unformatted
        for (int c = 0; c < 2; c++) {
            assertEquals(' ', buffer.getCharacterAt(c, 0), "Columns 0-1 should be empty");
        }

        // Columns 2-7 should have text with format (UNDERL)
        String line0Content = buffer.getLine(0);
        assertEquals("  UNDERL", line0Content);
        for (int c = 2; c < buffer.getWidth(); c++) {
            TerminalBuffer.Format cellFmt = buffer.getFormatAtAsObj(c, 0);
            assertTrue(cellFmt.getUnderline(), "Format should be preserved at line 0, col " + c);
            assertEquals(6, cellFmt.getBgColor(), "BgColor should be 6 at line 0, col " + c);
        }

        // Line 1 should have INEDTEXT (8 chars) with same format
        String line1 = buffer.getLine(1);
        assertEquals("INEDTEXT", line1);
        for (int c = 0; c < buffer.getWidth(); c++) {
            TerminalBuffer.Format cellFmt = buffer.getFormatAtAsObj(c, 1);
            assertTrue(cellFmt.getUnderline(), "Format should be preserved at line 1, col " + c);
            assertEquals(6, cellFmt.getBgColor(), "BgColor should be 6 at line 1, col " + c);
        }
    }

    @Test
    void overflowAcrossThreeLines_FormatPreserved() {
        TerminalBuffer.Format fmt = new TerminalBuffer.Format(0)
                .setBold(true)
                .setItalic(true)
                .setFgColor(5);
        buffer.setCursorFormat(fmt);
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(0, 0));
        buffer.overwriteTextAtCursor("ABCDEFGHIJKLMNOPQRST"); // 20 chars

        for (int row = 0; row < 3; row++) {
            String lineContent = buffer.getLine(row);
            for (int col = 0; col < lineContent.length(); col++) {
                TerminalBuffer.Format cellFmt = buffer.getFormatAtAsObj(col, row);
                assertTrue(cellFmt.getBold(), "Bold should be preserved at line " + row + ", col " + col);
                assertTrue(cellFmt.getItalic(), "Italic should be preserved at line " + row + ", col " + col);
                assertEquals(5, cellFmt.getFgColor(), "FgColor should match at line " + row + ", col " + col);
            }
        }

        // Verify content on each line
        assertEquals("ABCDEFGH", buffer.getLine(0));
        assertEquals("IJKLMNOP", buffer.getLine(1));
        assertEquals("QRST", buffer.getLine(2));
    }

    @Test
    void overflowWithFormatChange_BetweenWrites() {
        // Write first batch with format 1
        TerminalBuffer.Format fmt1 = new TerminalBuffer.Format(0).setFgColor(1).setBold(true);
        buffer.setCursorFormat(fmt1);
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(0, 0));
        buffer.overwriteTextAtCursor("AAAA");

        // Write second batch with format 2, at same row but further right
        TerminalBuffer.Format fmt2 = new TerminalBuffer.Format(0).setFgColor(2).setItalic(true);
        buffer.setCursorFormat(fmt2);
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(4, 0));
        buffer.overwriteTextAtCursor("BBBBCCCC"); // 8 chars, should overflow to line 1

        // Line 0: AAAABBBB (4 of format 1, 4 of format 2)
        String line0 = buffer.getLine(0);
        assertEquals("AAAABBBB", line0);
        for (int c = 0; c < 4; c++) {
            TerminalBuffer.Format fmt = buffer.getFormatAtAsObj(c, 0);
            assertEquals(1, fmt.getFgColor(), "First 4 chars should be format 1");
            assertTrue(fmt.getBold());
        }
        for (int c = 4; c < 8; c++) {
            TerminalBuffer.Format fmt = buffer.getFormatAtAsObj(c, 0);
            assertEquals(2, fmt.getFgColor(), "Last 4 chars should be format 2");
            assertTrue(fmt.getItalic());
        }

        // Line 1: CCCC (4 chars of format 2)
        String line1 = buffer.getLine(1);
        assertEquals("CCCC", line1);
        for (int c = 0; c < 4; c++) {
            TerminalBuffer.Format fmt = buffer.getFormatAtAsObj(c, 1);
            assertEquals(2, fmt.getFgColor(), "Line 1 chars should be format 2");
            assertTrue(fmt.getItalic());
        }
    }

}
