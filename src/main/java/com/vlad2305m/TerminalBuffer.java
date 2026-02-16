package com.vlad2305m;

/**
 * Terminal buffer managing the storage and manipulation of formatted text.
 *
 * The buffer maintains a grid of character cells with attributes (color, style) and a cursor position.
 * Uses standard screen coordinates: x increases rightward, y increases downward.
 * Cursor is always clamped to valid screen bounds [0, width-1] × [0, height-1].
 * DEFAULT_THROW should be set to true during testing so that providing incorrect input results in a 
 * failed test.
 */
public class TerminalBuffer {
    /** Whether to throw exceptions (for debugging) or clamp silently (for graceful error handling). */
    public static boolean DEFAULT_THROW = true;

    /** Screen width in cells. */
    private int width = 120;
    /** Screen height in cells. */
    private int height = 80;

    /** Current cursor X position (column, 0-indexed). */
    private int cursor_x = 0;
    /** Current cursor Y position (row, 0-indexed). */
    private int cursor_y = 0;

    /**
     * Creates a terminal buffer with default dimensions (120×80).
     */
    public TerminalBuffer() {}

    /**
     * Creates a terminal buffer with specified dimensions.
     *
     * @param width  screen width in cells (columns)
     * @param height screen height in cells (rows)
     */
    public TerminalBuffer(int width, int height) {
        this.width = width;
        this.height = height;
    }


    //<editor-fold desc="Cursor logic">=============
    //============== CURSOR LOGIC ==================
    //==============================================

    /**
     * Gets the current cursor X position (column).
     *
     * @return cursor column (0-indexed, in range [0, width-1])
     */
    public int getCursorX() {
        return cursor_x;
    }

    /**
     * Gets the current cursor Y position (row).
     *
     * @return cursor row (0-indexed, in range [0, height-1])
     */
    public int getCursorY() {
        return cursor_y;
    }

    /**
     * Sets the cursor X position, clamping to valid bounds [0, width-1].
     *
     * @param cursor_x desired X position
     * @return actual X position after clamping
     * @throws ArrayIndexOutOfBoundsException if DEFAULT_THROW is true and clamping occurred
     */
    public int setCursorX(int cursor_x) { return this.setCursorX(cursor_x, DEFAULT_THROW); }

    /**
     * Sets the cursor X position, clamping to valid bounds [0, width-1].
     *
     * @param cursor_x desired X position
     * @param throw_   whether to throw exception if clamping is needed (when true, exception is thrown after clamping)
     * @return actual X position after clamping
     * @throws ArrayIndexOutOfBoundsException if throw_ is true and requested position is outside bounds
     */
    public int setCursorX(int cursor_x, boolean throw_) {
        int new_cursor_x = Math.clamp(cursor_x, 0, this.width-1);
        // Set the cursor, then error. Can be moved below the if statement if the desired catch behavior is noop.
        this.cursor_x = new_cursor_x;
        if (throw_ && new_cursor_x != cursor_x)
            throw new ArrayIndexOutOfBoundsException(
                    "Requested cursor x = "+cursor_x+" outside of screen of width "+this.width+" ."
            );
        return new_cursor_x;
    }

    /**
     * Sets the cursor Y position, clamping to valid bounds [0, height-1].
     *
     * @param cursor_y desired Y position
     * @return actual Y position after clamping
     * @throws ArrayIndexOutOfBoundsException if DEFAULT_THROW is true and clamping occurred
     */
    public int setCursorY(int cursor_y) { return this.setCursorY(cursor_y, DEFAULT_THROW); }

    /**
     * Sets the cursor Y position, clamping to valid bounds [0, height-1].
     *
     * @param cursor_y desired Y position
     * @param throw_   whether to throw exception if clamping is needed (when true, exception is thrown after clamping)
     * @return actual Y position after clamping
     * @throws ArrayIndexOutOfBoundsException if throw_ is true and requested position is outside bounds
     */
    public int setCursorY(int cursor_y, boolean throw_) {
        int new_cursor_y = Math.clamp(cursor_y, 0, this.height-1);
        // Set the cursor, then error. Can be moved below the if statement if the desired catch behavior is noop.
        this.cursor_y = new_cursor_y;
        if (throw_ && new_cursor_y != cursor_y)
            throw new ArrayIndexOutOfBoundsException(
                    "Requested cursor y = "+cursor_y+" outside of screen of height "+this.height+" ."
            );
        return new_cursor_y;
    }

    /**
     * Moves cursor left by the given offset.
     * Clamps to bounds [0, width-1]. Does not wrap.
     *
     * @param offset number of cells to move left
     * @throws ArrayIndexOutOfBoundsException if DEFAULT_THROW is true and clamping occurred
     */
    public void moveCursorLeft(int offset) { moveCursorLeft(offset, DEFAULT_THROW); }

    /**
     * Moves cursor left by the given offset.
     * Clamps to bounds [0, width-1]. Does not wrap.
     *
     * @param offset number of cells to move left
     * @param throw_ whether to throw exception if movement would exceed bounds
     * @throws ArrayIndexOutOfBoundsException if throw_ is true and movement exceeds bounds
     */
    public void moveCursorLeft(int offset, boolean throw_) {
        setCursorX(this.cursor_x - offset, throw_);
    }

    /**
     * Moves cursor right by the given offset.
     * Clamps to bounds [0, width-1]. Does not wrap.
     *
     * @param offset number of cells to move right
     * @throws ArrayIndexOutOfBoundsException if DEFAULT_THROW is true and clamping occurred
     */
    public void moveCursorRight(int offset) { moveCursorRight(offset, DEFAULT_THROW); }

    /**
     * Moves cursor right by the given offset.
     * Clamps to bounds [0, width-1]. Does not wrap.
     *
     * @param offset number of cells to move right
     * @param throw_ whether to throw exception if movement would exceed bounds
     * @throws ArrayIndexOutOfBoundsException if throw_ is true and movement exceeds bounds
     */
    public void moveCursorRight(int offset, boolean throw_) {
        setCursorX(this.cursor_x + offset, throw_);
    }

    /**
     * Moves cursor up by the given offset.
     * Clamps to bounds [0, height-1]. Does not wrap.
     *
     * @param offset number of cells to move up
     * @throws ArrayIndexOutOfBoundsException if DEFAULT_THROW is true and clamping occurred
     */
    public void moveCursorUp(int offset) { moveCursorUp(offset, DEFAULT_THROW); }

    /**
     * Moves cursor up by the given offset.
     * Clamps to bounds [0, height-1]. Does not wrap.
     *
     * @param offset number of cells to move up
     * @param throw_ whether to throw exception if movement would exceed bounds
     * @throws ArrayIndexOutOfBoundsException if throw_ is true and movement exceeds bounds
     */
    public void moveCursorUp(int offset, boolean throw_) {
        setCursorY(this.cursor_y - offset, throw_);
    }

    /**
     * Moves cursor down by the given offset.
     * Clamps to bounds [0, height-1]. Does not wrap.
     *
     * @param offset number of cells to move down
     * @throws ArrayIndexOutOfBoundsException if DEFAULT_THROW is true and clamping occurred
     */
    public void moveCursorDown(int offset) { moveCursorDown(offset, DEFAULT_THROW); }

    /**
     * Moves cursor down by the given offset.
     * Clamps to bounds [0, height-1]. Does not wrap.
     *
     * @param offset number of cells to move down
     * @param throw_ whether to throw exception if movement would exceed bounds
     * @throws ArrayIndexOutOfBoundsException if throw_ is true and movement exceeds bounds
     */
    public void moveCursorDown(int offset, boolean throw_) {
        setCursorY(this.cursor_y + offset, throw_);
    }

    /**
     * Immutable 2D integer coordinate. X increases rightward, Y increases downward.
     */
    public record Vec2i(int x, int y) {
        @Override
        public boolean equals(Object obj) {
            return obj instanceof Vec2i v && v.x == this.x && v.y == this.y;
        }

        @Override
        public String toString() {
            return "("+this.x+","+this.y+")";
        }
    }

    /**
     * Gets the current cursor position as a Vec2i coordinate.
     *
     * @return cursor position (x, y) where x is column and y is row
     */
    public Vec2i getCursorPosition() {
        return new Vec2i(this.cursor_x, this.cursor_y);
    }

    /**
     * Sets the cursor position, clamping both coordinates to valid bounds.
     *
     * @param position desired position (x, y)
     * @return actual position after clamping
     * @throws ArrayIndexOutOfBoundsException if DEFAULT_THROW is true and clamping occurred
     */
    public Vec2i setCursorPosition(Vec2i position) { return setCursorPosition(position, DEFAULT_THROW); }

    /**
     * Sets the cursor position, clamping both coordinates to valid bounds.
     *
     * @param position desired position (x, y)
     * @param _throw   whether to throw exception if clamping is needed
     * @return actual position after clamping
     * @throws ArrayIndexOutOfBoundsException if _throw is true and any coordinate is outside bounds
     */
    public Vec2i setCursorPosition(Vec2i position, boolean _throw) {
        Vec2i new_position = new Vec2i(setCursorX(position.x, false), setCursorY(position.y, false));
        if (_throw && !new_position.equals(position))
            throw new ArrayIndexOutOfBoundsException(
                    "Requested cursor position "+position+" outside of screen bounds "+new Vec2i(this.width, this.height)+"."
            );
        return new_position;
    }

    //</editor-fold>


}
