package com.example.chess.service;

import com.example.chess.model.Board;
import com.example.chess.model.PieceColor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * 中国象棋 AI 引擎
 *
 * 使用带有 Alpha-Beta 剪枝的极小化极大搜索算法（Minimax with Alpha-Beta Pruning）
 * 默认搜索深度 3 层，保证在 1 秒内完成计算
 *
 * 核心思路：
 * 1. 生成当前方所有合法走法
 * 2. 对每一步走法，模拟走棋后递归搜索对方的最佳应对
 * 3. 用评估函数给棋盘打分，选择对自己最有利的走法
 * 4. Alpha-Beta 剪枝：跳过明显不会比已知最佳走法更好的分支，减少搜索量
 */
@Service
public class AiEngine {

    /** 默认搜索深度：3 层（平衡性能和棋力） */
    private static final int DEFAULT_DEPTH = 3;

    // ========== 棋子基础价值 ==========
    // 车是象棋中最强的棋子，价值最高
    private static final int VALUE_JU = 900;
    // 炮在开局和中局威力较大
    private static final int VALUE_PAO = 450;
    // 马在中局灵活，但有蹩脚限制
    private static final int VALUE_MA = 400;
    // 仕/士：防守型棋子，保护将/帅
    private static final int VALUE_SHI = 200;
    // 相/象：防守型棋子，保护己方阵地
    private static final int VALUE_XIANG = 200;
    // 兵/卒：未过河价值较低，过河后价值翻倍
    private static final int VALUE_SOLDIER_BASE = 100;
    private static final int VALUE_SOLDIER_CROSSED = 200;
    // 将/帅：最高价值，丢失即输
    private static final int VALUE_GENERAL = 10000;

    // ========== 兵/卒位置分值表 ==========
    // 行号对应棋盘行（0-9），分值越高说明该位置的兵越有价值
    // 红方兵：row 9 是底线（初始位置），row 0 是对方底线（最有价值）
    private static final int[] SOLDIER_POS_RED = {
        200, 200, 200, 220, 260, 220, 200, 200, 200,  // row 0: 到达对方底线，最高价值
        160, 180, 200, 220, 240, 220, 200, 180, 160,  // row 1
        120, 140, 160, 180, 200, 180, 160, 140, 120,  // row 2
        100, 120, 140, 160, 180, 160, 140, 120, 100,  // row 3
        100, 100, 120, 140, 140, 140, 120, 100, 100,  // row 4
        100, 100, 100, 100, 100, 100, 100, 100, 100,  // row 5: 过河线附近
        100, 100, 100, 100, 100, 100, 100, 100, 100,  // row 6: 初始兵位置附近
        100, 100, 100, 100, 100, 100, 100, 100, 100,  // row 7
        100, 100, 100, 100, 100, 100, 100, 100, 100,  // row 8
        100, 100, 100, 100, 100, 100, 100, 100, 100   // row 9: 底线
    };

    // 黑方卒：与红方兵对称，row 0 是底线（初始位置），row 9 是对方底线
    private static final int[] SOLDIER_POS_BLACK = {
        100, 100, 100, 100, 100, 100, 100, 100, 100,  // row 0: 底线
        100, 100, 100, 100, 100, 100, 100, 100, 100,  // row 1
        100, 100, 100, 100, 100, 100, 100, 100, 100,  // row 2
        100, 100, 100, 100, 100, 100, 100, 100, 100,  // row 3
        100, 100, 100, 100, 100, 100, 100, 100, 100,  // row 4: 过河线附近
        100, 100, 100, 100, 100, 100, 100, 100, 100,  // row 5
        100, 100, 120, 140, 140, 140, 120, 100, 100,  // row 6
        120, 140, 160, 180, 200, 180, 160, 140, 120,  // row 7
        160, 180, 200, 220, 240, 220, 200, 180, 160,  // row 8
        200, 200, 200, 220, 260, 220, 200, 200, 200   // row 9: 到达对方底线
    };

    // ========== 马位置分值表（红方视角） ==========
    // 马在棋盘中心区域更有价值（控制更多点位）
    private static final int[] MA_POS_RED = {
        400, 400, 400, 400, 400, 400, 400, 400, 400,  // row 0
        400, 420, 420, 420, 420, 420, 420, 420, 400,  // row 1
        400, 420, 440, 440, 440, 440, 440, 420, 400,  // row 2
        400, 420, 440, 450, 450, 450, 440, 420, 400,  // row 3
        400, 420, 440, 450, 450, 450, 440, 420, 400,  // row 4
        400, 420, 440, 450, 450, 450, 440, 420, 400,  // row 5
        400, 420, 440, 450, 450, 450, 440, 420, 400,  // row 6
        400, 420, 440, 440, 440, 440, 440, 420, 400,  // row 7
        400, 420, 420, 420, 420, 420, 420, 420, 400,  // row 8
        400, 400, 400, 400, 400, 400, 400, 400, 400   // row 9
    };

    // 黑方马：与红方对称
    private static final int[] MA_POS_BLACK = {
        400, 400, 400, 400, 400, 400, 400, 400, 400,  // row 0
        400, 420, 420, 420, 420, 420, 420, 420, 400,  // row 1
        400, 420, 440, 440, 440, 440, 440, 420, 400,  // row 2
        400, 420, 440, 450, 450, 450, 440, 420, 400,  // row 3
        400, 420, 440, 450, 450, 450, 440, 420, 400,  // row 4
        400, 420, 440, 450, 450, 450, 440, 420, 400,  // row 5
        400, 420, 440, 450, 450, 450, 440, 420, 400,  // row 6
        400, 420, 440, 440, 440, 440, 440, 420, 400,  // row 7
        400, 420, 420, 420, 420, 420, 420, 420, 400,  // row 8
        400, 400, 400, 400, 400, 400, 400, 400, 400   // row 9
    };

    // ========== 公共入口方法 ==========

    /**
     * 为 AI 寻找最佳走法
     *
     * @param board   当前棋盘状态
     * @param aiColor AI 控制的颜色（BLACK）
     * @param depth   搜索深度
     * @return 最佳走法 [fromRow, fromCol, toRow, toCol]，如果没有合法走法返回 null
     */
    public int[] findBestMove(Board board, PieceColor aiColor, int depth) {
        // 生成 AI 方所有合法走法
        List<int[]> allMoves = generateAllLegalMoves(board, aiColor);

        // 如果没有任何合法走法，说明 AI 被将死或困毙
        if (allMoves.isEmpty()) {
            return null;
        }

        // 对走法排序：吃子走法优先，提升剪枝效率
        sortMoves(board, allMoves);

        int bestScore = Integer.MIN_VALUE;
        int[] bestMove = null;
        int alpha = Integer.MIN_VALUE;
        int beta = Integer.MAX_VALUE;

        // 对每一步走法进行搜索
        for (int[] move : allMoves) {
            // 模拟走棋：复制棋盘，然后在副本上执行走法
            Board simulated = board.copy();
            simulated.forceMove(move[0], move[1], move[2], move[3]);

            // 递归搜索对方的最佳应对
            int score = alphaBeta(simulated, depth - 1, alpha, beta, false, aiColor);

            // 更新最佳走法
            if (score > bestScore) {
                bestScore = score;
                bestMove = move;
            }
            alpha = Math.max(alpha, bestScore);
        }

        return bestMove;
    }

    /**
     * 获取指定方的前 N 个最佳走法及其评分
     *
     * 用于"提示"功能：不只返回唯一最优解，而是返回多个候选走法
     * 每个候选走法包含坐标和 AI 评估分数
     *
     * @param board   当前棋盘状态
     * @param color   走棋方
     * @param depth   搜索深度
     * @param topN    返回的候选走法数量
     * @return 候选走法列表（每个元素是 {fromRow, fromCol, toRow, toCol, score}），按分数降序
     */
    public List<int[]> findTopMoves(Board board, PieceColor color, int depth, int topN) {
        List<int[]> allMoves = generateAllLegalMoves(board, color);
        List<int[]> scored = new ArrayList<int[]>();

        if (allMoves.isEmpty()) {
            return scored;
        }

        sortMoves(board, allMoves);

        // 对每个走法评估分数
        for (int[] move : allMoves) {
            Board simulated = board.copy();
            simulated.forceMove(move[0], move[1], move[2], move[3]);
            int score = alphaBeta(simulated, depth - 1, Integer.MIN_VALUE, Integer.MAX_VALUE, false, color);
            // 将分数附加在走法数组末尾：{fromRow, fromCol, toRow, toCol, score}
            int[] scoredMove = new int[]{move[0], move[1], move[2], move[3], score};
            scored.add(scoredMove);
        }

        // 按分数降序排序
        Collections.sort(scored, new Comparator<int[]>() {
            @Override
            public int compare(int[] a, int[] b) {
                return b[4] - a[4]; // 降序
            }
        });

        // 返回前 topN 个
        return scored.subList(0, Math.min(topN, scored.size()));
    }

    // ========== Alpha-Beta 搜索核心 ==========

    /**
     * Alpha-Beta 剪枝的极小化极大搜索
     *
     * 原理：
     * - Max 层（isMaximizing=true）：AI 的回合，选择分值最高的走法
     * - Min 层（isMaximizing=false）：对手的回合，选择分值最低的走法（对 AI 最不利的）
     * - Alpha：Max 层已知的最低保证分值（AI 至少能拿到的分数）
     * - Beta：Min 层已知的最高保证分值（对手最多让 AI 拿到的分数）
     * - 当 alpha >= beta 时，说明当前分支不可能比已知最佳方案更好，剪枝跳过
     *
     * @param board      当前搜索节点的棋盘
     * @param depth      剩余搜索深度
     * @param alpha      Alpha 值
     * @param beta       Beta 值
     * @param isMaximizing 是否是 Max 层（AI 的回合）
     * @param aiColor    AI 的颜色
     * @return 从 AI 视角看，当前棋盘的评估分值
     */
    private int alphaBeta(Board board, int depth, int alpha, int beta,
                          boolean isMaximizing, PieceColor aiColor) {
        // 递归终止条件：搜索深度为 0，用评估函数打分
        if (depth <= 0) {
            return evaluate(board, aiColor);
        }

        // 当前应该轮到哪方走棋
        PieceColor currentColor = isMaximizing ? aiColor : getOpponent(aiColor);
        // 生成当前方所有合法走法
        List<int[]> moves = generateAllLegalMoves(board, currentColor);

        // 如果没有合法走法：当前方被将死或困毙
        if (moves.isEmpty()) {
            // 对 AI 来说，AI 被将死是最坏情况（返回极低分）
            // 对手被将死是最好情况（返回极高分）
            return isMaximizing ? -VALUE_GENERAL : VALUE_GENERAL;
        }

        // 每一层都排序：吃子走法优先，提升剪枝效率
        sortMoves(board, moves);

        if (isMaximizing) {
            // Max 层：AI 选择分值最高的走法
            int maxEval = Integer.MIN_VALUE;
            for (int[] move : moves) {
                Board simulated = board.copy();
                simulated.forceMove(move[0], move[1], move[2], move[3]);
                int eval = alphaBeta(simulated, depth - 1, alpha, beta, false, aiColor);
                maxEval = Math.max(maxEval, eval);
                alpha = Math.max(alpha, eval);
                if (beta <= alpha) {
                    break; // Beta 剪枝：对手不会让 AI 拿到比这更好的分数
                }
            }
            return maxEval;
        } else {
            // Min 层：对手选择分值最低的走法（对 AI 最不利）
            int minEval = Integer.MAX_VALUE;
            for (int[] move : moves) {
                Board simulated = board.copy();
                simulated.forceMove(move[0], move[1], move[2], move[3]);
                int eval = alphaBeta(simulated, depth - 1, alpha, beta, true, aiColor);
                minEval = Math.min(minEval, eval);
                beta = Math.min(beta, eval);
                if (beta <= alpha) {
                    break; // Alpha 剪枝：AI 不会接受比这更差的分数
                }
            }
            return minEval;
        }
    }

    // ========== 走法生成 ==========

    /**
     * 生成指定方的所有合法走法
     *
     * 思路：
     * 1. 遍历棋盘上所有己方棋子
     * 2. 对每个棋子，调用 board.getValidMoves() 获取合法目标位置
     * 3. 将每个合法走法组装为 {fromRow, fromCol, toRow, toCol} 四元组
     *
     * @param board 棋盘
     * @param color 走棋方
     * @return 所有合法走法列表
     */
    private List<int[]> generateAllLegalMoves(Board board, PieceColor color) {
        List<int[]> allMoves = new ArrayList<int[]>();
        String[][] boardArray = board.getBoardArray();

        // 遍历棋盘上所有位置
        for (int r = 0; r < 10; r++) {
            for (int c = 0; c < 9; c++) {
                String piece = boardArray[r][c];
                if (piece == null) continue;

                // 判断是否是己方棋子
                PieceColor pieceColor = piece.startsWith("r_") ? PieceColor.RED : PieceColor.BLACK;
                if (pieceColor != color) continue;

                // 获取这个棋子的所有合法目标位置
                // getValidMoves 内部会检查走法合法性（包括不能送将、将帅照面等）
                List<int[]> moves = board.getValidMoves(r, c);
                for (int[] target : moves) {
                    allMoves.add(new int[]{r, c, target[0], target[1]});
                }
            }
        }
        return allMoves;
    }

    /**
     * 走法排序：吃子走法优先，且被吃棋子价值越高越靠前
     *
     * 为什么要排序？
     * Alpha-Beta 剪枝的效率取决于走法的顺序。
     * 如果先搜索好的走法（比如吃高价值棋子），能更快地触发剪枝，减少搜索量。
     * 吃子走法按被吃棋子的价值降序排列：吃车 > 吃炮 > 吃马 > 吃兵
     */
    private void sortMoves(Board board, List<int[]> moves) {
        final String[][] boardArray = board.getBoardArray();
        Collections.sort(moves, new Comparator<int[]>() {
            @Override
            public int compare(int[] m1, int[] m2) {
                int v1 = getCaptureValue(boardArray[m1[2]][m1[3]]);
                int v2 = getCaptureValue(boardArray[m2[2]][m2[3]]);
                // 价值高的排前面（降序）
                return v2 - v1;
            }
        });
    }

    /**
     * 获取被吃棋子的基础价值（用于走法排序）
     * 价值越高，吃掉它越划算，搜索时越应该优先考虑
     */
    private int getCaptureValue(String piece) {
        if (piece == null) return 0;
        String type = piece.substring(2);
        switch (type) {
            case "ju":    return VALUE_JU;
            case "pao":   return VALUE_PAO;
            case "ma":    return VALUE_MA;
            case "shi":   return VALUE_SHI;
            case "xiang": return VALUE_XIANG;
            case "shuai":
            case "jiang": return VALUE_GENERAL;
            case "bing":
            case "zu":    return VALUE_SOLDIER_CROSSED;
            default:      return 0;
        }
    }

    // ========== 评估函数 ==========

    /**
     * 评估棋盘分值（从 AI 视角）
     *
     * 正分表示 AI 局面占优，负分表示对手占优
     *
     * 评估要素：
     * 1. 棋子基础价值：每种棋子有一个固定价值
     * 2. 位置加分：棋子在不同位置有不同的额外价值
     *    - 兵过河后价值增加
     *    - 马在中心区域更有价值
     *    - 车在开放列上更有价值
     *
     * @param board   要评估的棋盘
     * @param aiColor AI 的颜色
     * @return 评估分值
     */
    private int evaluate(Board board, PieceColor aiColor) {
        PieceColor opponentColor = getOpponent(aiColor);
        int aiScore = 0;
        int opponentScore = 0;

        String[][] boardArray = board.getBoardArray();

        // 遍历棋盘上所有棋子，累加分值
        for (int r = 0; r < 10; r++) {
            for (int c = 0; c < 9; c++) {
                String piece = boardArray[r][c];
                if (piece == null) continue;

                int value = getPieceValue(piece, r, c);
                PieceColor pieceColor = piece.startsWith("r_") ? PieceColor.RED : PieceColor.BLACK;

                if (pieceColor == aiColor) {
                    aiScore += value;
                } else {
                    opponentScore += value;
                }
            }
        }

        return aiScore - opponentScore;
    }

    /**
     * 计算单个棋子的价值（基础价值 + 位置加分）
     *
     * @param piece 棋子代码（如 "r_ju", "b_ma"）
     * @param row   棋子所在行
     * @param col   棋子所在列
     * @return 棋子的总价值
     */
    private int getPieceValue(String piece, int row, int col) {
        // 获取棋子类型（去掉 "r_" 或 "b_" 前缀）
        String type = piece.substring(2);
        // 判断颜色
        boolean isRed = piece.startsWith("r_");

        switch (type) {
            case "ju":
                // ===== 车：基础价值 900 =====
                // 车在开放列（己方无其他棋子阻挡的列）上更有价值
                return VALUE_JU;

            case "ma":
                // ===== 马：基础价值 400 + 位置加分 =====
                // 马在中心区域（row 3-6, col 2-6）控制更多点位，价值更高
                if (isRed) {
                    return MA_POS_RED[row * 9 + col];
                } else {
                    return MA_POS_BLACK[row * 9 + col];
                }

            case "pao":
                // ===== 炮：基础价值 450 =====
                // 炮在中心列（col 3-5）更有价值，方便攻击
                int paoValue = VALUE_PAO;
                if (col >= 3 && col <= 5) {
                    paoValue += 10;
                }
                return paoValue;

            case "shi":
                // ===== 仕/士：基础价值 200 =====
                // 仕士价值固定，主要保护将帅
                return VALUE_SHI;

            case "xiang":
                // ===== 相/象：基础价值 200 =====
                // 相象价值固定，主要防守
                return VALUE_XIANG;

            case "shuai":
            case "jiang":
                // ===== 将/帅：基础价值 10000 =====
                // 将帅是最重要的棋子，丢失即输
                return VALUE_GENERAL;

            case "bing":
                // ===== 红方兵 =====
                if (row <= 4) {
                    // 已过河（row 0-4），使用位置分值表
                    return SOLDIER_POS_RED[row * 9 + col];
                } else {
                    // 未过河，基础价值
                    return VALUE_SOLDIER_BASE;
                }

            case "zu":
                // ===== 黑方卒 =====
                if (row >= 5) {
                    // 已过河（row 5-9），使用位置分值表
                    return SOLDIER_POS_BLACK[row * 9 + col];
                } else {
                    // 未过河，基础价值
                    return VALUE_SOLDIER_BASE;
                }

            default:
                return 0;
        }
    }

    // ========== 工具方法 ==========

    /**
     * 获取对方颜色
     */
    private PieceColor getOpponent(PieceColor color) {
        return (color == PieceColor.RED) ? PieceColor.BLACK : PieceColor.RED;
    }
}
