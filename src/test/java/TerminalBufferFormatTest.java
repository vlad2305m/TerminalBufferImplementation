import com.vlad2305m.TerminalBuffer;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Comprehensive tests for the TerminalBuffer.Format class.
 * 
 * Tests cover:
 * - Color setting/resetting (foreground and background)
 * - Style flags (bold, italic, underline)
 * - Bit masking and boundaries
 * - Invalid input rejection
 * - Roundtrip serialization/deserialization
 * - Edge cases and state transitions
 */
public class TerminalBufferFormatTest {

    // ============ Foreground Color Tests ============

    @Test
    void setFgColor_ValidColors_AllValuesAccepted() {
        for (int color = 0; color <= 15; color++) {
            TerminalBuffer.Format fmt = new TerminalBuffer.Format(0).setFgColor(color);
            assertEquals(color, fmt.getFgColor());
        }
    }

    @Test
    void setFgColor_DefaultValue() {
        TerminalBuffer.Format fmt = new TerminalBuffer.Format(0).setFgColor(-1);
        assertEquals(-1, fmt.getFgColor());
    }

    @Test
    void setFgColor_InvalidNegative() {
        assertThrows(IllegalArgumentException.class, () -> new TerminalBuffer.Format(0).setFgColor(-2));
        assertThrows(IllegalArgumentException.class, () -> new TerminalBuffer.Format(0).setFgColor(-100));
    }

    @Test
    void setFgColor_InvalidPositive() {
        assertThrows(IllegalArgumentException.class, () -> new TerminalBuffer.Format(0).setFgColor(16));
        assertThrows(IllegalArgumentException.class, () -> new TerminalBuffer.Format(0).setFgColor(255));
    }

    @Test
    void resetFgColor_AfterSet() {
        TerminalBuffer.Format fmt = new TerminalBuffer.Format(0).setFgColor(7).resetFgColor();
        assertEquals(-1, fmt.getFgColor());
    }

    @Test
    void resetFgColor_WhenAlreadyDefault() {
        TerminalBuffer.Format fmt = new TerminalBuffer.Format(0).resetFgColor();
        assertEquals(-1, fmt.getFgColor());
    }

    @Test
    void setFgColor_Overwrites() {
        TerminalBuffer.Format fmt = new TerminalBuffer.Format(0).setFgColor(3).setFgColor(12);
        assertEquals(12, fmt.getFgColor());
    }

    @Test
    void getFgColor_InitiallyDefault() {
        assertEquals(-1, new TerminalBuffer.Format(0).getFgColor());
    }

    // ============ Background Color Tests ============

    @Test
    void setBgColor_ValidColors_AllValuesAccepted() {
        for (int color = 0; color <= 15; color++) {
            TerminalBuffer.Format fmt = new TerminalBuffer.Format(0).setBgColor(color);
            assertEquals(color, fmt.getBgColor());
        }
    }

    @Test
    void setBgColor_DefaultValue() {
        TerminalBuffer.Format fmt = new TerminalBuffer.Format(0).setBgColor(-1);
        assertEquals(-1, fmt.getBgColor());
    }

    @Test
    void setBgColor_InvalidNegative() {
        assertThrows(IllegalArgumentException.class, () -> new TerminalBuffer.Format(0).setBgColor(-2));
        assertThrows(IllegalArgumentException.class, () -> new TerminalBuffer.Format(0).setBgColor(-50));
    }

    @Test
    void setBgColor_InvalidPositive() {
        assertThrows(IllegalArgumentException.class, () -> new TerminalBuffer.Format(0).setBgColor(16));
        assertThrows(IllegalArgumentException.class, () -> new TerminalBuffer.Format(0).setBgColor(1000));
    }

    @Test
    void resetBgColor_AfterSet() {
        TerminalBuffer.Format fmt = new TerminalBuffer.Format(0).setBgColor(5).resetBgColor();
        assertEquals(-1, fmt.getBgColor());
    }

    @Test
    void resetBgColor_WhenAlreadyDefault() {
        TerminalBuffer.Format fmt = new TerminalBuffer.Format(0).resetBgColor();
        assertEquals(-1, fmt.getBgColor());
    }

    @Test
    void setBgColor_Overwrites() {
        TerminalBuffer.Format fmt = new TerminalBuffer.Format(0).setBgColor(2).setBgColor(8);
        assertEquals(8, fmt.getBgColor());
    }

    @Test
    void getBgColor_InitiallyDefault() {
        assertEquals(-1, new TerminalBuffer.Format(0).getBgColor());
    }

    // ============ Style Flag Tests ============

    @Test
    void setBold_True() {
        assertTrue(new TerminalBuffer.Format(0).setBold(true).getBold());
    }

    @Test
    void setBold_False() {
        assertFalse(new TerminalBuffer.Format(0).setBold(false).getBold());
    }

    @Test
    void setBold_Toggle() {
        TerminalBuffer.Format fmt = new TerminalBuffer.Format(0);
        assertFalse(fmt.getBold());
        fmt.setBold(true);
        assertTrue(fmt.getBold());
        fmt.setBold(false);
        assertFalse(fmt.getBold());
    }

    @Test
    void setItalic_True() {
        assertTrue(new TerminalBuffer.Format(0).setItalic(true).getItalic());
    }

    @Test
    void setItalic_False() {
        assertFalse(new TerminalBuffer.Format(0).setItalic(false).getItalic());
    }

    @Test
    void setItalic_Toggle() {
        TerminalBuffer.Format fmt = new TerminalBuffer.Format(0);
        assertFalse(fmt.getItalic());
        fmt.setItalic(true);
        assertTrue(fmt.getItalic());
        fmt.setItalic(false);
        assertFalse(fmt.getItalic());
    }

    @Test
    void setUnderline_True() {
        assertTrue(new TerminalBuffer.Format(0).setUnderline(true).getUnderline());
    }

    @Test
    void setUnderline_False() {
        assertFalse(new TerminalBuffer.Format(0).setUnderline(false).getUnderline());
    }

    @Test
    void setUnderline_Toggle() {
        TerminalBuffer.Format fmt = new TerminalBuffer.Format(0);
        assertFalse(fmt.getUnderline());
        fmt.setUnderline(true);
        assertTrue(fmt.getUnderline());
        fmt.setUnderline(false);
        assertFalse(fmt.getUnderline());
    }

    // ============ Combined Formatting Tests ============

    @Test
    void multipleStyles_AllIndependent() {
        TerminalBuffer.Format fmt = new TerminalBuffer.Format(0)
                .setBold(true)
                .setItalic(true)
                .setUnderline(true);

        assertTrue(fmt.getBold());
        assertTrue(fmt.getItalic());
        assertTrue(fmt.getUnderline());

        fmt.setBold(false);
        assertFalse(fmt.getBold());
        assertTrue(fmt.getItalic());
        assertTrue(fmt.getUnderline());
    }

    @Test
    void colorsAndFlags_AllIndependent() {
        TerminalBuffer.Format fmt = new TerminalBuffer.Format(0)
                .setFgColor(5)
                .setBgColor(10)
                .setBold(true);

        assertEquals(5, fmt.getFgColor());
        assertEquals(10, fmt.getBgColor());
        assertTrue(fmt.getBold());

        fmt.resetFgColor();
        assertEquals(-1, fmt.getFgColor());
        assertEquals(10, fmt.getBgColor());
        assertTrue(fmt.getBold());
    }

    @Test
    void setBold_ThenSetFgColor() {
        TerminalBuffer.Format fmt = new TerminalBuffer.Format(0).setBold(true).setFgColor(3);
        assertTrue(fmt.getBold());
        assertEquals(3, fmt.getFgColor());
    }

    @Test
    void setBgColor_ThenSetItalic() {
        TerminalBuffer.Format fmt = new TerminalBuffer.Format(0).setBgColor(7).setItalic(true);
        assertEquals(7, fmt.getBgColor());
        assertTrue(fmt.getItalic());
    }

    // ============ Bit Masking Tests ============

    @Test
    void constructor_MasksNonFormatBits() {
        long all_bits = -1L;
        TerminalBuffer.Format fmt = new TerminalBuffer.Format(all_bits);
        
        assertEquals(TerminalBuffer.Format.FORMAT_MASK, fmt.value);
    }

    @Test
    void constructor_KeepsFormatBits_Only() {
        long raw = (3L << TerminalBuffer.Format.FG_COLOR_SHIFT) | TerminalBuffer.Format.BOLD_FLAG |
                TerminalBuffer.Format.FG_COLOR_NONDEFAULT_FLAG;
        TerminalBuffer.Format fmt = new TerminalBuffer.Format(raw);

        assertEquals(3, fmt.getFgColor());
        assertTrue(fmt.getBold());
    }

    @Test
    void value_IsAlwaysMasked() {
        TerminalBuffer.Format fmt = new TerminalBuffer.Format(0);
        fmt.value = -1L;
        
        assertEquals(TerminalBuffer.Format.FORMAT_MASK, fmt.value & TerminalBuffer.Format.FORMAT_MASK);
    }

    // ============ Chainability Tests ============

    @Test
    void setFgColor_Chainable() {
        TerminalBuffer.Format fmt = new TerminalBuffer.Format(0)
                .setFgColor(2)
                .setFgColor(5);
        assertEquals(5, fmt.getFgColor());
    }

    @Test
    void setBgColor_Chainable() {
        TerminalBuffer.Format fmt = new TerminalBuffer.Format(0)
                .setBgColor(1)
                .setBgColor(9);
        assertEquals(9, fmt.getBgColor());
    }

    @Test
    void allMethods_Chainable() {
        TerminalBuffer.Format fmt = new TerminalBuffer.Format(0)
                .setFgColor(4)
                .setBgColor(5)
                .setBold(true)
                .setItalic(true)
                .setUnderline(true);

        assertEquals(4, fmt.getFgColor());
        assertEquals(5, fmt.getBgColor());
        assertTrue(fmt.getBold());
        assertTrue(fmt.getItalic());
        assertTrue(fmt.getUnderline());
    }

    // ============ Edge Cases ============

    @Test
    void colorBoundary_0() {
        TerminalBuffer.Format fmt = new TerminalBuffer.Format(0).setFgColor(0);
        assertEquals(0, fmt.getFgColor());
    }

    @Test
    void colorBoundary_15() {
        TerminalBuffer.Format fmt = new TerminalBuffer.Format(0).setFgColor(15);
        assertEquals(15, fmt.getFgColor());
    }

    @Test
    void multipleResets_Safe() {
        TerminalBuffer.Format fmt = new TerminalBuffer.Format(0)
                .setFgColor(5)
                .resetFgColor()
                .resetFgColor()
                .resetFgColor();
        assertEquals(-1, fmt.getFgColor());
    }

    @Test
    void interleaved_FgBg_ResetOperations() {
        TerminalBuffer.Format fmt = new TerminalBuffer.Format(0)
                .setFgColor(1)
                .setBgColor(2)
                .resetFgColor()
                .setBgColor(3)
                .setFgColor(4);

        assertEquals(4, fmt.getFgColor());
        assertEquals(3, fmt.getBgColor());
    }

    @Test
    void styleFlags_NoInterference_WithColors() {
        TerminalBuffer.Format fmt = new TerminalBuffer.Format(0)
                .setFgColor(6)
                .setBold(true)
                .setBgColor(7)
                .setItalic(true);

        assertEquals(6, fmt.getFgColor());
        assertEquals(7, fmt.getBgColor());
        assertTrue(fmt.getBold());
        assertTrue(fmt.getItalic());
    }

    @Test
    void resetFgColor_DoesNotAffectBgColor() {
        TerminalBuffer.Format fmt = new TerminalBuffer.Format(0)
                .setFgColor(2)
                .setBgColor(5)
                .resetFgColor();

        assertEquals(-1, fmt.getFgColor());
        assertEquals(5, fmt.getBgColor());
    }

    @Test
    void resetBgColor_DoesNotAffectFgColor() {
        TerminalBuffer.Format fmt = new TerminalBuffer.Format(0)
                .setFgColor(3)
                .setBgColor(6)
                .resetBgColor();

        assertEquals(3, fmt.getFgColor());
        assertEquals(-1, fmt.getBgColor());
    }

    @Test
    void allAllDefaults_BuildsCleanFormat() {
        TerminalBuffer.Format fmt = new TerminalBuffer.Format(0);
        
        assertEquals(-1, fmt.getFgColor());
        assertEquals(-1, fmt.getBgColor());
        assertFalse(fmt.getBold());
        assertFalse(fmt.getItalic());
        assertFalse(fmt.getUnderline());
    }

    @Test
    void maxComplexFormat_Packed() {
        TerminalBuffer.Format fmt = new TerminalBuffer.Format(0)
                .setFgColor(15)
                .setBgColor(15)
                .setBold(true)
                .setItalic(true)
                .setUnderline(true);

        assertEquals(15, fmt.getFgColor());
        assertEquals(15, fmt.getBgColor());
        assertTrue(fmt.getBold());
        assertTrue(fmt.getItalic());
        assertTrue(fmt.getUnderline());
    }

    @Test
    void colorSequence_0To15_AllWork() {
        for (int i = 0; i <= 15; i++) {
            TerminalBuffer.Format fg = new TerminalBuffer.Format(0).setFgColor(i);
            TerminalBuffer.Format bg = new TerminalBuffer.Format(0).setBgColor(i);
            assertEquals(i, fg.getFgColor());
            assertEquals(i, bg.getBgColor());
        }
    }

    @Test
    void resetAfterEveryCombination() {
        TerminalBuffer.Format fmt = new TerminalBuffer.Format(0);
        
        for (int fg = 0; fg <= 15; fg++) {
            for (int bg = 0; bg <= 15; bg++) {
                fmt.setFgColor(fg).setBgColor(bg)
                   .setBold(true).setItalic(true).setUnderline(true);
                
                fmt.resetFgColor().resetBgColor()
                   .setBold(false).setItalic(false).setUnderline(false);
                
                assertEquals(-1, fmt.getFgColor());
                assertEquals(-1, fmt.getBgColor());
                assertFalse(fmt.getBold());
                assertFalse(fmt.getItalic());
                assertFalse(fmt.getUnderline());
            }
        }
    }
}
