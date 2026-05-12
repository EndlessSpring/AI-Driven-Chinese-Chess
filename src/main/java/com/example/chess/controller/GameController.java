package com.example.chess.controller;

import com.example.chess.model.Difficulty;
import com.example.chess.model.GameMode;
import com.example.chess.model.MoveResult;
import com.example.chess.service.GameService;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpSession;
import java.util.HashMap;
import java.util.Map;

/**
 * 游戏 REST API 控制器
 * 前端通过 Ajax 请求这些接口，获取棋盘状态、执行走棋、重置游戏等
 *
 * 所有接口返回 JSON 数据，不刷新整页
 */
@RestController
@RequestMapping("/api")
public class GameController {

    private final GameService gameService;

    public GameController(GameService gameService) {
        this.gameService = gameService;
    }

    /**
     * 获取当前游戏状态
     * 前端页面加载时调用，获取棋盘和当前轮次
     *
     * GET /api/state
     */
    @GetMapping("/state")
    public MoveResult getState(HttpSession session) {
        return gameService.getGameState(session);
    }

    /**
     * 执行玩家走棋（只走玩家的一步，立即返回）
     *
     * POST /api/move
     * 请求体 JSON: { "fromRow": 9, "fromCol": 0, "toRow": 8, "toCol": 0 }
     */
    @PostMapping("/move")
    public MoveResult makeMove(@RequestBody Map<String, Integer> moveReq, HttpSession session) {
        int fromRow = moveReq.get("fromRow");
        int fromCol = moveReq.get("fromCol");
        int toRow = moveReq.get("toRow");
        int toCol = moveReq.get("toCol");
        return gameService.makeMove(session, fromRow, fromCol, toRow, toCol);
    }

    /**
     * 执行 AI 应手（PVE 模式下，玩家走棋成功后由前端单独调用）
     *
     * POST /api/ai-move
     */
    @PostMapping("/ai-move")
    public MoveResult makeAiMove(HttpSession session) {
        return gameService.makeAiMove(session);
    }

    /**
     * 获取指定棋子的合法走法
     * 前端点击棋子时调用，用于高亮显示可行位置
     *
     * GET /api/validMoves?row=9&col=0
     */
    @GetMapping("/validMoves")
    public java.util.List<int[]> getValidMoves(@RequestParam int row, @RequestParam int col, HttpSession session) {
        return gameService.getValidMoves(session, row, col);
    }

    /**
     * 重置游戏
     * 前端点击"新游戏"按钮时调用
     *
     * POST /api/reset
     */
    @PostMapping("/reset")
    public MoveResult resetGame(HttpSession session) {
        return gameService.resetGame(session);
    }

    // ========== 游戏模式管理 ==========

    /**
     * 切换游戏模式
     * 切换模式时会自动重置棋局
     *
     * POST /api/mode
     * 请求体 JSON: { "mode": "PVP" } 或 { "mode": "PVE" }
     */
    @PostMapping("/mode")
    public MoveResult setMode(@RequestBody Map<String, String> modeReq, HttpSession session) {
        String modeStr = modeReq.get("mode");
        GameMode mode = GameMode.valueOf(modeStr);
        return gameService.setGameMode(session, mode);
    }

    /**
     * 获取当前游戏模式和难度
     *
     * GET /api/mode
     * 返回 JSON: { "mode": "PVP", "difficulty": "MEDIUM" }
     */
    @GetMapping("/mode")
    public Map<String, String> getMode(HttpSession session) {
        Map<String, String> result = new HashMap<String, String>();
        result.put("mode", gameService.getGameMode(session).name());
        result.put("difficulty", gameService.getDifficulty(session).name());
        return result;
    }

    // ========== AI 难度管理 ==========

    /**
     * 设置 AI 难度（不重置棋局）
     *
     * POST /api/difficulty
     * 请求体 JSON: { "difficulty": "EASY" } 或 "MEDIUM" 或 "HARD"
     */
    @PostMapping("/difficulty")
    public Map<String, String> setDifficulty(@RequestBody Map<String, String> req, HttpSession session) {
        String diffStr = req.get("difficulty");
        Difficulty difficulty = Difficulty.valueOf(diffStr);
        gameService.setDifficulty(session, difficulty);
        Map<String, String> result = new HashMap<String, String>();
        result.put("difficulty", difficulty.name());
        return result;
    }

    // ========== 悔棋 ==========

    /**
     * 悔棋
     * PVE 模式下撤销玩家+AI两步，PVP 模式下撤销一步
     *
     * POST /api/undo
     */
    @PostMapping("/undo")
    public MoveResult undo(HttpSession session) {
        return gameService.undo(session);
    }

    // ========== AI 提示 ==========

    /**
     * 获取 AI 提示（返回唯一最佳走法）
     *
     * POST /api/hint
     * 返回包含 hintMove 的 MoveResult
     */
    @PostMapping("/hint")
    public MoveResult getHint(HttpSession session) {
        return gameService.getHint(session);
    }

    // ========== 计时器 ==========

    /**
     * 获取当前计时器状态（红方/黑方剩余时间）
     *
     * GET /api/time
     */
    @GetMapping("/time")
    public com.example.chess.model.TimerState getTimerState(HttpSession session) {
        return gameService.getTimerState(session);
    }
}
