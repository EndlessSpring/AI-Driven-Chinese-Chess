package com.example.chess.service;

import com.example.chess.model.*;
import org.springframework.stereotype.Service;

import javax.servlet.http.HttpSession;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 游戏服务层
 *
 * 职责：
 * 1. 管理游戏会话（棋盘、模式、难度）
 * 2. 处理走棋逻辑（玩家走棋、AI 应手）
 * 3. 管理走棋历史（悔棋快照）
 * 4. AI 提示（返回唯一最佳走法，含去重逻辑）
 * 5. 计时器管理（每方固定 15 分钟）
 */
@Service
public class GameService {

    // ========== Session Key 常量 ==========
    private static final String BOARD_KEY = "chess_board";
    private static final String MODE_KEY = "chess_game_mode";
    private static final String DIFFICULTY_KEY = "chess_difficulty";
    private static final String HISTORY_KEY = "chess_history";
    /** 计时器：红方剩余毫秒 */
    private static final String TIMER_RED_KEY = "chess_timer_red";
    /** 计时器：黑方剩余毫秒 */
    private static final String TIMER_BLACK_KEY = "chess_timer_black";
    /** 计时器：上一步走棋的系统时间戳（毫秒） */
    private static final String TIMER_LAST_KEY = "chess_timer_last";
    /** 计时器：游戏是否已结束 */
    private static final String TIMER_GAMEOVER_KEY = "chess_timer_gameover";
    /** 历史局面哈希列表（用于重复局面检测） */
    private static final String HASH_HISTORY_KEY = "chess_hash_history";

    /** 每方固定时间：15 分钟（毫秒） */
    private static final long INITIAL_TIME = 15 * 60 * 1000L;

    private final AiEngine aiEngine;

    public GameService(AiEngine aiEngine) {
        this.aiEngine = aiEngine;
    }

    // ========== 游戏模式管理 ==========

    public GameMode getGameMode(HttpSession session) {
        GameMode mode = (GameMode) session.getAttribute(MODE_KEY);
        return mode != null ? mode : GameMode.PVP;
    }

    public MoveResult setGameMode(HttpSession session, GameMode mode) {
        session.setAttribute(MODE_KEY, mode);
        return resetGame(session);
    }

    // ========== 难度管理 ==========

    public Difficulty getDifficulty(HttpSession session) {
        Difficulty diff = (Difficulty) session.getAttribute(DIFFICULTY_KEY);
        return diff != null ? diff : Difficulty.MEDIUM;
    }

    public void setDifficulty(HttpSession session, Difficulty difficulty) {
        session.setAttribute(DIFFICULTY_KEY, difficulty);
    }

    // ========== 计时器管理 ==========

    /**
     * 初始化计时器（新游戏时调用）
     * 每方 15 分钟，记录当前时间戳作为起始点
     */
    private void initTimer(HttpSession session) {
        session.setAttribute(TIMER_RED_KEY, INITIAL_TIME);
        session.setAttribute(TIMER_BLACK_KEY, INITIAL_TIME);
        session.setAttribute(TIMER_LAST_KEY, System.currentTimeMillis());
        session.setAttribute(TIMER_GAMEOVER_KEY, false);
    }

    /**
     * 更新计时器：计算从上次走棋到现在经过的时间，从当前走棋方扣除
     * 如果某方时间耗尽，返回该方的对手获胜
     *
     * @return 如果超时判负，返回获胜方名称（如"红方"）；否则返回 null
     */
    private String updateTimer(HttpSession session, PieceColor justMoved) {
        Boolean gameOver = (Boolean) session.getAttribute(TIMER_GAMEOVER_KEY);
        if (gameOver != null && gameOver) return null;

        Long lastTime = (Long) session.getAttribute(TIMER_LAST_KEY);
        if (lastTime == null) return null;

        long now = System.currentTimeMillis();
        long elapsed = now - lastTime;

        // 从刚走完的一方扣除时间
        if (justMoved == PieceColor.RED) {
            Long redTime = (Long) session.getAttribute(TIMER_RED_KEY);
            redTime = Math.max(0, redTime - elapsed);
            session.setAttribute(TIMER_RED_KEY, redTime);
            if (redTime <= 0) {
                session.setAttribute(TIMER_GAMEOVER_KEY, true);
                return "黑方";
            }
        } else {
            Long blackTime = (Long) session.getAttribute(TIMER_BLACK_KEY);
            blackTime = Math.max(0, blackTime - elapsed);
            session.setAttribute(TIMER_BLACK_KEY, blackTime);
            if (blackTime <= 0) {
                session.setAttribute(TIMER_GAMEOVER_KEY, true);
                return "红方";
            }
        }

        session.setAttribute(TIMER_LAST_KEY, now);
        return null;
    }

    /**
     * 获取当前计时器状态
     * 如果游戏进行中，实时计算当前走棋方已消耗的时间
     */
    public TimerState getTimerState(HttpSession session) {
        Long redTime = (Long) session.getAttribute(TIMER_RED_KEY);
        Long blackTime = (Long) session.getAttribute(TIMER_BLACK_KEY);
        Long lastTime = (Long) session.getAttribute(TIMER_LAST_KEY);
        Boolean gameOver = (Boolean) session.getAttribute(TIMER_GAMEOVER_KEY);

        if (redTime == null) redTime = INITIAL_TIME;
        if (blackTime == null) blackTime = INITIAL_TIME;
        if (gameOver == null) gameOver = false;

        Board board = getBoard(session);
        String turn = board.getCurrentTurn() == PieceColor.RED ? "RED" : "BLACK";

        // 如果游戏进行中，计算当前走棋方已消耗的时间
        if (!gameOver && lastTime != null) {
            long elapsed = System.currentTimeMillis() - lastTime;
            if (board.getCurrentTurn() == PieceColor.RED) {
                redTime = Math.max(0, redTime - elapsed);
            } else {
                blackTime = Math.max(0, blackTime - elapsed);
            }
        }

        return new TimerState(redTime, blackTime, turn, gameOver);
    }

    // ========== 走棋历史（悔棋用快照） ==========

    @SuppressWarnings("unchecked")
    private List<Object[]> getHistory(HttpSession session) {
        List<Object[]> history = (List<Object[]>) session.getAttribute(HISTORY_KEY);
        if (history == null) {
            history = new ArrayList<Object[]>();
            session.setAttribute(HISTORY_KEY, history);
        }
        return history;
    }

    private void saveSnapshot(HttpSession session, Board board) {
        List<Object[]> history = getHistory(session);
        String[][] boardCopy = new String[10][9];
        String[][] src = board.getBoardArray();
        for (int r = 0; r < 10; r++) {
            System.arraycopy(src[r], 0, boardCopy[r], 0, 9);
        }
        history.add(new Object[]{boardCopy, board.getCurrentTurn()});
    }

    // ========== 局面哈希历史（重复检测） ==========

    @SuppressWarnings("unchecked")
    private List<Long> getHashHistory(HttpSession session) {
        List<Long> hashes = (List<Long>) session.getAttribute(HASH_HISTORY_KEY);
        if (hashes == null) {
            hashes = new ArrayList<Long>();
            session.setAttribute(HASH_HISTORY_KEY, hashes);
        }
        return hashes;
    }

    private void recordHash(HttpSession session, Board board) {
        getHashHistory(session).add(board.computeHash());
    }

    // ========== 悔棋 ==========

    public MoveResult undo(HttpSession session) {
        List<Object[]> history = getHistory(session);
        if (history.isEmpty()) {
            MoveResult result = new MoveResult();
            result.setSuccess(false);
            result.setMessage("没有可以撤销的走棋");
            return result;
        }

        history.remove(history.size() - 1);

        Board board;
        if (history.isEmpty()) {
            board = new Board();
        } else {
            Object[] snapshot = history.get(history.size() - 1);
            String[][] boardData = (String[][]) snapshot[0];
            PieceColor turn = (PieceColor) snapshot[1];
            board = new Board();
            String[][] dest = board.getBoardArray();
            for (int r = 0; r < 10; r++) {
                System.arraycopy(boardData[r], 0, dest[r], 0, 9);
            }
            board.setCurrentTurn(turn);
        }

        session.setAttribute(BOARD_KEY, board);

        // 同步删除哈希历史的最后一条
        List<Long> hashes = getHashHistory(session);
        if (!hashes.isEmpty()) {
            hashes.remove(hashes.size() - 1);
        }

        MoveResult result = buildResult(board, true, null);
        result.setMessage("悔棋成功");
        return result;
    }

    // ========== 棋盘管理 ==========

    public Board getBoard(HttpSession session) {
        Board board = (Board) session.getAttribute(BOARD_KEY);
        if (board == null) {
            board = new Board();
            session.setAttribute(BOARD_KEY, board);
        }
        return board;
    }

    public MoveResult resetGame(HttpSession session) {
        Board board = new Board();
        session.setAttribute(BOARD_KEY, board);
        session.setAttribute(HISTORY_KEY, new ArrayList<Object[]>());
        session.setAttribute(HASH_HISTORY_KEY, new ArrayList<Long>());
        initTimer(session);
        MoveResult result = buildResult(board, true, null);
        result.setTimerState(getTimerState(session));
        return result;
    }

    public MoveResult getGameState(HttpSession session) {
        Board board = getBoard(session);
        MoveResult result = buildResult(board, true, null);
        result.setTimerState(getTimerState(session));
        return result;
    }

    public List<int[]> getValidMoves(HttpSession session, int row, int col) {
        Board board = getBoard(session);
        return board.getValidMoves(row, col);
    }

    // ========== 走棋逻辑 ==========

    /**
     * 执行玩家走棋
     * 流程：校验 → 记录快照 → 执行走棋 → 更新计时器 → 检查将军/将死
     */
    public MoveResult makeMove(HttpSession session, int fromRow, int fromCol, int toRow, int toCol) {
        Board board = getBoard(session);

        // 检查计时器是否已超时
        Boolean gameOver = (Boolean) session.getAttribute(TIMER_GAMEOVER_KEY);
        if (gameOver != null && gameOver) {
            MoveResult result = buildResult(board, false, "游戏已结束");
            result.setTimerState(getTimerState(session));
            return result;
        }

        // 走棋前保存快照
        saveSnapshot(session, board);

        PieceColor movingColor = board.getCurrentTurn();

        // 执行走棋
        String error = board.move(fromRow, fromCol, toRow, toCol);

        if (error != null) {
            List<Object[]> history = getHistory(session);
            if (!history.isEmpty()) history.remove(history.size() - 1);
            MoveResult result = buildResult(board, false, error);
            result.setTimerState(getTimerState(session));
            return result;
        }

        // 更新计时器：从刚走完的一方扣除时间
        String timeWinner = updateTimer(session, movingColor);

        // 记录局面哈希
        recordHash(session, board);

        MoveInfo playerMoveInfo = new MoveInfo(fromRow, fromCol, toRow, toCol);

        PieceColor opponentColor = (movingColor == PieceColor.RED) ? PieceColor.BLACK : PieceColor.RED;
        boolean isCheck = board.isGeneralInCheck(opponentColor);
        boolean isCheckmate = false;
        String winner = null;

        if (isCheck) {
            isCheckmate = board.isCheckmate(opponentColor);
            if (isCheckmate) winner = Board.getColorName(movingColor);
        } else {
            if (!board.hasAnyLegalMove(opponentColor)) {
                isCheckmate = true;
                winner = Board.getColorName(movingColor);
            }
        }

        // 计时器超时判负
        if (timeWinner != null) {
            isCheckmate = true;
            winner = timeWinner;
        }

        if (isCheckmate) {
            session.setAttribute(TIMER_GAMEOVER_KEY, true);
        }

        MoveResult result = buildResult(board, true, null);
        result.setPlayerMove(playerMoveInfo);
        result.setCheck(isCheck);
        result.setCheckmate(isCheckmate);
        result.setWinner(winner);
        result.setTimerState(getTimerState(session));
        return result;
    }

    /**
     * 执行 AI 应手
     */
    public MoveResult makeAiMove(HttpSession session) {
        Board board = getBoard(session);
        Difficulty difficulty = getDifficulty(session);

        if (board.getCurrentTurn() != PieceColor.BLACK) {
            MoveResult result = buildResult(board, true, null);
            result.setTimerState(getTimerState(session));
            return result;
        }

        int[] aiBestMove = aiEngine.findBestMove(board, PieceColor.BLACK, difficulty.getDepth());

        if (aiBestMove == null) {
            MoveResult result = buildResult(board, true, null);
            result.setCheckmate(true);
            result.setWinner(Board.getColorName(PieceColor.RED));
            session.setAttribute(TIMER_GAMEOVER_KEY, true);
            result.setTimerState(getTimerState(session));
            return result;
        }

        MoveInfo aiMoveInfo = new MoveInfo(aiBestMove[0], aiBestMove[1], aiBestMove[2], aiBestMove[3]);

        // 执行 AI 走棋
        board.forceMove(aiBestMove[0], aiBestMove[1], aiBestMove[2], aiBestMove[3]);

        // 更新计时器
        String timeWinner = updateTimer(session, PieceColor.BLACK);

        // 记录哈希
        recordHash(session, board);

        boolean isCheck = board.isGeneralInCheck(PieceColor.RED);
        boolean isCheckmate = false;
        String winner = null;

        if (isCheck) {
            isCheckmate = board.isCheckmate(PieceColor.RED);
            if (isCheckmate) winner = Board.getColorName(PieceColor.BLACK);
        } else {
            if (!board.hasAnyLegalMove(PieceColor.RED)) {
                isCheckmate = true;
                winner = Board.getColorName(PieceColor.BLACK);
            }
        }

        if (timeWinner != null) {
            isCheckmate = true;
            winner = timeWinner;
        }

        if (isCheckmate) {
            session.setAttribute(TIMER_GAMEOVER_KEY, true);
        }

        MoveResult result = buildResult(board, true, null);
        result.setAiMove(aiMoveInfo);
        result.setCheck(isCheck);
        result.setCheckmate(isCheckmate);
        result.setWinner(winner);
        result.setTimerState(getTimerState(session));
        return result;
    }

    // ========== AI 提示（返回唯一最佳走法） ==========

    /**
     * 获取 AI 提示
     * 使用 findBestMove 直接获取唯一最佳走法
     * 如果最佳走法会导致重复局面，则尝试次优走法
     */
    public MoveResult getHint(HttpSession session) {
        Board board = getBoard(session);
        Difficulty difficulty = getDifficulty(session);

        if (board.getCurrentTurn() != PieceColor.RED) {
            MoveResult result = new MoveResult();
            result.setSuccess(false);
            result.setMessage("现在不是红方走棋");
            return result;
        }

        // 获取历史局面哈希，用于去重
        List<Long> hashHistory = getHashHistory(session);
        Set<Long> recentHashes = new HashSet<Long>();
        int start = Math.max(0, hashHistory.size() - 12);
        for (int i = start; i < hashHistory.size(); i++) {
            recentHashes.add(hashHistory.get(i));
        }

        // 获取前5个候选走法，从中选出不会导致重复局面的最佳走法
        List<int[]> topMoves = aiEngine.findTopMoves(board, PieceColor.RED, difficulty.getDepth(), 5);

        for (int[] move : topMoves) {
            // 模拟走法，计算新局面的哈希
            Board simulated = board.copy();
            simulated.forceMove(move[0], move[1], move[2], move[3]);
            long newHash = simulated.computeHash();

            // 如果新局面与最近的历史局面重复，跳过
            if (recentHashes.contains(newHash)) continue;

            // 找到不重复的最佳走法，构建提示信息
            String piece = board.getPiece(move[0], move[1]);
            String captured = board.getCapturedPiece(move[2], move[3]);
            String pieceName = Board.getPieceDisplayName(piece);
            String moveText = pieceName + "(" + move[0] + "," + move[1] + ")→(" + move[2] + "," + move[3] + ")";
            if (captured != null) {
                moveText += " 吃" + Board.getPieceDisplayName(captured);
            }

            HintMove hint = new HintMove(move[0], move[1], move[2], move[3], move[4], moveText);
            MoveResult result = buildResult(board, true, null);
            result.setHintMove(hint);
            return result;
        }

        // 所有走法都会导致重复局面，返回第一个（不让游戏卡住）
        if (!topMoves.isEmpty()) {
            int[] move = topMoves.get(0);
            String piece = board.getPiece(move[0], move[1]);
            String pieceName = Board.getPieceDisplayName(piece);
            String moveText = pieceName + "(" + move[0] + "," + move[1] + ")→(" + move[2] + "," + move[3] + ")";
            HintMove hint = new HintMove(move[0], move[1], move[2], move[3], move[4], moveText);
            MoveResult result = buildResult(board, true, null);
            result.setHintMove(hint);
            return result;
        }

        MoveResult result = new MoveResult();
        result.setSuccess(false);
        result.setMessage("无合法走法");
        return result;
    }

    // ========== 工具方法 ==========

    private MoveResult buildResult(Board board, boolean success, String message) {
        MoveResult result = new MoveResult();
        result.setSuccess(success);
        result.setMessage(message);
        result.setBoard(board.toDisplayArray());
        result.setCurrentTurn(board.getCurrentTurn() == PieceColor.RED ? "RED" : "BLACK");
        return result;
    }
}
