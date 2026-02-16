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
    public static boolean DEFAULT_THROW = false;

    /** Screen width in cells. */
    private int width = 120;
    /** Screen height in cells. */
    private int height = 80;

    private int scrollback_length = 4096;

    /** Current cursor X position (column, 0-indexed). */
    private int cursor_x = 0;
    /** Current cursor Y position (row, 0-indexed). */
    private int cursor_y = 0;

    // Circular buffer
    private LineEntry[] scrollback = {};
    private long scrollback_begin = 0;
    private long scrollback_end = 0;
    // position in the line buffer
    private long screen_origin_scrollback_i = 0;
    // position in the line
    private int screen_origin_skip_rows = 0;

    /**
     * Creates a terminal buffer with default dimensions (120×80).
     */
    public TerminalBuffer() {
        this.init();
    }

    /**
     * Creates a terminal buffer with specified dimensions.
     *
     * @param width  screen width in cells (columns)
     * @param height screen height in cells (rows)
     */
    public TerminalBuffer(int width, int height, int scrollback_length) {
        if (width <= 0) throw new IllegalArgumentException("Width ("+width+") must be positive");
        this.width = width;
        if (height <= 0) throw new IllegalArgumentException("Height ("+height+") must be positive");
        this.height = height;
        if (scrollback_length < 0)
            throw new IllegalArgumentException("Scrollback length ("+scrollback_length+") must be nonnegative");
        this.scrollback_length = scrollback_length + height;
        this.init();
    }

    private void init() {
        // Here the members are already initialized to defaults.
        this.scrollback = new LineEntry[scrollback_length];
        for (int i = 0; i < this.scrollback_length; i++) {
            this.scrollback[i] = new LineEntry();
        }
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

    //<editor-fold desc="Text logic">===============
    //============== TEXT LOGIC ====================
    //==============================================

    // These lines are lines user inputs. They linewrap to become possibly multiple lines on the screen.
    private class LineEntry {
        String line = "";
        int length_cells = 0;
    }

    // Two positive integers can be stored in a long instead of allocating a pair.
    private static long ii2l(int hi, int lo) {
        assert hi > 0;
        assert lo > 0;
        return ((long)hi << 32) + (long)lo;
    }

    private static int l2hi(long l) {
        return (int)(l >> 32);
    }

    private static int l2lo(long l) {
        return (int)l;
    }

    public int getWidth() {
        return this.width;
    }

    public int getHeight() {
        return this.height;
    }

    public int getMinRow() {
        return this.height-this.scrollback_length;
    }

    private int rowsAtScrollbackBufferPos(long i) {
        i = i % this.scrollback_length;
        if (i < 0) i += this.scrollback_length;
        int rows = Math.ceilDiv(scrollback[(int)i].length_cells, this.width); // Line wrapping
        return Math.max(1, rows); // An empty line entry is still one line
    }

    // High bits contain position from scrollback end, low bits contain cell in line
    private long screenToScrollbackCoord(int row, int column, boolean throw_) {
        final int min_row = this.getMinRow();
        if (column < 0 || column > this.width-1 ||
                row < min_row || row > this.height-1) {
            if (throw_)
                throw new ArrayIndexOutOfBoundsException(
                        "Requested character position ("+row+","+column+") is outside the scrollback buffer ("+
                                min_row+" - "+(this.height-1)+",0 - "+(this.width-1)+")"
                );
            return -1;
        }

        if (row >= 0) {
            // The position is on the screen -> we know where to start searching.
            int rows_to_skip = this.screen_origin_skip_rows + row;
            for (long i = this.screen_origin_scrollback_i; i < this.scrollback_end; i++) {
                int rows_at_i = rowsAtScrollbackBufferPos(i);
                if (rows_at_i > rows_to_skip)
                    return ii2l((int)(this.scrollback_end-i), rows_to_skip*this.width + column);
                rows_to_skip -= rows_at_i;
            }
        } else {
            // The position is off the screen -> search from heuristic for which line it is on.
            long scan_start = Math.max(this.screen_origin_scrollback_i+row, this.scrollback_begin);
            int total_rows = this.screen_origin_skip_rows;
            for (long i = scan_start; i < this.screen_origin_scrollback_i; i++) {
                total_rows += rowsAtScrollbackBufferPos(i);
            }
            int rows_to_skip = total_rows+row;
            for (long i = scan_start; i <= this.screen_origin_scrollback_i; i++) {
                int rows_at_i = rowsAtScrollbackBufferPos(i);
                if (rows_at_i > rows_to_skip)
                    return ii2l((int)(this.scrollback_end-i), rows_to_skip*this.width + column);
                rows_to_skip -= rows_at_i;
            }
        }

        return -1;
    }

    private void recalculateScreenPos() {
        int row = -this.height;
        long scan_start = Math.max(this.scrollback_end+row, this.scrollback_begin);
        int total_rows = 0;
        for (long i = scan_start; i < this.scrollback_end; i++) {
            total_rows += rowsAtScrollbackBufferPos(i);
        }
        if (total_rows <= this.height) {
            this.screen_origin_scrollback_i = this.scrollback_begin;
            this.screen_origin_skip_rows = 0;
        } else {
            int rows_to_skip = this.height - total_rows;
            for (long i = scan_start; i <= this.screen_origin_scrollback_i; i++) {
                int rows_at_i = rowsAtScrollbackBufferPos(i);
                if (rows_at_i > rows_to_skip) {
                    this.screen_origin_scrollback_i = i;
                    this.screen_origin_skip_rows = rows_to_skip * this.width;
                    return;
                }
                rows_to_skip -= rows_at_i;
            }
        }
    }

    // High bits contain row, low bits contain column
    private long scrollbackToScreenCoord(int pos_from_end, int cell) {
        if (pos_from_end > this.scrollback_end-this.screen_origin_scrollback_i) return -1;

        int row = -this.screen_origin_skip_rows;
        for (long i = this.screen_origin_scrollback_i; i < this.scrollback_end-pos_from_end; i++) {
            int rows_at_i = rowsAtScrollbackBufferPos(i);
            row += rows_at_i;
        }
        row += cell / this.width;
        int column = cell % this.width;

        return ii2l(row, column);
    }

    private static int stringLengthInCells(String str) {
        return str.codePointCount(0, str.length()); // TODO multicell codepoints
    }

    private static long cellToStringInterval(String str, int cell) {
        int str_i = 0;
        boolean wide = false;
        if (str.length() > 1) {
            // Loop through glyphs, wide glyphs are always 2-wide.
            for (int i = 0; i < cell; i++) { // TODO optimize at lower level
                wide = str_i+2 <= str.length() && str.codePointCount(str_i, str_i+2) == 1;
                if (wide) str_i += 2;
                else str_i += 1;
            }
            wide = str_i+2 <= str.length() && str.codePointCount(str_i, str_i+2) == 1;
        } else str_i = cell == 0 ? 0 : 1;
        return ii2l(str_i, str_i + (wide ? 2 : 1));
    }

    private static final int SPACE_UNICODE = " ".codePointAt(0);
    // Note: some Unicode characters require multiple chars to store, so this returns a Unicode codepoint.
    // Note: this method is not optimized. A character grid should be created if this is to be used for rendering.
    public int getCharacterAt(int row, int column) { return this.getCharacterAt(row, column, DEFAULT_THROW); }
    public int getCharacterAt(int row, int column, boolean throw_) {
        long scrollback_pos = this.screenToScrollbackCoord(row, column, throw_);
        if (scrollback_pos == -1) return SPACE_UNICODE;

        long scrollback_i = this.scrollback_end-l2hi(scrollback_pos);
        int cell = l2lo(scrollback_pos);

        LineEntry line = this.scrollback[(int)(scrollback_i % this.scrollback_length)];
        if (cell >= line.length_cells) return SPACE_UNICODE;

        long cells = cellToStringInterval(line.line, cell);
        int start = l2hi(cells);
        int end_excl = l2lo(cells);
        return line.line.codePointAt(start);
    }

    public String getLine(int row) { return this.getLine(row, DEFAULT_THROW); }
    public String getLine(int row, boolean throw_) {
        long scrollback_pos = this.screenToScrollbackCoord(row, 0, throw_);
        if (scrollback_pos == -1) return "";

        long scrollback_i = this.scrollback_end-l2hi(scrollback_pos);
        int cell = l2lo(scrollback_pos);

        LineEntry line = this.scrollback[(int)(scrollback_i % this.scrollback_length)];
        if (cell >= line.length_cells) return "";

        long cells = cellToStringInterval(line.line, cell);
        int start = l2hi(cells);
        int end_excl = line.line.length();
        if (cell + this.width < line.length_cells) {
            cells = cellToStringInterval(line.line, cell + this.width - 1);
            end_excl = l2lo(cells);
        }
        return line.line.substring(start, end_excl);
    }

    private String getFullStringFrom(long scrollback_i, int starting_cell) {
        StringBuilder builder = new StringBuilder();
        LineEntry line = scrollback[(int)(scrollback_i % this.scrollback_length)];
        long cells = cellToStringInterval(line.line, starting_cell);
        int start = (int)(cells >> 32);
        builder.append(line.line.substring(start));
        for (long i = scrollback_i+1; i < this.scrollback_end; i++) {
            builder.append("\n");
            line = scrollback[(int)(i % this.scrollback_length)];
            builder.append(line.line);
        }
        return builder.toString();
    }

    public String getScreen() {
        return getFullStringFrom(this.screen_origin_scrollback_i, this.screen_origin_skip_rows*this.width);
    }

    public String getScreenAndScrollback() {
        long scrollback_pos = this.screenToScrollbackCoord(getMinRow(), 0, false);
        if (scrollback_pos == -1)
            return getFullStringFrom(this.scrollback_begin, 0); // Scrollback is not yet full.

        // Scrollback full, have to cut first line.
        long scrollback_i = this.scrollback_end-l2hi(scrollback_pos);
        int cell = l2lo(scrollback_pos);

        return getFullStringFrom(scrollback_i, cell);
    }

    // Does not change the cursor position (cursor may move relative to text)
    public void insertEmptyLineAtBottom() {
        long new_screen_coord = this.scrollbackToScreenCoord(0, 0);
        int row = l2hi(new_screen_coord);
        assert row <= this.height;
        insertEmptyLineAtBottom(row >= this.height);
    }

    private void shiftScreenContentsUp() {
        LineEntry first_line = this.scrollback[(int)(this.screen_origin_scrollback_i % this.scrollback_length)];
        if (first_line.length_cells - this.screen_origin_skip_rows*this.width > this.width) {
            this.screen_origin_skip_rows += 1;
        } else {
            this.screen_origin_scrollback_i += 1;
            this.screen_origin_skip_rows = 0;
        }
    }

    private void insertEmptyLineAtBottom(boolean shift_up) {
        LineEntry new_line = this.scrollback[(int)(this.scrollback_end % this.scrollback_length)];
        new_line.line = "";
        new_line.length_cells = 0;
        this.scrollback_end++;
        if (shift_up) {
            // Shift screen up.
            this.shiftScreenContentsUp();
            // Evict overran entries from scrollback
            if (this.scrollback_begin < this.scrollback_end - this.scrollback_length)
                this.scrollback_begin = this.scrollback_end - this.scrollback_length;
        }
    }

    private long screenToWritableScrollbackCoord(int row, int column) {
        long scrollback_pos = this.screenToScrollbackCoord(this.cursor_y, this.cursor_x, false);
        if (scrollback_pos == -1) { // There is no line yet where the cursor is.
            // This is ok as the scrollback buffer is circular.
            long new_screen_coord = this.scrollbackToScreenCoord(0, 0);
            int new_row = l2hi(new_screen_coord);
            int rows_to_add = row-new_row+1;
            for (int i = 0; i < rows_to_add; i++) {
                insertEmptyLineAtBottom(false);
            }
            scrollback_pos = ii2l(1, this.cursor_x);
        }
        long scrollback_i = this.scrollback_end-l2hi(scrollback_pos);
        int cell = l2lo(scrollback_pos);
        LineEntry line = this.scrollback[(int)(scrollback_i % this.scrollback_length)];
        if (cell > line.length_cells) {
            line.line += " ".repeat(cell-line.length_cells); // Pad with spaces
            line.length_cells = cell;
        }
        return scrollback_pos;
    }

    public void insertTextAtCursor(String str) {
        long scrollback_pos = this.screenToWritableScrollbackCoord(this.cursor_y, this.cursor_x);

        long scrollback_i = this.scrollback_end-l2hi(scrollback_pos);
        int cell = l2lo(scrollback_pos);

        LineEntry line = this.scrollback[(int)(scrollback_i % this.scrollback_length)];
        int line_str_split = l2lo(cellToStringInterval(line.line, cell));

        String[] input_lines = str.split("\n", -2);
        str = input_lines[0];
        int new_cells = stringLengthInCells(str);

        if (input_lines.length == 1) {
            line.line = line.line.substring(0, line_str_split) + str + line.line.substring(line_str_split);
            line.length_cells += new_cells;
        } else {
            String chopped_tail = line.line.substring(line_str_split);
            line.line = line.line.substring(0, line_str_split) + str;
            line.length_cells = cell + new_cells;

            // Add extra lines
            for (int i = 1; i < input_lines.length; i++) {
                // User added a line break -> insert empty line below current line.
                this.insertEmptyLineAtBottom(true);
                scrollback_i += 1;
                for (long j = this.scrollback_end; j < scrollback_i; j--) {
                    
                }
            }
        }

        // The line shuffling above is a bit involved, so just recalculate.
        this.recalculateScreenPos();

    }


    //</editor-fold>

}
