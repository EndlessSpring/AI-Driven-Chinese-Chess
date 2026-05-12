package com.example.chess.model;

/**
 * 计时器状态
 * 记录红方和黑方各自的剩余时间（毫秒）
 * 前端根据此数据渲染倒计时
 */
public class TimerState {
    /** 红方剩余时间（毫秒） */
    private long redTime;
    /** 黑方剩余时间（毫秒） */
    private long blackTime;
    /** 当前轮到哪方走棋："RED" 或 "BLACK" */
    private String currentTurn;
    /** 游戏是否已结束（结束时计时器停止） */
    private boolean gameOver;

    public TimerState() {}

    public TimerState(long redTime, long blackTime, String currentTurn, boolean gameOver) {
        this.redTime = redTime;
        this.blackTime = blackTime;
        this.currentTurn = currentTurn;
        this.gameOver = gameOver;
    }

    public long getRedTime() { return redTime; }
    public void setRedTime(long redTime) { this.redTime = redTime; }
    public long getBlackTime() { return blackTime; }
    public void setBlackTime(long blackTime) { this.blackTime = blackTime; }
    public String getCurrentTurn() { return currentTurn; }
    public void setCurrentTurn(String currentTurn) { this.currentTurn = currentTurn; }
    public boolean isGameOver() { return gameOver; }
    public void setGameOver(boolean gameOver) { this.gameOver = gameOver; }
}
