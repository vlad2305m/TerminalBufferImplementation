import com.vlad2305m.TerminalBuffer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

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
            assertEquals('x', buffer.getCharacterAt(1, c));
        }
    }

    @Test
    void fillLineWithCharacter_EmptyString_ClearsLine() {
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(0, 2));
        buffer.fillLineWithCharacter('y');
        buffer.fillLineWithCharacter("");

        for (int c = 0; c < buffer.getWidth(); c++) {
            assertEquals(' ', buffer.getCharacterAt(2, c));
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

        assertEquals('a', buffer.getCharacterAt(0, 1));
        assertEquals('b', buffer.getCharacterAt(0, 2));
        assertEquals('c', buffer.getCharacterAt(0, 3));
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
                assertEquals(' ', buffer.getCharacterAt(r, c));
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
                assertEquals(' ', buffer.getCharacterAt(r, c));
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

    @Test
    void formatFlags_BoldItalicUnderline_Roundtrip() {
        TerminalBuffer.Format format = new TerminalBuffer.Format(0)
                .setBold(true)
                .setItalic(true)
                .setUnderline(true);

        assertTrue(format.getBold());
        assertTrue(format.getItalic());
        assertTrue(format.getUnderline());

        format.setBold(false).setItalic(false).setUnderline(false);
        assertFalse(format.getBold());
        assertFalse(format.getItalic());
        assertFalse(format.getUnderline());
    }

    @Test
    void formatColors_Foreground_Roundtrip() {
        TerminalBuffer.Format format = new TerminalBuffer.Format(0).setFgColor(5);
        assertEquals(5, format.getFgColor());

        format.resetFgColor();
        assertEquals(-1, format.getFgColor());
    }

    @Test
    void formatColors_Background_Roundtrip() {
        TerminalBuffer.Format format = new TerminalBuffer.Format(0).setBgColor(3);
        assertEquals(3, format.getBgColor());

        format.resetBgColor();
        assertEquals(-1, format.getBgColor());
    }

    @Test
    void formatColors_RejectOutOfRangeValues() {
        TerminalBuffer.Format format = new TerminalBuffer.Format(0);
        assertThrows(IllegalArgumentException.class, () -> format.setFgColor(-2));
        assertThrows(IllegalArgumentException.class, () -> format.setFgColor(16));
        assertThrows(IllegalArgumentException.class, () -> format.setBgColor(-2));
        assertThrows(IllegalArgumentException.class, () -> format.setBgColor(16));
    }

    @Test
    void cursorFormat_IsAppliedToWrittenCells() {
        TerminalBuffer.Format format = new TerminalBuffer.Format(0)
                .setBold(true)
                .setUnderline(true)
                .setFgColor(2)
                .setBgColor(4);

        buffer.setCursorFormat(format);
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(0, 1));
        buffer.overwriteTextAtCursor("A");

        long cellFormat = buffer.getFormatAt(1, 0);
        assertEquals(format.value & TerminalBuffer.Format.FORMAT_MASK, cellFormat);
    }

    @Test
    void getFormatAtAsObj_ReturnsCellFormat() {
        TerminalBuffer.Format format = new TerminalBuffer.Format(0).setBold(true);
        buffer.setCursorFormat(format);
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(0, 0));
        buffer.overwriteTextAtCursor("B");

        TerminalBuffer.Format fromCell = buffer.getFormatAtAsObj(0, 0);
        assertTrue(fromCell.getBold());
    }

    @Test
    void setCursorFormat_LongMasksNonFormatBits() {
        long raw = -1L;
        buffer.setCursorFormat(raw);

        assertEquals(TerminalBuffer.Format.FORMAT_MASK, buffer.getCursorFormat());
    }

    @Test
    void setCursorFormat_ObjectCopiesValue() {
        TerminalBuffer.Format format = new TerminalBuffer.Format(0).setItalic(true);
        buffer.setCursorFormat(format);

        assertTrue(buffer.getCursorFormatObj().getItalic());
    }

    @Test
    void getCursorFormatObj_ReuseVariantPopulatesProvidedInstance() {
        TerminalBuffer.Format source = new TerminalBuffer.Format(0).setUnderline(true);
        buffer.setCursorFormat(source);

        TerminalBuffer.Format reuse = new TerminalBuffer.Format(0);
        TerminalBuffer.Format returned = buffer.getCursorFormatObj(reuse);

        assertSame(reuse, returned);
        assertTrue(reuse.getUnderline());
    }

    @Test
    void writingPastScreenBottom_UsesScrollback() {
        for (int i = 0; i < 10; i++) {
            buffer.setCursorPosition(new TerminalBuffer.Vec2i(0, buffer.getHeight() - 1));
            buffer.overwriteTextAtCursor("R" + i);
            buffer.insertEmptyLineAtBottom();
        }

        assertTrue(buffer.getMinRowWithData() < 0);
        assertFalse(buffer.getScreenAndScrollback().contains("R0"));
        assertTrue(buffer.getScreenAndScrollback().contains("R1"));
    }

    @Test
    void wideCharacter_WriteAndRead() {
        String emoji = "🙂";
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(0, 0));
        buffer.overwriteTextAtCursor(emoji);

        assertEquals(emoji.codePointAt(0), buffer.getCharacterAt(0, 0));
    }

    
}
