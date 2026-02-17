import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import com.vlad2305m.TerminalBuffer;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Comprehensive tests for cursor functionality in TerminalBuffer.
 * 
 * Tests cover:
 * - Basic cursor position getters and setters
 * - Coordinate clamping at boundaries
 * - Cursor movement operations
 * - Throw vs. clamp error handling modes
 * - Vec2i position record operations
 * - Edge cases and boundary conditions
 */
public class TerminalBufferCursorTest {
    private TerminalBuffer buffer;
    
    @BeforeEach
    void setUp() {
        TerminalBuffer.DEFAULT_THROW = true;
        buffer = new TerminalBuffer(10, 20, 0);
    }

    // ============ Basic Getters Tests ============

    @Test
    void testGetCursorX_InitialZero() {
        assertEquals(0, buffer.getCursorX());
    }

    @Test
    void testGetCursorY_InitialZero() {
        assertEquals(0, buffer.getCursorY());
    }

    @Test
    void testGetCursorPosition_InitialZero() {
        var pos = buffer.getCursorPosition();
        assertEquals(0, pos.x());
        assertEquals(0, pos.y());
    }

    // ============ Basic Setters Tests ============

    @Test
    void testSetCursorX_ValidPosition() {
        int result = buffer.setCursorX(5);
        assertEquals(5, result);
        assertEquals(5, buffer.getCursorX());
    }

    @Test
    void testSetCursorY_ValidPosition() {
        int result = buffer.setCursorY(10);
        assertEquals(10, result);
        assertEquals(10, buffer.getCursorY());
    }

    @Test
    void testSetCursorPosition_ValidPosition() {
        var pos = new TerminalBuffer.Vec2i(3, 7);
        var result = buffer.setCursorPosition(pos);
        assertEquals(3, result.x());
        assertEquals(7, result.y());
        assertEquals(3, buffer.getCursorX());
        assertEquals(7, buffer.getCursorY());
    }

    // ============ Boundary Tests - Valid Bounds ============

    @Test
    void testSetCursorX_MinBoundary() {
        int result = buffer.setCursorX(0);
        assertEquals(0, result);
        assertEquals(0, buffer.getCursorX());
    }

    @Test
    void testSetCursorX_MaxBoundary() {
        int result = buffer.setCursorX(9);
        assertEquals(9, result);
        assertEquals(9, buffer.getCursorX());
    }

    @Test
    void testSetCursorY_MinBoundary() {
        int result = buffer.setCursorY(0);
        assertEquals(0, result);
        assertEquals(0, buffer.getCursorY());
    }

    @Test
    void testSetCursorY_MaxBoundary() {
        int result = buffer.setCursorY(19);
        assertEquals(19, result);
        assertEquals(19, buffer.getCursorY());
    }

    // ============ Boundary Tests - Clamping Behavior (throw_=false) ============

    @Test
    void testSetCursorX_BelowMin_Clamps_NoThrow() {
        int result = buffer.setCursorX(-5, false);
        assertEquals(0, result);
        assertEquals(0, buffer.getCursorX());
    }

    @Test
    void testSetCursorX_AboveMax_Clamps_NoThrow() {
        int result = buffer.setCursorX(15, false);
        assertEquals(9, result);
        assertEquals(9, buffer.getCursorX());
    }

    @Test
    void testSetCursorY_BelowMin_Clamps_NoThrow() {
        int result = buffer.setCursorY(-10, false);
        assertEquals(0, result);
        assertEquals(0, buffer.getCursorY());
    }

    @Test
    void testSetCursorY_AboveMax_Clamps_NoThrow() {
        int result = buffer.setCursorY(100, false);
        assertEquals(19, result);
        assertEquals(19, buffer.getCursorY());
    }

    // ============ Exception Behavior Tests ============

    @Test
    void testSetCursorX_BelowMin_Throws() {
        TerminalBuffer.DEFAULT_THROW = true;
        assertThrows(ArrayIndexOutOfBoundsException.class, () -> buffer.setCursorX(-1));
        // Verify cursor was still clamped despite exception
        assertEquals(0, buffer.getCursorX());
    }

    @Test
    void testSetCursorX_AboveMax_Throws() {
        TerminalBuffer.DEFAULT_THROW = true;
        assertThrows(ArrayIndexOutOfBoundsException.class, () -> buffer.setCursorX(10));
        assertEquals(9, buffer.getCursorX());
    }

    @Test
    void testSetCursorY_BelowMin_Throws() {
        TerminalBuffer.DEFAULT_THROW = true;
        assertThrows(ArrayIndexOutOfBoundsException.class, () -> buffer.setCursorY(-1));
        assertEquals(0, buffer.getCursorY());
    }

    @Test
    void testSetCursorY_AboveMax_Throws() {
        TerminalBuffer.DEFAULT_THROW = true;
        assertThrows(ArrayIndexOutOfBoundsException.class, () -> buffer.setCursorY(20));
        assertEquals(19, buffer.getCursorY());
    }

    @Test
    void testSetCursorPosition_OutOfBounds_Throws() {
        TerminalBuffer.DEFAULT_THROW = true;
        var pos = new TerminalBuffer.Vec2i(15, 25);
        assertThrows(ArrayIndexOutOfBoundsException.class, () -> buffer.setCursorPosition(pos));
        // Both coordinates clamp
        assertEquals(9, buffer.getCursorX());
        assertEquals(19, buffer.getCursorY());
    }

    @Test
    void testSetCursorPosition_OutOfBounds_NoThrow() {
        var pos = new TerminalBuffer.Vec2i(15, 25);
        var result = buffer.setCursorPosition(pos, false);
        assertEquals(9, result.x());
        assertEquals(19, result.y());
        assertEquals(9, buffer.getCursorX());
        assertEquals(19, buffer.getCursorY());
    }

    @Test
    void testSetCursorPosition_PartiallyOutOfBounds_Throws() {
        TerminalBuffer.DEFAULT_THROW = true;
        var pos = new TerminalBuffer.Vec2i(5, 25);
        assertThrows(ArrayIndexOutOfBoundsException.class, () -> buffer.setCursorPosition(pos));
        // X was valid, Y was clamped
        assertEquals(5, buffer.getCursorX());
        assertEquals(19, buffer.getCursorY());
    }

    // ============ Cursor Movement Tests ============

    @Test
    void testMoveCursorRight_ValidOffset() {
        buffer.moveCursorRight(3);
        assertEquals(3, buffer.getCursorX());
    }

    @Test
    void testMoveCursorLeft_ValidOffset() {
        buffer.setCursorX(5);
        buffer.moveCursorLeft(2);
        assertEquals(3, buffer.getCursorX());
    }

    @Test
    void testMoveCursorDown_ValidOffset() {
        buffer.moveCursorDown(5);
        assertEquals(5, buffer.getCursorY());
    }

    @Test
    void testMoveCursorUp_ValidOffset() {
        buffer.setCursorY(10);
        buffer.moveCursorUp(4);
        assertEquals(6, buffer.getCursorY());
    }

    // ============ Cursor Movement Boundary Tests ============

    @Test
    void testMoveCursorRight_BeyondMax_Clamps_NoThrow() {
        buffer.moveCursorRight(50, false);
        assertEquals(9, buffer.getCursorX());
    }

    @Test
    void testMoveCursorLeft_BeyondMin_Clamps_NoThrow() {
        buffer.moveCursorLeft(50, false);
        assertEquals(0, buffer.getCursorX());
    }

    @Test
    void testMoveCursorDown_BeyondMax_Clamps_NoThrow() {
        buffer.moveCursorDown(100, false);
        assertEquals(19, buffer.getCursorY());
    }

    @Test
    void testMoveCursorUp_BeyondMin_Clamps_NoThrow() {
        buffer.moveCursorUp(100, false);
        assertEquals(0, buffer.getCursorY());
    }

    @Test
    void testMoveCursorRight_BeyondMax_Throws() {
        TerminalBuffer.DEFAULT_THROW = true;
        assertThrows(ArrayIndexOutOfBoundsException.class, () -> buffer.moveCursorRight(50));
        assertEquals(9, buffer.getCursorX());
    }

    @Test
    void testMoveCursorLeft_BeyondMin_Throws() {
        TerminalBuffer.DEFAULT_THROW = true;
        assertThrows(ArrayIndexOutOfBoundsException.class, () -> buffer.moveCursorLeft(50));
        assertEquals(0, buffer.getCursorX());
    }

    @Test
    void testMoveCursorDown_BeyondMax_Throws() {
        TerminalBuffer.DEFAULT_THROW = true;
        assertThrows(ArrayIndexOutOfBoundsException.class, () -> buffer.moveCursorDown(100));
        assertEquals(19, buffer.getCursorY());
    }

    @Test
    void testMoveCursorUp_BeyondMin_Throws() {
        TerminalBuffer.DEFAULT_THROW = true;
        assertThrows(ArrayIndexOutOfBoundsException.class, () -> buffer.moveCursorUp(100));
        assertEquals(0, buffer.getCursorY());
    }

    // ============ Cursor Movement Combination Tests ============

    @Test
    void testMoveCursor_MultipleMoves_Combined() {
        buffer.moveCursorRight(3);
        buffer.moveCursorDown(5);
        buffer.moveCursorLeft(1);
        buffer.moveCursorUp(2);
        
        assertEquals(2, buffer.getCursorX());
        assertEquals(3, buffer.getCursorY());
    }

    @Test
    void testMoveCursor_ToCenter() {
        buffer.moveCursorRight(5);
        buffer.moveCursorDown(10);
        
        var pos = buffer.getCursorPosition();
        assertEquals(5, pos.x());
        assertEquals(10, pos.y());
    }

    // ============ Zero and One Offset Tests ============

    @Test
    void testMoveCursorRight_ZeroOffset() {
        buffer.moveCursorRight(0);
        assertEquals(0, buffer.getCursorX());
    }

    @Test
    void testMoveCursorLeft_ZeroOffset() {
        buffer.setCursorX(5);
        buffer.moveCursorLeft(0);
        assertEquals(5, buffer.getCursorX());
    }

    @Test
    void testMoveCursorRight_OneOffset() {
        buffer.moveCursorRight(1);
        assertEquals(1, buffer.getCursorX());
    }

    @Test
    void testMoveCursorLeft_OneOffset() {
        buffer.setCursorX(5);
        buffer.moveCursorLeft(1);
        assertEquals(4, buffer.getCursorX());
    }

    // ============ Vec2i Record Tests ============

    @Test
    void testVec2i_Equality() {
        var pos1 = new TerminalBuffer.Vec2i(5, 10);
        var pos2 = new TerminalBuffer.Vec2i(5, 10);
        assertEquals(pos1, pos2);
    }

    @Test
    void testVec2i_Inequality() {
        var pos1 = new TerminalBuffer.Vec2i(5, 10);
        var pos2 = new TerminalBuffer.Vec2i(5, 11);
        assertNotEquals(pos1, pos2);
    }

    @Test
    void testVec2i_ToString() {
        var pos = new TerminalBuffer.Vec2i(3, 7);
        assertEquals("(3,7)", pos.toString());
    }

    @Test
    void testGetCursorPosition_ReturnsCorrectVec2i() {
        buffer.setCursorX(3);
        buffer.setCursorY(7);
        var pos = buffer.getCursorPosition();
        assertEquals("(3,7)", pos.toString());
    }

    // ============ Default Throw Behavior Tests ============

    @Test
    void testSetCursorX_DefaultThrow_True() {
        TerminalBuffer.DEFAULT_THROW = true;
        assertThrows(ArrayIndexOutOfBoundsException.class, () -> buffer.setCursorX(20));
    }

    @Test
    void testSetCursorX_DefaultThrow_False() {
        TerminalBuffer.DEFAULT_THROW = false;
        int result = buffer.setCursorX(20);
        assertEquals(9, result);
    }

    // ============ Complex Scenario Tests ============

    @Test
    void testComplexScenario_SequentialSetAndMove() {
        // Set position
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(5, 10));
        assertEquals(5, buffer.getCursorX());
        assertEquals(10, buffer.getCursorY());
        
        // Move around
        buffer.moveCursorRight(2);
        buffer.moveCursorUp(3);
        assertEquals(7, buffer.getCursorX());
        assertEquals(7, buffer.getCursorY());
        
        // Reset
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(0, 0));
        assertEquals(0, buffer.getCursorX());
        assertEquals(0, buffer.getCursorY());
    }

    @Test
    void testComplexScenario_CornerPositions() {
        // Top-left
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(0, 0));
        assertEquals("(0,0)", buffer.getCursorPosition().toString());
        
        // Top-right
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(9, 0));
        assertEquals("(9,0)", buffer.getCursorPosition().toString());
        
        // Bottom-left
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(0, 19));
        assertEquals("(0,19)", buffer.getCursorPosition().toString());
        
        // Bottom-right
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(9, 19));
        assertEquals("(9,19)", buffer.getCursorPosition().toString());
    }

    @Test
    void testComplexScenario_LargePositiveAndNegativeOffsets() {
        buffer.setCursorPosition(new TerminalBuffer.Vec2i(5, 10), false);
        
        // Large positive move right
        buffer.moveCursorRight(1000, false);
        assertEquals(9, buffer.getCursorX());
        
        // Reset
        buffer.setCursorX(5);
        
        // Large negative move (left)
        buffer.moveCursorLeft(1000, false);
        assertEquals(0, buffer.getCursorX());
    }

    @Test
    void testComplexScenario_OscillatingMovement() {
        // Move right and left repeatedly
        for (int i = 0; i < 5; i++) {
            buffer.moveCursorRight(1);
            assertEquals(i + 1, buffer.getCursorX());
        }
        for (int i = 0; i < 5; i++) {
            buffer.moveCursorLeft(1);
            assertEquals(4 - i, buffer.getCursorX());
        }
        assertEquals(0, buffer.getCursorX());
    }

    // ============ Different Buffer Sizes ============

    @Test
    void testSmallBuffer() {
        TerminalBuffer smallBuffer = new TerminalBuffer(1, 1, 0);
        assertEquals(0, smallBuffer.getCursorX());
        assertEquals(0, smallBuffer.getCursorY());
        
        smallBuffer.setCursorX(0);
        smallBuffer.setCursorY(0);
        
        smallBuffer.moveCursorRight(10, false);
        smallBuffer.moveCursorDown(10, false);
        assertEquals(0, smallBuffer.getCursorX());
        assertEquals(0, smallBuffer.getCursorY());
    }

    @Test
    void testLargeBuffer() {
        TerminalBuffer largeBuffer = new TerminalBuffer(500, 1000, 0);
        largeBuffer.setCursorX(250);
        largeBuffer.setCursorY(500);
        
        assertEquals(250, largeBuffer.getCursorX());
        assertEquals(500, largeBuffer.getCursorY());
    }

    @Test
    void testDefaultConstructor_Dimensions() {
        TerminalBuffer defaultBuffer = new TerminalBuffer();
        // Default is 120x80, cursor starts at 0,0
        assertEquals(0, defaultBuffer.getCursorX());
        assertEquals(0, defaultBuffer.getCursorY());
        
        // Try to set to known defaults
        defaultBuffer.setCursorX(119, false);
        assertEquals(119, defaultBuffer.getCursorX());
        
        defaultBuffer.setCursorY(79, false);
        assertEquals(79, defaultBuffer.getCursorY());

        // Try to set outside known defaults
        defaultBuffer.setCursorX(120, false);
        assertEquals(119, defaultBuffer.getCursorX());

        defaultBuffer.setCursorY(80, false);
        assertEquals(79, defaultBuffer.getCursorY());
    }
}

