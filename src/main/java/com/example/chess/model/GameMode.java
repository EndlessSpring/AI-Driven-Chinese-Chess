package com.example.chess.model;

/**
 * 游戏模式枚举
 * PVP: 双人对战（两个玩家轮流操作）
 * PVE: 人机对战（玩家执红方，AI 执黑方）
 */
public enum GameMode {
    /** 双人对战 */
    PVP,
    /** 人机对战 */
    PVE
}
