package com.example.chess.model;

/**
 * 棋盘上的位置
 * row: 行号（0-9，0 是最上方，即黑方底线）
 * col: 列号（0-8，0 是最左边）
 */
public class Position {
    private int row;
    private int col;

    public Position() {}

    public Position(int row, int col) {
        this.row = row;
        this.col = col;
    }

    public int getRow() { return row; }
    public void setRow(int row) { this.row = row; }
    public int getCol() { return col; }
    public void setCol(int col) { this.col = col; }

    /**
     * 判断位置是否在棋盘范围内（0<=row<=9, 0<=col<=8）
     */
    public boolean isValid() {
        return row >= 0 && row <= 9 && col >= 0 && col <= 8;
    }

    /**
     * 判断是否在九宫格内
     * 黑方九宫：row 0-2, col 3-5
     * 红方九宫：row 7-9, col 3-5
     */
    public boolean isInPalace(PieceColor color) {
        if (col < 3 || col > 5) return false;
        if (color == PieceColor.BLACK) return row >= 0 && row <= 2;
        return row >= 7 && row <= 9;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Position p = (Position) o;
        return row == p.row && col == p.col;
    }

    @Override
    public int hashCode() {
        return row * 31 + col;
    }

    @Override
    public String toString() {
        return "(" + row + "," + col + ")";
    }
}
