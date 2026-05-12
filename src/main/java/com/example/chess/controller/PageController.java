package com.example.chess.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * 页面控制器
 * 负责返回 Thymeleaf 模板渲染的 HTML 页面
 */
@Controller
public class PageController {

    /**
     * 访问根路径时，返回游戏页面
     * Thymeleaf 会自动查找 classpath:templates/game.html 模板
     */
    @GetMapping("/")
    public String gamePage() {
        return "game"; // 对应 templates/game.html
    }
}
