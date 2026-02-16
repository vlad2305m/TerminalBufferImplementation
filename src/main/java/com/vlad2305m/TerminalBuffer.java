package com.vlad2305m;

/*
 * Terminal buffer which handles the storage of formatted text and laying it out to lines.
 * The screen uses standard coordinates where x is right and y is down.
 */
public class TerminalBuffer {
    // Whether to throw exceptions (for debugging) or handle errors gracefully by default. This should be project-wide.
    public static boolean DEFAULT_THROW = true;

    // Screen dimensions
    private int width = 120;
    private int height = 80;

    private int cursor_x = 0;
    private int cursor_y = 0;

    public TerminalBuffer() {}
    public TerminalBuffer(int width, int height) {
        this.width = width;
        this.height = height;
    }


    //<editor-fold desc="Cursor logic">

    public int getCursorX() {
        return cursor_x;
    }

    public int getCursorY() {
        return cursor_y;
    }

    public int setCursorX(int cursor_x) { return this.setCursorX(cursor_x, DEFAULT_THROW); }
    public int setCursorX(int cursor_x, boolean throw_) {
        int new_cursor_x = Math.clamp(cursor_x, 0, this.width-1);
        // Set the cursor, then error. Can be moved below the if statement is the desired catch behavior is noop.
        this.cursor_x = new_cursor_x;
        if (throw_ && new_cursor_x != cursor_x)
            throw new ArrayIndexOutOfBoundsException(
                    "Requested cursor x = "+cursor_x+" outside of screen of width "+this.width+" ."
            );
        return new_cursor_x;
    }

    public int setCursorY(int cursor_y) { return this.setCursorY(cursor_y, DEFAULT_THROW); }
    public int setCursorY(int cursor_y, boolean throw_) {
        int new_cursor_y = Math.clamp(cursor_y, 0, this.height-1);
        // Set the cursor, then error. Can be moved below the if statement is the desired catch behavior is noop.
        this.cursor_y = new_cursor_y;
        if (throw_ && new_cursor_y != cursor_y)
            throw new ArrayIndexOutOfBoundsException(
                    "Requested cursor y = "+cursor_y+" outside of screen of height "+this.height+" ."
            );
        return new_cursor_y;
    }

    public void moveCursorLeft(int offset) { moveCursorLeft(offset, DEFAULT_THROW); }
    public void moveCursorLeft(int offset, boolean throw_) {
        setCursorX(this.cursor_x - offset, throw_);
    }

    public void moveCursorRight(int offset) { moveCursorRight(offset, DEFAULT_THROW); }
    public void moveCursorRight(int offset, boolean throw_) {
        setCursorX(this.cursor_x + offset, throw_);
    }

    public void moveCursorUp(int offset) { moveCursorUp(offset, DEFAULT_THROW); }
    public void moveCursorUp(int offset, boolean throw_) {
        setCursorY(this.cursor_y - offset, throw_);
    }

    public void moveCursorDown(int offset) { moveCursorDown(offset, DEFAULT_THROW); }
    public void moveCursorDown(int offset, boolean throw_) {
        setCursorY(this.cursor_y + offset, throw_);
    }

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

    public Vec2i getCursorPosition() {
        return new Vec2i(this.cursor_x, this.cursor_y);
    }

    public Vec2i setCursorPosition(Vec2i position) { return setCursorPosition(position, DEFAULT_THROW); }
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
