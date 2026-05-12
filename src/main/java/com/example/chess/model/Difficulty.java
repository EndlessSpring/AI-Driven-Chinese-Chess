package com.example.chess.model;

/**
 * AI 难度等级
 * 对应不同的搜索深度：简单1层、中等3层、困难5层
 */
public enum Difficulty {
    /** 简单：搜索深度 1，AI 只看一步 */
    EASY(1),
    /** 中等：搜索深度 2，AI 看两步 */
    MEDIUM(2),
    /** 困难：搜索深度 3，AI 看三步 */
    HARD(3);

    private final int depth;

    Difficulty(int depth) {
        this.depth = depth;
    }

    public int getDepth() {
        return depth;
    }
}
