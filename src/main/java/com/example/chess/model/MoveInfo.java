package com.example.chess.model;

/**
 * 走法信息 DTO
 * 记录一步棋的起始位置和目标位置，用于 JSON 序列化传给前端
 * 前端可以据此高亮显示走法的起止位置
 */
public class MoveInfo {
    /** 起始行 */
    private int fromRow;
    /** 起始列 */
    private int fromCol;
    /** 目标行 */
    private int toRow;
    /** 目标列 */
    private int toCol;

    public MoveInfo() {}

    public MoveInfo(int fromRow, int fromCol, int toRow, int toCol) {
        this.fromRow = fromRow;
        this.fromCol = fromCol;
        this.toRow = toRow;
        this.toCol = toCol;
    }

    public int getFromRow() { return fromRow; }
    public void setFromRow(int fromRow) { this.fromRow = fromRow; }
    public int getFromCol() { return fromCol; }
    public void setFromCol(int fromCol) { this.fromCol = fromCol; }
    public int getToRow() { return toRow; }
    public void setToRow(int toRow) { this.toRow = toRow; }
    public int getToCol() { return toCol; }
    public void setToCol(int toCol) { this.toCol = toCol; }
}
