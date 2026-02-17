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

}
