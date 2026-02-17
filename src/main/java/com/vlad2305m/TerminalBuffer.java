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


    /** Current cursor X position (column, 0-indexed). */
    private int cursor_x = 0;
    /** Current cursor Y position (row, 0-indexed). */
    private int cursor_y = 0;

    // Circular buffer
    private long[] scrollback = {};
    private int scrollback_length = 4096;
    private long scrollback_end_excl = this.height*this.width;
    private long scrollbackAt(long i) {
        assert i >= 0;
        return scrollback[(int)(i % (this.scrollback_length*this.width))];
    }
    private void scrollbackSetAt(long i, long value) {
        assert i >= 0;
        scrollback[(int)(i % (this.scrollback_length*this.width))] = value;
    }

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
        this.scrollback = new long[this.scrollback_length*this.width];
        this.scrollback_end_excl = (long) this.height *this.width;
        this.clearAll();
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

    //<editor-fold desc="Format logic">=============
    //============== FORMAT LOGIC ==================
    //==============================================

    private long cursor_format = 0;

    /**
     * Gets current cursor formatting flags.
     *
     * @return packed format bits used for subsequent text edits. See {@link Format}
     */
    public long getCursorFormat() { return this.cursor_format; }

    /**
     * Gets current cursor formatting as a new {@link Format} object.
     *
     * @return cursor format object
     */
    public Format getCursorFormatObj() { return new Format(this.cursor_format); }

    /**
     * Gets current cursor formatting into a reusable {@link Format} instance.
     *
     * @param reuse_fmt object to populate
     * @return the same populated object
     */
    public Format getCursorFormatObj(Format reuse_fmt) {
        reuse_fmt.value = cursor_format;
        return reuse_fmt;
    }

    /**
     * Sets current cursor formatting from packed bits.
     *
     * @param format packed format bits; non-format bits are ignored
     */
    public void setCursorFormat(long format) { this.cursor_format = format & Format.FORMAT_MASK; }

    /**
     * Sets current cursor formatting from a {@link Format} object.
     *
     * @param format source format object
     */
    public void setCursorFormat(Format format) { this.cursor_format = format.value & Format.FORMAT_MASK; }

    // Everything is represented (for simplicity) as a long.
    // Low bits contain Unicode codepoint, high bits contain the format.
    // Bits 45-60 are free to be used for other flags.
    public static class Format {
        public long value = 0;
        public static final long FG_COLOR_SHIFT = 32;
        public static final long FG_COLOR_MASK = 15L << FG_COLOR_SHIFT; // 4 bits for 16 colors
        public static final long BG_COLOR_SHIFT = 36;
        public static final long BG_COLOR_MASK = 15L << BG_COLOR_SHIFT;
        public static final long BG_COLOR_NONDEFAULT_FLAG = 1L << 40;
        public static final long FG_COLOR_NONDEFAULT_FLAG = 1L << 41;
        public static final long BOLD_FLAG = 1L << 42;
        public static final long ITALIC_FLAG = 1L << 43;
        public static final long UNDERLINE_FLAG = 1L << 44;
        // Next character is on the next line
        protected static final long LINE_BREAK_FLAG = 1L << 61;
        // If line end is on the rightmost row, information on what format the empty space should be
        // after resizing the line is lost in this emulator. If this flag is set, it will be the same as last character.
        // Otherwise - default format.
        protected static final long FORMAT_CONTINUATION_FLAG = 1L << 62;
        public static final long FORMAT_MASK = (1L << 61) - (1L << 32);
        public static final long NONFORMAT_MASK = (1L << 32) - 1;

        /**
         * Creates a format wrapper from packed bits.
         *
         * @param value packed bits; only format bits are kept
         */
        public Format(long value) {
            this.value = value & FORMAT_MASK;
        }

        /**
         * Sets foreground color.
         *
         * @param color -1 for default, or 0..15 for terminal color index
         * @return this format object
         * @throws IllegalArgumentException if color is outside -1..15
         */
        public Format setFgColor(int color) {
            if (color < -1 || color > 15) {
                throw new IllegalArgumentException("Color ("+color+") must be between -1 and 15.");
            }
            if (color == -1) return this.resetFgColor();

            this.value -= this.value & FG_COLOR_MASK;
            this.value += (long)color << FG_COLOR_SHIFT;
            this.value |= FG_COLOR_NONDEFAULT_FLAG;
            return this;
        }

        /**
         * Resets foreground color to default.
         *
         * @return this format object
         */
        public Format resetFgColor() {
            this.value -= this.value & FG_COLOR_MASK;
            this.value -= this.value & FG_COLOR_NONDEFAULT_FLAG;
            return this;
        }

        /**
         * Gets foreground color.
         *
         * @return -1 if default color is active, otherwise 0..15
         */
        public int getFgColor() {
            if ((this.value & FG_COLOR_NONDEFAULT_FLAG) == 0) return -1;
            long color = this.value & FG_COLOR_MASK;
            return (int)(color >> FG_COLOR_SHIFT);
        }

        /**
         * Sets background color.
         *
         * @param color -1 for default, or 0..15 for terminal color index
         * @return this format object
         * @throws IllegalArgumentException if color is outside -1..15
         */
        public Format setBgColor(int color) {
            if (color < -1 || color > 15) {
                throw new IllegalArgumentException("Color ("+color+") must be between -1 and 15.");
            }
            if (color == -1) return this.resetBgColor();

            this.value -= this.value & BG_COLOR_MASK;
            this.value += (long)color << BG_COLOR_SHIFT;
            this.value |= BG_COLOR_NONDEFAULT_FLAG;
            return this;
        }

        /**
         * Resets background color to default.
         *
         * @return this format object
         */
        public Format resetBgColor() {
            this.value -= this.value & BG_COLOR_MASK;
            this.value -= this.value & BG_COLOR_NONDEFAULT_FLAG;
            return this;
        }

        /**
         * Gets background color.
         *
         * @return -1 if default color is active, otherwise 0..15
         */
        public int getBgColor() {
            if ((this.value & BG_COLOR_NONDEFAULT_FLAG) == 0) return -1;
            long color = this.value & BG_COLOR_MASK;
            return (int)(color >> BG_COLOR_SHIFT);
        }

        /**
         * Gets bold style flag.
         *
         * @return true if bold is enabled
         */
        public boolean getBold() {
            return (this.value & BOLD_FLAG) != 0;
        }

        /**
         * Sets bold style flag.
         *
         * @param bold true to enable, false to disable
         * @return this format object
         */
        public Format setBold(boolean bold) {
            this.value -= this.value & BOLD_FLAG;
            if (bold) this.value |= BOLD_FLAG;
            return this;
        }

        /**
         * Gets italic style flag.
         *
         * @return true if italic is enabled
         */
        public boolean getItalic() {
            return (this.value & ITALIC_FLAG) != 0;
        }

        /**
         * Sets italic style flag.
         *
         * @param italic true to enable, false to disable
         * @return this format object
         */
        public Format setItalic(boolean italic) {
            this.value -= this.value & ITALIC_FLAG;
            if (italic) this.value |= ITALIC_FLAG;
            return this;
        }

        /**
         * Gets underline style flag.
         *
         * @return true if underline is enabled
         */
        public boolean getUnderline() {
            return (this.value & UNDERLINE_FLAG) != 0;
        }

        /**
         * Sets underline style flag.
         *
         * @param underline true to enable, false to disable
         * @return this format object
         */
        public Format setUnderline(boolean underline) {
            this.value -= this.value & UNDERLINE_FLAG;
            if (underline) this.value |= UNDERLINE_FLAG;
            return this;
        }

    }

    //</editor-fold>

    //<editor-fold desc="Text logic">===============
    //============== TEXT LOGIC ====================
    //==============================================

    /**
     * Gets screen width in columns.
     *
     * @return width in cells
     */
    public int getWidth() {
        return this.width;
    }

    /**
     * Gets screen height in rows.
     *
     * @return height in cells
     */
    public int getHeight() {
        return this.height;
    }

    /**
     * Gets minimum accessible row index including scrollback capacity.
     *
     * @return smallest row (negative) index (can be negative)
     */
    public int getMinRow() {
        return this.height-this.scrollback_length;
    }

    /**
     * Gets minimum (negative) row index that currently contains retained data.
     *
     * @return smallest row index with valid text data
     */
    public int getMinRowWithData() {
        return (int)Math.max(this.height-this.scrollback_end_excl/this.width, getMinRow());
    }

    private static int stringLengthInCells(String str) {
        return str.codePointCount(0, str.length()); // TODO multicell codepoints
    }

    private boolean veifyCoords(int column, int row, boolean throw_) {
        boolean succ = true;
        if (row < getMinRow() || row >= this.height) succ = false;
        if (column < 0 || column >= this.width) succ = false;
        if (throw_ && !succ) {
            throw new IndexOutOfBoundsException(
                    "Invalid position: ("+column+","+row+") is outside scrollback bounds (0 - "
                            +(this.width-1)+","+getMinRow()+" - "+(this.height-1)+").");
        }
        return succ;
    }

    private long rowToScrollbackI(int row) {
        int row_from_bottom = this.height - row;
        return this.scrollback_end_excl - (long) row_from_bottom*this.width;
    }

    private int scrollbackIToRow(long scrollback_i) {
        long cell_from_bottom = this.scrollback_end_excl - scrollback_i;
        long row_from_bottom = cell_from_bottom / this.width;
        return this.height - (int)row_from_bottom;
    }

    private int scrollbackIToCol(long scrollback_i) {
        return (int)(scrollback_i % this.width);
    }

    private static final int SPACE_UNICODE = " ".codePointAt(0);

    /**
     * Gets a character at a given position as a one-codepoint string.
     *
     * @param column column index
     * @param row row index (screen or scrollback)
     * @return character at position, or space for empty/unavailable cells
     */
    public String getCharacterAtAsString(int column, int row) { return Character.toString(this.getCharacterAt(column, row, DEFAULT_THROW)); }

    // Note: some Unicode characters require multiple chars to store, so this returns a Unicode codepoint.
    /**
     * Gets a character codepoint at a given position.
     *
     * @param column column index
     * @param row row index (screen or scrollback)
     * @return Unicode codepoint, or space for empty/unavailable cells
     */
    public int getCharacterAt(int column, int row) { return this.getCharacterAt(column, row, DEFAULT_THROW); }

    /**
     * Gets a character codepoint at a given position.
     *
     * @param column column index
     * @param row row index (screen or scrollback)
     * @param throw_ whether invalid coordinates should throw
     * @return Unicode codepoint, or space for empty/unavailable cells
     * @throws IndexOutOfBoundsException if throw_ is true and coordinates are invalid
     */
    public int getCharacterAt(int column, int row, boolean throw_) {
        if (!this.veifyCoords(column, row, throw_)) return SPACE_UNICODE;
        if (row < this.getMinRowWithData()) return SPACE_UNICODE;
        int codepoint = (int) this.scrollbackAt(rowToScrollbackI(row) + column);
        if (codepoint == 0) return SPACE_UNICODE;
        return codepoint;
    }

    /**
     * Gets cell format at a given position as a new object.
     *
     * @param column column index
     * @param row row index (screen or scrollback)
     * @return format object for the cell
     */
    public Format getFormatAtAsObj(int column, int row) { return new Format(this.getFormatAt(column, row, DEFAULT_THROW)); }

    /**
     * Gets cell format at a given position into a reusable {@link Format} instance.
     *
     * @param column column index
     * @param row row index (screen or scrollback)
     * @param reuse_fmt object to populate
     * @return format object for the cell
     */
    public Format getFormatAtAsObj(int column, int row, Format reuse_fmt) {
        reuse_fmt.value = this.getFormatAt(column, row, DEFAULT_THROW);
        return reuse_fmt;
    }


    // Note: some Unicode characters require multiple chars to store, so this returns a Unicode codepoint.
    /**
     * Gets packed format bits at a given position.
     *
     * @param column column index
     * @param row row index (screen or scrollback)
     * @return packed format bits, or 0 for empty/unavailable cells
     */
    public long getFormatAt(int column, int row) { return this.getFormatAt(column, row, DEFAULT_THROW); }

    /**
     * Gets packed format bits at a given position.
     *
     * @param column column index
     * @param row row index (screen or scrollback)
     * @param throw_ whether invalid coordinates should throw
     * @return packed format bits, or 0 for empty/unavailable cells
     * @throws IndexOutOfBoundsException if throw_ is true and coordinates are invalid
     */
    public long getFormatAt(int column, int row, boolean throw_) {
        if (!this.veifyCoords(column, row, throw_)) return 0;
        if (row < this.getMinRowWithData()) return 0;
        return this.scrollbackAt(rowToScrollbackI(row) + column) & Format.FORMAT_MASK;
    }

    /**
     * Gets one screen line as a string.
     *
     * @param row row index (screen or scrollback)
     * @return line content up to line break, or empty string if unavailable
     */
    public String getLine(int row) { return this.getLine(row, DEFAULT_THROW); }

    /**
     * Gets one screen line as a string.
     *
     * @param row row index (screen or scrollback)
     * @param throw_ whether invalid row should throw
     * @return line content up to line break, or empty string if unavailable
     * @throws IndexOutOfBoundsException if throw_ is true and coordinates are invalid
     */
    public String getLine(int row, boolean throw_) {
        if (!this.veifyCoords(0, row, throw_)) return "";
        if (row < this.getMinRowWithData()) return "";
        long scrollback_pos = this.rowToScrollbackI(row);

        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < this.width; i++) {
            long cell_content = this.scrollbackAt(scrollback_pos + i);
            int codepoint = (int)cell_content;
            builder.appendCodePoint(codepoint);
            if ((cell_content & Format.LINE_BREAK_FLAG) != 0)
                return builder.toString();
        }
        return builder.toString();
    }

    private String getFullStringFrom(long scrollback_i) {
        StringBuilder builder = new StringBuilder();
        for (long i = scrollback_i; i < this.scrollback_end_excl; i++) {
            long cell_content = this.scrollbackAt(i);
            int codepoint = (int)cell_content;
            if (codepoint != 0) builder.appendCodePoint(codepoint);
            if ((cell_content & Format.LINE_BREAK_FLAG) != 0) builder.append("\n");
        }
        return builder.toString();
    }

    /**
     * Gets full visible screen text as newline-separated logical lines.
     *
     * @return text content from the visible screen only
     */
    public String getScreen() {
        return getFullStringFrom(this.scrollback_end_excl - (long) this.height*this.width);
    }

    /**
     * Gets full text including retained scrollback and visible screen as 
     * newline-separated logical lines.
     *
     * @return text content from scrollback plus screen
     */
    public String getScreenAndScrollback() {
        int minRow = this.getMinRowWithData();
        return getFullStringFrom(this.rowToScrollbackI(minRow));
    }

    private void clearLine(long scrollback_i_start, long format) {
        this.scrollbackSetAt(scrollback_i_start, format + Format.LINE_BREAK_FLAG);
        for (int i = 1; i < this.width; i++) {
            this.scrollbackSetAt(scrollback_i_start + i, format);
        }
    }

    // Does not change the cursor position (cursor may move relative to text)
    /**
     * Appends a new empty line at the bottom of the screen, scrolling content up.
     */
    public void insertEmptyLineAtBottom() {
        long old_end = this.scrollback_end_excl;
        long last_cell = this.scrollbackAt(this.scrollback_end_excl-1);
        if ((int)last_cell != 0)
            this.scrollbackSetAt(this.scrollback_end_excl-1,
                    last_cell + Format.LINE_BREAK_FLAG + Format.FORMAT_CONTINUATION_FLAG);
        this.scrollback_end_excl += this.width;
        this.clearLine(old_end, 0);
    }

    /**
     * Fills current cursor row with one character using current cursor format.
     *
     * @param character empty string to clear line, or exactly one Unicode character
     * @throws IllegalArgumentException if more than one character is provided
     */
    public void fillLineWithCharacter(String character) {
        int cells = stringLengthInCells(character);
        if (cells > 1) throw new IllegalArgumentException("The string must only contain one character.");
        if (cells == 0) fillLineWithCharacter(0);
        else fillLineWithCharacter(character.codePointAt(0));
    }

    /**
     * Fills current cursor row with one codepoint using current cursor format.
     *
     * @param codepoint Unicode codepoint; use 0 to clear line
     */
    public void fillLineWithCharacter(int codepoint) {
        long scrollback_i_start = this.rowToScrollbackI(this.cursor_y);
        if (this.cursor_y > this.getMinRowWithData()) {
            long previous_cell = this.scrollbackAt(scrollback_i_start - 1);
            if ((int) previous_cell != 0)
                this.scrollbackSetAt(scrollback_i_start - 1,
                        previous_cell + Format.LINE_BREAK_FLAG + Format.FORMAT_CONTINUATION_FLAG);
        }
        if (codepoint == 0) this.clearLine(scrollback_i_start, this.cursor_format);
        for (int i = 0; i < this.width-1; i++) {
            this.scrollbackSetAt(scrollback_i_start + i, codepoint + cursor_format);
        }
        this.scrollbackSetAt(scrollback_i_start + this.width-1,
                codepoint + cursor_format + Format.LINE_BREAK_FLAG + Format.FORMAT_CONTINUATION_FLAG);
    }

    /**
     * Clears visible screen.
     */
    public void clearScreen() {
        if (this.getMinRowWithData() == 0) {
            clearAll();
            return;
        }
        this.scrollback_end_excl = this.rowToScrollbackI(0);
        for (int i = 0; i < this.height; i++) this.insertEmptyLineAtBottom();
    }

    /**
     * Clears both screen and scrollback to initial empty state.
     */
    public void clearAll() {
        this.scrollback_end_excl = (long) this.width * this.height;
        for (int i = 0; i < this.width * this.height; i++) {
            this.scrollback[i] = i % this.width == 0 ? Format.LINE_BREAK_FLAG : 0L;
        }
    }

    // Line breaks should be handled by the caller
    // Repeatedly calling this is not the same as
    /**
     * Overwrites text starting at cursor with current format and updates cursor column.
     *
     * Input must not contain newline characters.
     *
     * @param input text to write
     * @throws IllegalArgumentException if input contains a newline
     */
    public void overwriteTextAtCursor(String input) {
        if (input.isEmpty()) return;
        if (input.contains("\n")) throw new IllegalArgumentException("Input cannot contain newlines.");
        long scrollback_i_starting_row = this.rowToScrollbackI(this.cursor_y);
        long scrollback_i_starting_cell = scrollback_i_starting_row + this.cursor_x;
        long cell_at_cursor = this.scrollbackAt(scrollback_i_starting_cell);
        long format_continuation = cell_at_cursor & Format.FORMAT_CONTINUATION_FLAG;
        // If the format changes, user is not simply extending the line
        if ((cell_at_cursor & Format.FORMAT_MASK) != this.cursor_format) format_continuation = 0;
        // If the cusror is off-line, extend the line to cursor.
        if ((int)cell_at_cursor == 0 && this.cursor_x > 0) {
            long cell = this.scrollbackAt(scrollback_i_starting_cell - 1);
            // Fast path for printing characters one by one
            if ((cell & Format.LINE_BREAK_FLAG) != 0) {
                this.scrollbackSetAt(scrollback_i_starting_cell - 1, cell - Format.LINE_BREAK_FLAG);
            }
            else for (long i = scrollback_i_starting_row; i < scrollback_i_starting_cell; i++) {
                cell = this.scrollbackAt(i);
                if ((int)cell == 0) cell += SPACE_UNICODE;
                cell -= cell & Format.LINE_BREAK_FLAG;
                this.scrollbackSetAt(i, cell);
            }
        }
        long scrollback_i = scrollback_i_starting_cell;

        int col = this.cursor_x;
        for (int i = 0; i < input.length(); i++) {
            col = this.scrollbackIToCol(scrollback_i);
            int codepoint = input.codePointAt(i);
            boolean wide = i+1 < input.length() && input.codePointCount(i, i+2) == 1;
            if (wide) i++;

            if (scrollback_i == this.scrollback_end_excl) this.insertEmptyLineAtBottom();

            long new_cell = codepoint + this.cursor_format;

            if (i == input.length()-1) {
                // Last character -> need to put a line break if next cell is empty or
                // at end of line and there was a line break or an empty cell there.
                boolean should_line_break = false;
                long old_cell = this.scrollbackAt(scrollback_i);
                if ((old_cell & Format.LINE_BREAK_FLAG) != 0) should_line_break = true;
                else if ((int)old_cell == 0) should_line_break = true;
                else if (scrollback_i+1 != this.scrollback_end_excl && (int)this.scrollbackAt(scrollback_i+1) == 0)
                    should_line_break = true;
                if (should_line_break) new_cell += Format.LINE_BREAK_FLAG + format_continuation;
            }

            this.scrollbackSetAt(scrollback_i, new_cell);
            scrollback_i++;
        }

        this.cursor_x = col;

    }


    //</editor-fold>

}
