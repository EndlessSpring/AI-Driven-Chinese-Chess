package com.example.chess.model;

/**
 * AI 提示候选走法
 * 用于"提示"功能，返回多个候选走法供玩家选择
 * 包含走法坐标、评分和人类可读的走法描述
 */
public class HintMove {
    /** 起始行 */
    private int fromRow;
    /** 起始列 */
    private int fromCol;
    /** 目标行 */
    private int toRow;
    /** 目标列 */
    private int toCol;
    /** AI 评估分数（越高越好） */
    private int score;
    /** 走法的中文描述，如 "車(9,0)→(0,0)" */
    private String moveText;

    public HintMove() {}

    public HintMove(int fromRow, int fromCol, int toRow, int toCol, int score, String moveText) {
        this.fromRow = fromRow;
        this.fromCol = fromCol;
        this.toRow = toRow;
        this.toCol = toCol;
        this.score = score;
        this.moveText = moveText;
    }

    public int getFromRow() { return fromRow; }
    public void setFromRow(int fromRow) { this.fromRow = fromRow; }
    public int getFromCol() { return fromCol; }
    public void setFromCol(int fromCol) { this.fromCol = fromCol; }
    public int getToRow() { return toRow; }
    public void setToRow(int toRow) { this.toRow = toRow; }
    public int getToCol() { return toCol; }
    public void setToCol(int toCol) { this.toCol = toCol; }
    public int getScore() { return score; }
    public void setScore(int score) { this.score = score; }
    public String getMoveText() { return moveText; }
    public void setMoveText(String moveText) { this.moveText = moveText; }
}
