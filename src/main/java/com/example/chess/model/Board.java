package com.example.chess.model;

import java.util.ArrayList;
import java.util.List;

/**
 * 中国象棋棋盘
 *
 * 棋盘是 10行×9列 的网格：
 *   - row 从 0 到 9（0 是最上面一行，即黑方底线）
 *   - col 从 0 到 8（0 是最左边一列）
 *
 * 棋子用字符串表示：
 *   - "r_xxx" 表示红方棋子，"b_xxx" 表示黑方棋子
 *   - r_shuai=帅, r_bing=兵, r_ju=车, r_ma=马, r_pao=炮, r_shi=仕, r_xiang=相
 *   - b_jiang=将, b_zu=卒, b_ju=车, b_ma=马, b_pao=炮, b_shi=士, b_xiang=象
 *   - null 表示空位
 *
 * 初始布局（红方在下，黑方在上）：
 *   row 0: 车 马 象 士 将 士 象 马 车   （黑方底线）
 *   row 2: 　 炮 　 　 　 　 　 炮 　   （黑方炮）
 *   row 3: 卒 　 卒 　 卒 　 卒 　 卒   （黑方卒）
 *   row 6: 兵 　 兵 　 兵 　 兵 　 兵   （红方兵）
 *   row 7: 　 炮 　 　 　 　 　 炮 　   （红方炮）
 *   row 9: 车 马 相 仕 帅 仕 相 马 车   （红方底线）
 */
public class Board {

    /**
     * 棋盘数据，board[row][col] 存放棋子字符串，null 表示空位
     */
    private String[][] board;

    /**
     * 当前轮到哪方走棋，红方先行
     */
    private PieceColor currentTurn = PieceColor.RED;

    /**
     * 构造方法：创建棋盘并摆好初始棋子
     */
    public Board() {
        board = new String[10][9];
        initBoard();
    }

    /**
     * 初始化棋盘，按中国象棋标准开局摆放所有棋子
     */
    private void initBoard() {
        // ===== 黑方棋子（上方，row 0-4） =====

        // row 0: 黑方底线 —— 车 马 象 士 将 士 象 马 车
        board[0][0] = "b_ju";
        board[0][1] = "b_ma";
        board[0][2] = "b_xiang";
        board[0][3] = "b_shi";
        board[0][4] = "b_jiang";
        board[0][5] = "b_shi";
        board[0][6] = "b_xiang";
        board[0][7] = "b_ma";
        board[0][8] = "b_ju";

        // row 2: 黑方炮，位于第2列和第7列
        board[2][1] = "b_pao";
        board[2][7] = "b_pao";

        // row 3: 黑方卒，每列间隔一格
        board[3][0] = "b_zu";
        board[3][2] = "b_zu";
        board[3][4] = "b_zu";
        board[3][6] = "b_zu";
        board[3][8] = "b_zu";

        // ===== 红方棋子（下方，row 5-9） =====

        // row 6: 红方兵，每列间隔一格
        board[6][0] = "r_bing";
        board[6][2] = "r_bing";
        board[6][4] = "r_bing";
        board[6][6] = "r_bing";
        board[6][8] = "r_bing";

        // row 7: 红方炮
        board[7][1] = "r_pao";
        board[7][7] = "r_pao";

        // row 9: 红方底线 —— 车 马 相 仕 帅 仕 相 马 车
        board[9][0] = "r_ju";
        board[9][1] = "r_ma";
        board[9][2] = "r_xiang";
        board[9][3] = "r_shi";
        board[9][4] = "r_shuai";
        board[9][5] = "r_shi";
        board[9][6] = "r_xiang";
        board[9][7] = "r_ma";
        board[9][8] = "r_ju";
    }

    // ========== 基本工具方法 ==========

    /**
     * 获取指定位置的棋子
     * @return 棋子字符串，如果位置为空或越界返回 null
     */
    public String getPiece(int row, int col) {
        if (row < 0 || row > 9 || col < 0 || col > 8) return null;
        return board[row][col];
    }

    /**
     * 在指定位置放置棋子
     */
    public void setPiece(int row, int col, String piece) {
        board[row][col] = piece;
    }

    /**
     * 获取棋子的颜色
     * @return RED 或 BLACK，如果位置为空返回 null
     */
    public PieceColor getColor(int row, int col) {
        String piece = getPiece(row, col);
        if (piece == null) return null;
        return piece.startsWith("r_") ? PieceColor.RED : PieceColor.BLACK;
    }

    /**
     * 获取棋子的类型代号（去掉颜色前缀）
     * 例如 "r_shuai" 返回 "shuai"，"b_jiang" 返回 "jiang"
     */
    public String getPieceType(int row, int col) {
        String piece = getPiece(row, col);
        if (piece == null) return null;
        return piece.substring(2); // 跳过 "r_" 或 "b_"
    }

    /**
     * 判断指定位置是否为空
     */
    public boolean isEmpty(int row, int col) {
        return board[row][col] == null;
    }

    /**
     * 复制当前棋盘（用于走棋模拟，避免修改原棋盘）
     */
    public Board copy() {
        Board newBoard = new Board();
        newBoard.currentTurn = this.currentTurn;
        for (int r = 0; r < 10; r++) {
            for (int c = 0; c < 9; c++) {
                newBoard.board[r][c] = this.board[r][c];
            }
        }
        return newBoard;
    }

    // ========== 棋子显示名称 ==========

    /**
     * 根据棋子代码获取中文显示名称
     * 红方：帅、仕、相、马、车、炮、兵
     * 黑方：将、士、象、马、车、炮、卒
     */
    public static String getDisplayName(String piece) {
        if (piece == null) return "";
        switch (piece) {
            case "r_shuai": return "帅";
            case "r_shi":   return "仕";
            case "r_xiang": return "相";
            case "r_ma":    return "馬";
            case "r_ju":    return "車";
            case "r_pao":   return "炮";
            case "r_bing":  return "兵";
            case "b_jiang": return "将";
            case "b_shi":   return "士";
            case "b_xiang": return "象";
            case "b_ma":    return "馬";
            case "b_ju":    return "車";
            case "b_pao":   return "砲";
            case "b_zu":    return "卒";
            default:        return "";
        }
    }

    /**
     * 获取棋子颜色的中文名称
     */
    public static String getColorName(PieceColor color) {
        return color == PieceColor.RED ? "红方" : "黑方";
    }

    // ========== 走棋逻辑 ==========

    /**
     * 执行走棋
     * @param fromRow 起始行
     * @param fromCol 起始列
     * @param toRow   目标行
     * @param toCol   目标列
     * @return 走棋结果信息
     */
    public String move(int fromRow, int fromCol, int toRow, int toCol) {
        // 1. 检查起始位置是否有棋子
        String piece = getPiece(fromRow, fromCol);
        if (piece == null) return "起始位置没有棋子";

        // 2. 检查是否是当前走棋方的棋子
        PieceColor pieceColor = getColor(fromRow, fromCol);
        if (pieceColor != currentTurn) {
            return "还没轮到" + getColorName(pieceColor) + "走棋";
        }

        // 3. 检查目标位置是否是己方棋子（不能吃自己的子）
        if (!isEmpty(toRow, toCol) && getColor(toRow, toCol) == pieceColor) {
            return "不能走到己方棋子上";
        }

        // 4. 检查走法是否符合该棋子的规则
        if (!isValidMove(fromRow, fromCol, toRow, toCol)) {
            return "不合法的走法";
        }

        // 5. 模拟走棋，检查走完后自己的将/帅是否被攻击（不能主动送将）
        Board simulated = this.copy();
        simulated.board[toRow][toCol] = simulated.board[fromRow][fromCol];
        simulated.board[fromRow][fromCol] = null;
        if (simulated.isGeneralInCheck(pieceColor)) {
            return "不能走这步，否则将/帅会被攻击";
        }

        // 6. 检查将帅照面：走完后双方将帅不能在同一直线上无遮挡相对
        if (simulated.areGeneralsFacing()) {
            return "不能走这步，将帅不能照面";
        }

        // 7. 执行走棋
        board[toRow][toCol] = board[fromRow][fromCol];
        board[fromRow][fromCol] = null;

        // 8. 切换走棋方
        currentTurn = (currentTurn == PieceColor.RED) ? PieceColor.BLACK : PieceColor.RED;

        return null; // null 表示走棋成功
    }

    // ========== 各棋子走法规则 ==========

    /**
     * 判断走法是否合法（根据棋子类型分发到具体校验方法）
     */
    public boolean isValidMove(int fromRow, int fromCol, int toRow, int toCol) {
        String pieceType = getPieceType(fromRow, fromCol);
        switch (pieceType) {
            case "ju":    return isValidJuMove(fromRow, fromCol, toRow, toCol);
            case "ma":    return isValidMaMove(fromRow, fromCol, toRow, toCol);
            case "pao":   return isValidPaoMove(fromRow, fromCol, toRow, toCol);
            case "shi":   return isValidShiMove(fromRow, fromCol, toRow, toCol);
            case "xiang": return isValidXiangMove(fromRow, fromCol, toRow, toCol);
            case "shuai":
            case "jiang": return isValidGeneralMove(fromRow, fromCol, toRow, toCol);
            case "bing":
            case "zu":    return isValidSoldierMove(fromRow, fromCol, toRow, toCol);
            default:      return false;
        }
    }

    /**
     * 車（车）的走法：直线走，中间不能有棋子阻挡
     * 車可以沿水平或垂直方向走任意格数，但不能越过其他棋子
     */
    private boolean isValidJuMove(int fromRow, int fromCol, int toRow, int toCol) {
        // 車只能走直线（行相同或列相同）
        if (fromRow != toRow && fromCol != toCol) return false;
        // 检查路径上是否有棋子阻挡
        return countPiecesBetween(fromRow, fromCol, toRow, toCol) == 0;
    }

    /**
     * 馬（马）的走法：走"日"字
     * 先走一格直线（横或竖），再走一格斜线。
     * 如果直线方向上一格有棋子，则"蹩马腿"，不能走。
     *
     * 马的八个可能目标位置：
     *   (row-2, col-1), (row-2, col+1)  — 向上走两格再左右
     *   (row+2, col-1), (row+2, col+1)  — 向下走两格再左右
     *   (row-1, col-2), (row+1, col-2)  — 向左走两格再上下
     *   (row-1, col+2), (row+1, col+2)  — 向右走两格再上下
     */
    private boolean isValidMaMove(int fromRow, int fromCol, int toRow, int toCol) {
        int dr = toRow - fromRow;
        int dc = toCol - fromCol;

        // 马走日字：两种情况
        // 情况1：先竖着走一格，再横着走两格（|dr|=1, |dc|=2）
        // 情况2：先横着走一格，再竖着走两格（|dr|=2, |dc|=1）
        if (!((Math.abs(dr) == 2 && Math.abs(dc) == 1) ||
              (Math.abs(dr) == 1 && Math.abs(dc) == 2))) {
            return false;
        }

        // 检查蹩马腿：直线方向上紧挨着的一格是否有棋子
        // 如果竖着走两格，检查竖着走一格的位置
        // 如果横着走两格，检查横着走一格的位置
        if (Math.abs(dr) == 2) {
            // 竖着走两格，检查中间格（fromRow + dr/2, fromCol）
            if (!isEmpty(fromRow + dr / 2, fromCol)) return false;
        } else {
            // 横着走两格，检查中间格（fromRow, fromCol + dc/2）
            if (!isEmpty(fromRow, fromCol + dc / 2)) return false;
        }

        return true;
    }

    /**
     * 炮（砲）的走法：
     * - 不吃子时：和車一样直线走，中间不能有棋子
     * - 吃子时：直线走，中间必须恰好有一个棋子（"炮架"），然后跳过去吃掉目标
     */
    private boolean isValidPaoMove(int fromRow, int fromCol, int toRow, int toCol) {
        // 炮只能走直线
        if (fromRow != toRow && fromCol != toCol) return false;

        int count = countPiecesBetween(fromRow, fromCol, toRow, toCol);

        if (isEmpty(toRow, toCol)) {
            // 不吃子：中间不能有棋子（和車一样）
            return count == 0;
        } else {
            // 吃子：中间必须恰好有一个棋子（炮架）
            return count == 1;
        }
    }

    /**
     * 仕（士）的走法：在九宫格内斜着走一格
     * 红方九宫：row 7-9, col 3-5
     * 黑方九宫：row 0-2, col 3-5
     */
    private boolean isValidShiMove(int fromRow, int fromCol, int toRow, int toCol) {
        PieceColor color = getColor(fromRow, fromCol);
        // 必须走一格斜线
        if (Math.abs(toRow - fromRow) != 1 || Math.abs(toCol - fromCol) != 1) return false;
        // 目标必须在九宫格内
        return new Position(toRow, toCol).isInPalace(color);
    }

    /**
     * 相（象）的走法：走"田"字（斜着走两格）
     * 走法：先斜走一格到交叉点，再斜走一格到目标位置。
     * 如果交叉点上有棋子，则"塞象眼"，不能走。
     * 相/象不能过河（红方不能走到 row 0-4，黑方不能走到 row 5-9）。
     */
    private boolean isValidXiangMove(int fromRow, int fromCol, int toRow, int toCol) {
        PieceColor color = getColor(fromRow, fromCol);

        // 相走田字：横竖各走两格
        if (Math.abs(toRow - fromRow) != 2 || Math.abs(toCol - fromCol) != 2) return false;

        // 检查象眼（田字中心点）是否有棋子
        int eyeRow = (fromRow + toRow) / 2;
        int eyeCol = (fromCol + toCol) / 2;
        if (!isEmpty(eyeRow, eyeCol)) return false;

        // 相不能过河
        if (color == PieceColor.RED && toRow < 5) return false;
        if (color == PieceColor.BLACK && toRow > 4) return false;

        return true;
    }

    /**
     * 将/帅的走法：在九宫格内直走一格（上下左右）
     * 将帅不能走斜线，每次只能走一格
     */
    private boolean isValidGeneralMove(int fromRow, int fromCol, int toRow, int toCol) {
        PieceColor color = getColor(fromRow, fromCol);
        int dr = Math.abs(toRow - fromRow);
        int dc = Math.abs(toCol - fromCol);

        // 将帅只能直走一格（上、下、左、右）
        if (!((dr == 1 && dc == 0) || (dr == 0 && dc == 1))) return false;

        // 目标必须在九宫格内
        return new Position(toRow, toCol).isInPalace(color);
    }

    /**
     * 兵/卒的走法：
     * - 未过河：只能向前走一格
     * - 已过河：可以向前或左右走一格，不能后退
     *
     * 红方向上走（row 减小），黑方向下走（row 增大）
     * "过河"是指兵/卒越过了棋盘中间的分界线（row 5）
     */
    private boolean isValidSoldierMove(int fromRow, int fromCol, int toRow, int toCol) {
        PieceColor color = getColor(fromRow, fromCol);
        int dr = toRow - fromRow;
        int dc = toCol - fromCol;

        // 兵每次只能走一格
        if (Math.abs(dr) + Math.abs(dc) != 1) return false;

        if (color == PieceColor.RED) {
            // 红方兵
            if (fromRow >= 5) {
                // 未过河：只能向上（row 减小）
                return dr == -1 && dc == 0;
            } else {
                // 已过河：可以向上或左右，不能后退（不能向下）
                return dr <= 0; // dr 只能是 -1 或 0，不能是 1
            }
        } else {
            // 黑方卒
            if (fromRow <= 4) {
                // 未过河：只能向下（row 增大）
                return dr == 1 && dc == 0;
            } else {
                // 已过河：可以向下或左右，不能后退（不能向上）
                return dr >= 0; // dr 只能是 1 或 0，不能是 -1
            }
        }
    }

    // ========== 辅助方法 ==========

    /**
     * 计算两个位置之间（不含两端）有多少个棋子
     * 只适用于直线（同行或同列）的情况
     *
     * 例如：从 (0,0) 到 (0,5) 之间有几颗子？数 (0,1), (0,2), (0,3), (0,4) 这四个格子
     */
    private int countPiecesBetween(int fromRow, int fromCol, int toRow, int toCol) {
        int count = 0;
        if (fromRow == toRow) {
            // 水平方向：同一行，从较小的列数到较大的列数
            int minCol = Math.min(fromCol, toCol) + 1;
            int maxCol = Math.max(fromCol, toCol);
            for (int c = minCol; c < maxCol; c++) {
                if (board[fromRow][c] != null) count++;
            }
        } else {
            // 垂直方向：同一列，从较小的行数到较大的行数
            int minRow = Math.min(fromRow, toRow) + 1;
            int maxRow = Math.max(fromRow, toRow);
            for (int r = minRow; r < maxRow; r++) {
                if (board[r][fromCol] != null) count++;
            }
        }
        return count;
    }

    // ========== 将军检测 ==========

    /**
     * 查找指定方的将/帅的位置
     * @return 将/帅的位置，如果找不到返回 null
     */
    public Position findGeneral(PieceColor color) {
        String general = (color == PieceColor.RED) ? "r_shuai" : "b_jiang";
        for (int r = 0; r < 10; r++) {
            for (int c = 0; c < 9; c++) {
                if (general.equals(board[r][c])) {
                    return new Position(r, c);
                }
            }
        }
        return null;
    }

    /**
     * 检查指定方的将/帅是否正被对方攻击（被"将军"）
     *
     * 思路：遍历对方所有棋子，看有没有能走到我方将/帅位置的
     */
    public boolean isGeneralInCheck(PieceColor color) {
        Position generalPos = findGeneral(color);
        if (generalPos == null) return false; // 将/帅已被吃掉

        PieceColor opponentColor = (color == PieceColor.RED) ? PieceColor.BLACK : PieceColor.RED;

        // 遍历棋盘上所有对方棋子
        for (int r = 0; r < 10; r++) {
            for (int c = 0; c < 9; c++) {
                if (getColor(r, c) == opponentColor) {
                    // 检查这个棋子能否走到将/帅的位置
                    if (isValidMove(r, c, generalPos.getRow(), generalPos.getCol())) {
                        return true; // 被将军了
                    }
                }
            }
        }
        return false;
    }

    /**
     * 检查将帅照面：双方将/帅在同一列且中间没有其他棋子
     *
     * 在中国象棋中，将帅不能直接面对面（同列无遮挡），这是一种特殊的"攻击"关系。
     * 如果走完一步后将帅照面，则该走法不合法。
     */
    public boolean areGeneralsFacing() {
        Position redGeneral = findGeneral(PieceColor.RED);
        Position blackGeneral = findGeneral(PieceColor.BLACK);
        if (redGeneral == null || blackGeneral == null) return false;

        // 将帅必须在同一列
        if (redGeneral.getCol() != blackGeneral.getCol()) return false;

        // 检查同一列之间是否有其他棋子
        int col = redGeneral.getCol();
        int minRow = Math.min(redGeneral.getRow(), blackGeneral.getRow()) + 1;
        int maxRow = Math.max(redGeneral.getRow(), blackGeneral.getRow());
        for (int r = minRow; r < maxRow; r++) {
            if (board[r][col] != null) return false; // 有棋子阻挡，不照面
        }

        return true; // 将帅照面了
    }

    /**
     * 检查指定方是否被将死（没有任何合法走法可以解除将军）
     *
     * 将死的条件：
     * 1. 当前方正被将军
     * 2. 当前方没有任何一步棋可以走（走任何一步都无法解除将军）
     */
    public boolean isCheckmate(PieceColor color) {
        // 先检查是否正被将军
        if (!isGeneralInCheck(color)) return false;

        // 尝试该方所有棋子的所有可能走法
        for (int r = 0; r < 10; r++) {
            for (int c = 0; c < 9; c++) {
                if (getColor(r, c) == color) {
                    // 遍历棋盘上所有可能的目标位置
                    for (int tr = 0; tr < 10; tr++) {
                        for (int tc = 0; tc < 9; tc++) {
                            // 跳过自己的位置
                            if (tr == r && tc == c) continue;
                            // 不能吃己方棋子
                            if (getColor(tr, tc) == color) continue;
                            // 检查走法是否合法
                            if (!isValidMove(r, c, tr, tc)) continue;

                            // 模拟走棋，看走完后是否仍被将军
                            Board simulated = this.copy();
                            simulated.board[tr][tc] = simulated.board[r][c];
                            simulated.board[r][c] = null;
                            // 如果走完后不再被将军，说明有解，不是将死
                            if (!simulated.isGeneralInCheck(color)) {
                                return false;
                            }
                        }
                    }
                }
            }
        }

        // 所有走法都无法解除将军，确认将死
        return true;
    }

    /**
     * 检查指定方是否有任何合法走法
     * 如果一个方没有合法走法但又没有被将军，则为"困毙"（也算输）
     */
    public boolean hasAnyLegalMove(PieceColor color) {
        for (int r = 0; r < 10; r++) {
            for (int c = 0; c < 9; c++) {
                if (getColor(r, c) == color) {
                    for (int tr = 0; tr < 10; tr++) {
                        for (int tc = 0; tc < 9; tc++) {
                            if (tr == r && tc == c) continue;
                            if (getColor(tr, tc) == color) continue;
                            if (!isValidMove(r, c, tr, tc)) continue;

                            // 模拟走棋
                            Board simulated = this.copy();
                            simulated.board[tr][tc] = simulated.board[r][c];
                            simulated.board[r][c] = null;
                            // 走完后将帅不被攻击，且将帅不照面，才是合法走法
                            if (!simulated.isGeneralInCheck(color) && !simulated.areGeneralsFacing()) {
                                return true;
                            }
                        }
                    }
                }
            }
        }
        return false;
    }

    /**
     * 获取指定位置的棋子的所有合法目标位置
     * 前端用这个来高亮显示可行的走法
     *
     * @return 合法目标位置列表，每个元素是 [row, col]
     */
    public List<int[]> getValidMoves(int row, int col) {
        List<int[]> moves = new ArrayList<>();
        PieceColor color = getColor(row, col);
        if (color == null) return moves;

        for (int tr = 0; tr < 10; tr++) {
            for (int tc = 0; tc < 9; tc++) {
                if (tr == row && tc == col) continue;
                if (getColor(tr, tc) == color) continue;
                if (!isValidMove(row, col, tr, tc)) continue;

                // 模拟走棋，检查合法性
                Board simulated = this.copy();
                simulated.board[tr][tc] = simulated.board[row][col];
                simulated.board[row][col] = null;
                if (!simulated.isGeneralInCheck(color) && !simulated.areGeneralsFacing()) {
                    moves.add(new int[]{tr, tc});
                }
            }
        }
        return moves;
    }

    /**
     * 将棋盘数据转换为字符串二维数组（用于 JSON 序列化传给前端）
     * 每个元素是棋子的中文名称，空位为 null
     */
    public String[][] toDisplayArray() {
        String[][] display = new String[10][9];
        for (int r = 0; r < 10; r++) {
            for (int c = 0; c < 9; c++) {
                display[r][c] = board[r][c]; // 直接返回棋子代码，前端自行处理显示
            }
        }
        return display;
    }

    public PieceColor getCurrentTurn() {
        return currentTurn;
    }

    // ========== AI 引擎专用方法 ==========

    /**
     * 直接在棋盘上移动棋子，不做任何校验
     * 仅供 AI 引擎在模拟走棋时使用，速度比 move() 快得多
     * 调用者需自行保证走法已经通过合法性校验
     *
     * @param fromRow 起始行
     * @param fromCol 起始列
     * @param toRow   目标行
     * @param toCol   目标列
     */
    public void forceMove(int fromRow, int fromCol, int toRow, int toCol) {
        board[toRow][toCol] = board[fromRow][fromCol];
        board[fromRow][fromCol] = null;
        // 切换走棋方
        currentTurn = (currentTurn == PieceColor.RED) ? PieceColor.BLACK : PieceColor.RED;
    }

    /**
     * 获取原始棋盘数组的引用
     * 仅供 AI 评估函数直接遍历使用，避免逐格调用 getPiece() 的开销
     */
    public String[][] getBoardArray() {
        return board;
    }

    /**
     * 设置当前走棋方（AI 搜索时需要切换走棋方）
     */
    public void setCurrentTurn(PieceColor turn) {
        this.currentTurn = turn;
    }

    // ========== 复盘和提示专用方法 ==========

    /**
     * 获取目标位置的棋子（走棋前调用，用于记录被吃的棋子）
     * 与 getPiece 相同，但语义更清晰
     */
    public String getCapturedPiece(int toRow, int toCol) {
        return board[toRow][toCol];
    }

    /**
     * 计算当前棋盘的哈希值（用于局面重复检测）
     *
     * 使用简单的多项式哈希：遍历所有格子，将棋子代码的 hashCode 与位置组合
     * 同时包含当前走棋方，确保同一棋盘不同轮次的哈希不同
     *
     * @return 棋盘哈希值（long 类型）
     */
    public long computeHash() {
        long hash = 0;
        for (int r = 0; r < 10; r++) {
            for (int c = 0; c < 9; c++) {
                hash = hash * 31;
                if (board[r][c] != null) {
                    hash += board[r][c].hashCode();
                }
            }
        }
        // 将走棋方混入哈希
        hash = hash * 31 + (currentTurn == PieceColor.RED ? 1 : 2);
        return hash;
    }

    /**
     * 获取棋子的中文显示名称（用于提示走法描述）
     * 如 "r_ju" → "車", "b_ma" → "馬"
     */
    public static String getPieceDisplayName(String piece) {
        if (piece == null) return "?";
        switch (piece) {
            case "r_shuai": return "帅";
            case "r_shi":   return "仕";
            case "r_xiang": return "相";
            case "r_ma":    return "馬";
            case "r_ju":    return "車";
            case "r_pao":   return "炮";
            case "r_bing":  return "兵";
            case "b_jiang": return "将";
            case "b_shi":   return "士";
            case "b_xiang": return "象";
            case "b_ma":    return "馬";
            case "b_ju":    return "車";
            case "b_pao":   return "砲";
            case "b_zu":    return "卒";
            default:        return "?";
        }
    }
}
