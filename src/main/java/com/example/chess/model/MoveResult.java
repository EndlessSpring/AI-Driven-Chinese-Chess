package com.example.chess.model;

import java.util.List;

/**
 * 走棋结果
 * 包含走棋是否成功、错误信息、当前棋盘状态、是否将军、是否将死等
 * 同时承载提示、计时器等扩展数据
 */
public class MoveResult {
    /** 是否走棋成功 */
    private boolean success;
    /** 错误信息（走棋失败时） */
    private String message;
    /** 当前棋盘上每个位置的棋子（二维数组，null 表示空位） */
    private String[][] board;
    /** 当前轮到哪方走棋 */
    private String currentTurn;
    /** 是否将军 */
    private boolean check;
    /** 是否将死（游戏结束） */
    private boolean checkmate;
    /** 获胜方（将死时有值） */
    private String winner;

    /** 玩家走棋信息 */
    private MoveInfo playerMove;
    /** AI 走棋信息 */
    private MoveInfo aiMove;

    /** AI 提示的唯一最佳走法 */
    private HintMove hintMove;

    /** 计时器状态 */
    private TimerState timerState;

    public boolean isSuccess() { return success; }
    public void setSuccess(boolean success) { this.success = success; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public String[][] getBoard() { return board; }
    public void setBoard(String[][] board) { this.board = board; }
    public String getCurrentTurn() { return currentTurn; }
    public void setCurrentTurn(String currentTurn) { this.currentTurn = currentTurn; }
    public boolean isCheck() { return check; }
    public void setCheck(boolean check) { this.check = check; }
    public boolean isCheckmate() { return checkmate; }
    public void setCheckmate(boolean checkmate) { this.checkmate = checkmate; }
    public String getWinner() { return winner; }
    public void setWinner(String winner) { this.winner = winner; }
    public MoveInfo getPlayerMove() { return playerMove; }
    public void setPlayerMove(MoveInfo playerMove) { this.playerMove = playerMove; }
    public MoveInfo getAiMove() { return aiMove; }
    public void setAiMove(MoveInfo aiMove) { this.aiMove = aiMove; }
    public HintMove getHintMove() { return hintMove; }
    public void setHintMove(HintMove hintMove) { this.hintMove = hintMove; }
    public TimerState getTimerState() { return timerState; }
    public void setTimerState(TimerState timerState) { this.timerState = timerState; }
}
