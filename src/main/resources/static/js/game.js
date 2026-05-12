/**
 * 中国象棋 - 前端 JavaScript 逻辑
 * 功能：双人对战、人机对战、计时器、AI提示面板、复盘模式、AI走棋动画
 */

// ===== 全局状态变量 =====
var selectedCell = null;        // 当前选中的棋子坐标 [row, col]
var validMoves = [];            // 当前选中棋子的合法走法列表
var currentTurn = '';           // 当前轮到哪方走棋："RED" 或 "BLACK"
var gameMode = 'PVP';           // 游戏模式："PVP"（双人）或 "PVE"（人机）
var aiThinking = false;         // AI 是否正在思考（思考期间禁止玩家操作）
var animating = false;          // 是否正在播放走棋动画（动画期间禁止点击）
var currentDifficulty = 'MEDIUM'; // AI 难度："EASY"、"MEDIUM"、"HARD"
var lastMove = null;            // 上一步走法 {fromRow, fromCol, toRow, toCol}

// ===== 计时器相关变量 =====
var redTime = 900000;           // 红方剩余时间（毫秒），初始15分钟
var blackTime = 900000;         // 黑方剩余时间（毫秒），初始15分钟
var timerInterval = null;       // 前端倒计时定时器（每秒触发）
var timerSyncCounter = 0;       // 计时器同步计数器（每30秒与后端同步一次）
var timerGameOver = false;      // 计时器是否已因超时结束游戏

// ===== 复盘相关变量 =====
var replayMode = false;         // 是否处于复盘模式
var replayMoves = [];           // 完整的走法历史列表
var replayCursor = -1;          // 当前复盘位置索引（-1 = 初始局面）

// ===== 棋子中文名称映射 =====
var PIECE_NAMES = {
    'r_shuai': '帅', 'r_shi': '仕', 'r_xiang': '相',
    'r_ma': '馬', 'r_ju': '車', 'r_pao': '炮', 'r_bing': '兵',
    'b_jiang': '将', 'b_shi': '士', 'b_xiang': '象',
    'b_ma': '馬', 'b_ju': '車', 'b_pao': '砲', 'b_zu': '卒'
};

// ===== 标准初始棋盘布局（用于复盘重建） =====
var INITIAL_BOARD = [
    ['b_ju','b_ma','b_xiang','b_shi','b_jiang','b_shi','b_xiang','b_ma','b_ju'],
    [null,   null,  null,      null,    null,      null,    null,      null,   null],
    [null,   'b_pao',null,    null,    null,      null,    null,  'b_pao',  null],
    ['b_zu', null,  'b_zu',   null,   'b_zu',    null,   'b_zu',   null,  'b_zu'],
    [null,   null,  null,      null,    null,      null,    null,      null,   null],
    [null,   null,  null,      null,    null,      null,    null,      null,   null],
    ['r_bing',null, 'r_bing', null,   'r_bing',  null,   'r_bing',  null, 'r_bing'],
    [null,   'r_pao',null,    null,    null,      null,    null,  'r_pao',  null],
    [null,   null,  null,      null,    null,      null,    null,      null,   null],
    ['r_ju','r_ma','r_xiang','r_shi','r_shuai','r_shi','r_xiang','r_ma','r_ju']
];

// ============================================================
//                    页面初始化
// ============================================================

window.onload = function () {
    createBoardCells();
    loadGameState();
    document.getElementById('btnReset').addEventListener('click', resetGame);
};

/**
 * 动态生成 10x9 棋盘格子
 * 每个格子是一个 div.cell，绑定点击事件
 */
function createBoardCells() {
    var boardEl = document.getElementById('board');
    for (var r = 0; r < 10; r++) {
        for (var c = 0; c < 9; c++) {
            var cell = document.createElement('div');
            cell.className = 'cell';
            cell.setAttribute('data-row', r);
            cell.setAttribute('data-col', c);
            cell.addEventListener('click', onCellClick);
            boardEl.appendChild(cell);
        }
    }
}

// ============================================================
//                    游戏状态加载
// ============================================================

/**
 * 从后端加载当前游戏状态
 * 包括棋盘数据和游戏模式
 */
function loadGameState() {
    fetch('/api/state')
        .then(function (res) { return res.json(); })
        .then(function (data) {
            renderBoard(data.board);
            updateTurnDisplay(data.currentTurn);
            // 同步计时器状态
            if (data.timerState) {
                syncTimerFromServer(data.timerState);
            }
            startTimer();
        })
        .catch(function (err) { console.error('加载游戏状态失败:', err); });

    fetch('/api/mode')
        .then(function (res) { return res.json(); })
        .then(function (data) {
            gameMode = data.mode;
            currentDifficulty = data.difficulty || 'MEDIUM';
            updateModeButtons();
            updateDifficultyButtons();
            updateDifficultyVisibility();
        })
        .catch(function (err) { console.error('获取游戏模式失败:', err); });
}

// ============================================================
//                    棋盘渲染
// ============================================================

/**
 * 渲染棋盘（清除所有格子内容，重新放置棋子）
 * @param {Array} board - 10x9 二维数组，每格为棋子代码或 null
 */
function renderBoard(board) {
    var cells = document.querySelectorAll('.cell');
    for (var i = 0; i < cells.length; i++) {
        cells[i].innerHTML = '';
        cells[i].classList.remove('last-move-from', 'last-move-to',
            'ai-move-highlight', 'cell-flash-target');
    }

    for (var r = 0; r < 10; r++) {
        for (var c = 0; c < 9; c++) {
            var piece = board[r][c];
            if (piece) {
                var cell = getCell(r, c);
                var pieceEl = document.createElement('div');
                var isRed = piece.charAt(0) === 'r';
                pieceEl.className = 'piece ' + (isRed ? 'piece-red' : 'piece-black');
                pieceEl.setAttribute('data-piece', piece);
                pieceEl.textContent = PIECE_NAMES[piece] || '?';
                cell.appendChild(pieceEl);
            }
        }
    }

    highlightLastMove();
    highlightCheck();
}

/**
 * 高亮上一步走法的起止格子
 */
function highlightLastMove() {
    if (!lastMove) return;
    var fromCell = getCell(lastMove.fromRow, lastMove.fromCol);
    var toCell = getCell(lastMove.toRow, lastMove.toCol);
    if (fromCell) fromCell.classList.add('last-move-from');
    if (toCell) toCell.classList.add('last-move-to');
}

/**
 * 将军警报高亮：在被将军方的将/帅上添加红色闪烁光圈
 */
function highlightCheck() {
    var msg = document.getElementById('gameMessage').textContent;
    if (msg.indexOf('将军') >= 0) {
        var checkedColor = (currentTurn === 'RED') ? 'b_jiang' : 'r_shuai';
        var pieces = document.querySelectorAll('.piece');
        for (var i = 0; i < pieces.length; i++) {
            if (pieces[i].getAttribute('data-piece') === checkedColor) {
                pieces[i].classList.add('piece-check');
            }
        }
    }
}

// ============================================================
//                    格子点击事件
// ============================================================

/**
 * 格子点击处理
 * 复盘模式、AI思考中、动画播放中、PVE模式下黑方回合 → 忽略点击
 */
function onCellClick(e) {
    if (replayMode) return;
    if (aiThinking || animating) return;
    if (gameMode === 'PVE' && currentTurn === 'BLACK') return;

    var cell = e.currentTarget;
    var row = parseInt(cell.getAttribute('data-row'));
    var col = parseInt(cell.getAttribute('data-col'));
    var piece = getPieceAt(row, col);

    if (selectedCell === null) {
        // 未选中棋子 → 如果点击的是己方棋子则选中
        if (piece && isCurrentPlayerPiece(piece)) {
            selectPiece(row, col);
        }
    } else {
        var fromRow = selectedCell[0];
        var fromCol = selectedCell[1];

        if (isValidMoveTarget(row, col)) {
            // 点击合法目标 → 执行走棋
            makeMove(fromRow, fromCol, row, col);
        } else if (piece && isCurrentPlayerPiece(piece) && (row !== fromRow || col !== fromCol)) {
            // 点击另一颗己方棋子 → 切换选中
            selectPiece(row, col);
        } else {
            // 点击空白或非法位置 → 取消选中
            deselectPiece();
        }
    }
}

// ============================================================
//                    棋子选中与合法走法显示
// ============================================================

/**
 * 选中棋子：高亮棋子 + 请求合法走法 + 显示可行位置标记
 */
function selectPiece(row, col) {
    deselectPiece();
    selectedCell = [row, col];
    var cell = getCell(row, col);
    var pieceEl = cell.querySelector('.piece');
    if (pieceEl) pieceEl.classList.add('piece-selected');

    fetch('/api/validMoves?row=' + row + '&col=' + col)
        .then(function (res) { return res.json(); })
        .then(function (moves) {
            validMoves = moves;
            showValidMoves(moves);
        })
        .catch(function (err) { console.error('获取合法走法失败:', err); });
}

/**
 * 取消选中：移除高亮和合法走法标记
 */
function deselectPiece() {
    selectedCell = null;
    validMoves = [];
    var selected = document.querySelectorAll('.piece-selected');
    for (var i = 0; i < selected.length; i++) {
        selected[i].classList.remove('piece-selected');
    }
    var dots = document.querySelectorAll('.valid-move-dot, .valid-capture');
    for (var i = 0; i < dots.length; i++) {
        dots[i].remove();
    }
}

/**
 * 在棋盘上显示合法走法标记
 * 空目标位置显示绿色圆点，有棋子的位置显示红色圆环（可吃子）
 */
function showValidMoves(moves) {
    for (var i = 0; i < moves.length; i++) {
        var r = moves[i][0];
        var c = moves[i][1];
        var cell = getCell(r, c);
        var marker;
        if (getPieceAt(r, c)) {
            marker = document.createElement('div');
            marker.className = 'valid-capture';
        } else {
            marker = document.createElement('div');
            marker.className = 'valid-move-dot';
        }
        cell.appendChild(marker);
    }
}

// ============================================================
//                    走棋请求
// ============================================================

/**
 * 执行走棋：向后端发送走棋请求
 * 玩家走棋成功后：
 *   - PVP 模式：直接更新棋盘
 *   - PVE 模式：触发 AI 走棋动画
 */
function makeMove(fromRow, fromCol, toRow, toCol) {
    fetch('/api/move', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ fromRow: fromRow, fromCol: fromCol, toRow: toRow, toCol: toCol })
    })
    .then(function (res) { return res.json(); })
    .then(function (data) {
        if (data.success) {
            lastMove = { fromRow: fromRow, fromCol: fromCol, toRow: toRow, toCol: toCol };
            renderBoard(data.board);
            deselectPiece();
            updateTurnDisplay(data.currentTurn);

            // 同步计时器
            if (data.timerState) {
                syncTimerFromServer(data.timerState);
            }

            // 游戏结束检查
            if (data.checkmate) {
                stopTimer();
                showGameOver(data.winner, false);
                return;
            }
            if (data.check) {
                showMessage('将军！');
            } else {
                clearMessage();
            }

            // PVE 模式下触发 AI 应手
            if (gameMode === 'PVE' && data.currentTurn === 'BLACK') {
                aiThinking = true;
                showMessage('AI 思考中...');
                requestAiMove();
            }
        } else {
            showMessage(data.message);
            deselectPiece();
        }
    })
    .catch(function (err) {
        console.error('走棋请求失败:', err);
        showMessage('网络错误，请重试');
    });
}

// ============================================================
//                    AI 应手（带走棋动画）
// ============================================================

/**
 * 请求 AI 应手
 * 获取 AI 走法后播放三步动画：
 * 1. 高亮起始位置（0.5秒）
 * 2. 棋子移动动画（0.5秒）
 * 3. 目标格闪烁（0.4秒）
 */
function requestAiMove() {
    fetch('/api/ai-move', { method: 'POST' })
    .then(function (res) { return res.json(); })
    .then(function (data) {
        aiThinking = false;

        // 同步计时器
        if (data.timerState) {
            syncTimerFromServer(data.timerState);
        }

        if (data.aiMove) {
            // 记录 AI 走法用于高亮上一步
            lastMove = {
                fromRow: data.aiMove.fromRow, fromCol: data.aiMove.fromCol,
                toRow: data.aiMove.toRow, toCol: data.aiMove.toCol
            };

            // 播放三步走棋动画，动画结束后更新棋盘
            animateAiMove(data.aiMove, function () {
                renderBoard(data.board);
                updateTurnDisplay(data.currentTurn);

                if (data.checkmate) {
                    stopTimer();
                    showGameOver(data.winner, false);
                } else if (data.check) {
                    showMessage('将军！');
                } else {
                    clearMessage();
                }
            });
        } else if (data.checkmate) {
            // AI 无合法走法，被将死
            renderBoard(data.board);
            updateTurnDisplay(data.currentTurn);
            stopTimer();
            showGameOver(data.winner, false);
        } else {
            renderBoard(data.board);
            updateTurnDisplay(data.currentTurn);
            clearMessage();
        }
    })
    .catch(function (err) {
        aiThinking = false;
        console.error('AI 走棋请求失败:', err);
        showMessage('AI 走棋失败，请重试');
    });
}

/**
 * AI 走棋三步动画
 * 1. 高亮源格（500ms）
 * 2. 棋子从源格移动到目标格（CSS transition 500ms）
 * 3. 目标格闪烁（400ms）
 *
 * 动画期间设置 animating=true 阻止玩家点击
 *
 * @param {Object} aiMove - AI 走法 {fromRow, fromCol, toRow, toCol}
 * @param {Function} callback - 动画完成后的回调
 */
function animateAiMove(aiMove, callback) {
    animating = true;

    var fromCell = getCell(aiMove.fromRow, aiMove.fromCol);
    var toCell = getCell(aiMove.toRow, aiMove.toCol);
    var pieceEl = fromCell ? fromCell.querySelector('.piece') : null;

    // 如果找不到棋子元素（异常情况），跳过动画直接回调
    if (!pieceEl || !toCell) {
        animating = false;
        if (callback) callback();
        return;
    }

    // === 第一步：高亮源格（500ms） ===
    fromCell.classList.add('piece-flash-source');

    setTimeout(function () {
        // === 第二步：计算位移，通过 CSS transition 实现棋子平滑移动（500ms） ===
        var fromRect = fromCell.getBoundingClientRect();
        var toRect = toCell.getBoundingClientRect();
        var dx = toRect.left - fromRect.left;
        var dy = toRect.top - fromRect.top;

        pieceEl.classList.add('piece-animating');
        pieceEl.style.left = (46 + dx) + 'px';  // 46 = 棋子初始 left
        pieceEl.style.top = (46 + dy) + 'px';   // 46 = 棋子初始 top

        setTimeout(function () {
            // === 第三步：目标格闪烁（400ms） ===
            fromCell.classList.remove('piece-flash-source');
            toCell.classList.add('cell-flash-target');

            setTimeout(function () {
                // === 动画结束：清除所有动画样式，更新棋盘 ===
                toCell.classList.remove('cell-flash-target');
                pieceEl.classList.remove('piece-animating');
                pieceEl.style.left = '';
                pieceEl.style.top = '';
                animating = false;

                if (callback) callback();
            }, 400);
        }, 500);
    }, 500);
}

// ============================================================
//                    重置游戏
// ============================================================

/**
 * 重置游戏：清空所有状态，重新开始
 */
function resetGame() {
    fetch('/api/reset', { method: 'POST' })
        .then(function (res) { return res.json(); })
        .then(function (data) {
            lastMove = null;
            aiThinking = false;
            animating = false;
            timerGameOver = false;
            renderBoard(data.board);
            deselectPiece();
            updateTurnDisplay(data.currentTurn);
            clearMessage();
            // 同步并重启计时器
            if (data.timerState) {
                syncTimerFromServer(data.timerState);
            }
            startTimer();
            // 移除游戏结束弹窗
            var overlay = document.querySelector('.game-message-overlay');
            if (overlay) overlay.remove();
        })
        .catch(function (err) { console.error('重置游戏失败:', err); });
}

// ============================================================
//                    悔棋
// ============================================================

/**
 * 悔棋
 * PVE 模式下撤销玩家+AI两步，PVP 模式下撤销一步
 */
function undoMove() {
    if (aiThinking || animating || replayMode) return;
    fetch('/api/undo', { method: 'POST' })
        .then(function (res) { return res.json(); })
        .then(function (data) {
            if (data.success) {
                lastMove = null;
                renderBoard(data.board);
                deselectPiece();
                updateTurnDisplay(data.currentTurn);
                clearMessage();
                if (data.timerState) {
                    syncTimerFromServer(data.timerState);
                }
                var overlay = document.querySelector('.game-message-overlay');
                if (overlay) overlay.remove();
                if (data.message) {
                    showMessage(data.message);
                    setTimeout(clearMessage, 1500);
                }
            } else {
                showMessage(data.message);
                setTimeout(clearMessage, 1500);
            }
        })
        .catch(function (err) { console.error('悔棋失败:', err); });
}

// ============================================================
//                    AI 提示（单步最佳走法）
// ============================================================

/**
 * 请求 AI 提示
 * 后端返回最佳走法，在棋盘上短暂高亮显示起始格和目标格（蓝色虚线边框闪烁2秒）
 */
function requestHint() {
    if (aiThinking || animating || replayMode) return;
    if (gameMode === 'PVE' && currentTurn !== 'RED') {
        showMessage('当前不是红方走棋');
        setTimeout(clearMessage, 1500);
        return;
    }
    
    clearHintHighlights();
    closeHintPanel();

    showMessage('AI 分析中...');

    fetch('/api/hint', { method: 'POST' })
        .then(function (res) { return res.json(); })
        .then(function (data) {
            clearMessage();

            if (data.hintMove) {
                // 在棋盘上高亮显示建议的起始格和目标格
                highlightHintMove(data.hintMove);
            } else if (data.message) {
                showMessage(data.message);
                setTimeout(clearMessage, 2000);
            }
        })
        .catch(function (err) {
            clearMessage();
            console.error('获取提示失败:', err);
        });
}

/**
 * 高亮显示 AI 建议的走法（起始格和目标格）
 * 使用蓝色虚线边框闪烁2秒，然后自动清除
 * @param {Object} hint - 提示走法 {fromRow, fromCol, toRow, toCol}
 */
function highlightHintMove(hint) {
    clearHintHighlights();
    
    var fromCell = getCell(hint.fromRow, hint.fromCol);
    var toCell = getCell(hint.toRow, hint.toCol);
    
    if (fromCell) {
        var fromMarker = document.createElement('div');
        fromMarker.className = 'hint-highlight hint-from';
        fromCell.appendChild(fromMarker);
    }
    
    if (toCell) {
        var toMarker = document.createElement('div');
        toMarker.className = 'hint-highlight hint-to';
        toCell.appendChild(toMarker);
    }
    
    // 2秒后自动清除高亮
    setTimeout(function() {
        clearHintHighlights();
    }, 2000);
}

/**
 * 清除棋盘上所有提示高亮标记
 */
function clearHintHighlights() {
    var hints = document.querySelectorAll('.hint-highlight');
    for (var i = 0; i < hints.length; i++) hints[i].remove();
}

/**
 * 获取指定位置棋子的中文显示名称
 * @param {number} row - 行号
 * @param {number} col - 列号
 * @returns {string} 棋子中文名，如 "車"、"炮"
 */
function getPieceDisplayName(row, col) {
    var piece = getPieceAt(row, col);
    return piece ? (PIECE_NAMES[piece] || '?') : '?';
}

// ============================================================
//                    复盘模式
// ============================================================

/**
 * 进入复盘模式
 * 从后端获取完整走法历史，构建棋谱列表
 */
function enterReplay() {
    if (aiThinking || animating) return;

    fetch('/api/replay', { method: 'POST' })
        .then(function (res) { return res.json(); })
        .then(function (data) {
            if (!data.replayMoves || data.replayMoves.length === 0) {
                showMessage('暂无走法记录');
                setTimeout(clearMessage, 1500);
                return;
            }

            replayMode = true;
            replayMoves = data.replayMoves;
            replayCursor = -1;  // 初始局面

            // 切换按钮显示：隐藏普通按钮，显示复盘按钮
            document.getElementById('actionButtons').style.display = 'none';
            document.getElementById('replayButtons').style.display = 'flex';

            // 显示棋谱面板，构建走法列表
            var panel = document.getElementById('replayPanel');
            panel.style.display = 'flex';
            buildReplayList();

            // 显示对局结果
            var resultEl = document.getElementById('replayResult');
            resultEl.textContent = data.gameResult || '';

            // 显示初始局面
            renderReplayBoard();
        })
        .catch(function (err) { console.error('获取复盘数据失败:', err); });
}

/**
 * 构建棋谱走法列表
 * 每步显示格式："1. 紅 車(9,0)→(0,0)" 或 "1. ... 黑 馬(0,1)→(2,2)"
 */
function buildReplayList() {
    var listEl = document.getElementById('replayList');
    listEl.innerHTML = '';

    for (var i = 0; i < replayMoves.length; i++) {
        var move = replayMoves[i];
        var item = document.createElement('div');
        item.className = 'replay-item';
        item.setAttribute('data-index', i);

        var stepNum = Math.floor(i / 2) + 1;
        var isBlack = (move.color === 'BLACK');
        var prefix = isBlack ? (stepNum + '. ... ') : (stepNum + '. ');
        var colorLabel = isBlack ? '黑' : '紅';
        var pieceName = PIECE_NAMES[move.piece] || '?';
        var text = prefix + colorLabel + ' ' + pieceName +
                   '(' + move.fromRow + ',' + move.fromCol + ')→(' +
                   move.toRow + ',' + move.toCol + ')';
        if (move.captured) {
            text += ' 吃' + (PIECE_NAMES[move.captured] || '');
        }

        item.textContent = text;

        // 点击棋谱项跳转到对应局面
        (function (idx) {
            item.addEventListener('click', function () {
                replayCursor = idx;
                renderReplayBoard();
            });
        })(i);

        listEl.appendChild(item);
    }
}

/**
 * 复盘：上一步
 */
function replayPrev() {
    if (!replayMode) return;
    if (replayCursor < 0) return;
    replayCursor--;
    renderReplayBoard();
}

/**
 * 复盘：下一步
 */
function replayNext() {
    if (!replayMode) return;
    if (replayCursor >= replayMoves.length - 1) return;
    replayCursor++;
    renderReplayBoard();
}

/**
 * 退出复盘模式，恢复正常游戏界面
 */
function exitReplay() {
    replayMode = false;
    replayMoves = [];
    replayCursor = -1;

    document.getElementById('replayButtons').style.display = 'none';
    document.getElementById('actionButtons').style.display = 'flex';
    document.getElementById('replayPanel').style.display = 'none';

    // 恢复当前游戏棋盘
    loadGameState();
}

/**
 * 根据复盘游标重建并渲染对应局面
 * 从初始棋盘开始，依次应用前 N 步走法
 */
function renderReplayBoard() {
    // 深拷贝初始棋盘
    var board = [];
    for (var r = 0; r < 10; r++) {
        board[r] = [];
        for (var c = 0; c < 9; c++) {
            board[r][c] = INITIAL_BOARD[r][c];
        }
    }

    // 依次应用走法到游标位置
    for (var i = 0; i <= replayCursor && i < replayMoves.length; i++) {
        var m = replayMoves[i];
        board[m.toRow][m.toCol] = board[m.fromRow][m.fromCol];
        board[m.fromRow][m.fromCol] = null;
    }

    // 设置 lastMove 用于高亮
    if (replayCursor >= 0 && replayCursor < replayMoves.length) {
        var cur = replayMoves[replayCursor];
        lastMove = { fromRow: cur.fromRow, fromCol: cur.fromCol, toRow: cur.toRow, toCol: cur.toCol };
    } else {
        lastMove = null;
    }

    renderBoard(board);

    // 高亮当前选中的棋谱项
    var items = document.querySelectorAll('.replay-item');
    for (var i = 0; i < items.length; i++) {
        items[i].classList.remove('replay-item-active');
        if (i === replayCursor) {
            items[i].classList.add('replay-item-active');
            // 滚动到可见区域
            items[i].scrollIntoView({ block: 'nearest', behavior: 'smooth' });
        }
    }
}

// ============================================================
//                    计时器系统
// ============================================================

/**
 * 启动前端倒计时定时器
 * 每秒递减当前走棋方的时间，每30秒与后端同步一次
 */
function startTimer() {
    stopTimer();
    timerSyncCounter = 0;
    updateTimerDisplay();

    timerInterval = setInterval(function () {
        // 游戏已结束或处于复盘模式 → 不计时
        if (timerGameOver || replayMode) return;

        // 递减当前走棋方的时间
        if (currentTurn === 'RED') {
            redTime = Math.max(0, redTime - 1000);
        } else if (currentTurn === 'BLACK') {
            blackTime = Math.max(0, blackTime - 1000);
        }

        updateTimerDisplay();

        // 超时检测：时间归零 → 游戏结束
        if (redTime <= 0) {
            timerGameOver = true;
            stopTimer();
            showGameOver('黑方', true);
        } else if (blackTime <= 0) {
            timerGameOver = true;
            stopTimer();
            showGameOver('红方', true);
        }

        // 每30秒与后端同步一次，防止前端计时漂移
        timerSyncCounter++;
        if (timerSyncCounter >= 30) {
            timerSyncCounter = 0;
            syncTimerFromServer_async();
        }
    }, 1000);
}

/**
 * 停止前端倒计时
 */
function stopTimer() {
    if (timerInterval) {
        clearInterval(timerInterval);
        timerInterval = null;
    }
}

/**
 * 从服务器返回的 TimerState 同步本地计时器
 * @param {Object} ts - TimerState 对象 {redTime, blackTime, currentTurn, gameOver}
 */
function syncTimerFromServer(ts) {
    if (!ts) return;
    redTime = ts.redTime;
    blackTime = ts.blackTime;
    if (ts.gameOver) {
        timerGameOver = true;
        stopTimer();
    }
    updateTimerDisplay();
}

/**
 * 异步从后端获取最新计时器状态（定时同步用）
 */
function syncTimerFromServer_async() {
    fetch('/api/time')
        .then(function (res) { return res.json(); })
        .then(function (ts) {
            syncTimerFromServer(ts);
        })
        .catch(function (err) { /* 同步失败不影响本地计时 */ });
}

/**
 * 更新计时器显示（格式化为 M:SS）
 * 当前走棋方的计时器添加高亮动画效果
 */
function updateTimerDisplay() {
    var redEl = document.getElementById('timerRedValue');
    var blackEl = document.getElementById('timerBlackValue');
    var redItem = document.getElementById('timerRed');
    var blackItem = document.getElementById('timerBlack');

    redEl.textContent = formatTime(redTime);
    blackEl.textContent = formatTime(blackTime);

    // 当前走棋方的计时器高亮 + 闪烁动画
    if (currentTurn === 'RED' && !timerGameOver) {
        redItem.classList.add('timer-active');
        blackItem.classList.remove('timer-active');
    } else if (currentTurn === 'BLACK' && !timerGameOver) {
        blackItem.classList.add('timer-active');
        redItem.classList.remove('timer-active');
    } else {
        redItem.classList.remove('timer-active');
        blackItem.classList.remove('timer-active');
    }
}

/**
 * 将毫秒数格式化为 "M:SS" 格式
 * @param {number} ms - 毫秒数
 * @returns {string} 格式化的时间字符串，如 "14:59"
 */
function formatTime(ms) {
    var totalSeconds = Math.floor(ms / 1000);
    var minutes = Math.floor(totalSeconds / 60);
    var seconds = totalSeconds % 60;
    return minutes + ':' + (seconds < 10 ? '0' : '') + seconds;
}

// ============================================================
//                    模式切换
// ============================================================

/**
 * 切换游戏模式（PVP / PVE）
 * 切换时会自动重置棋局
 */
function switchMode(mode) {
    gameMode = mode;
    aiThinking = false;
    animating = false;
    timerGameOver = false;
    updateModeButtons();
    updateDifficultyVisibility();
    closeHintPanel();
    clearHintHighlights();

    fetch('/api/mode', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ mode: mode })
    })
    .then(function (res) { return res.json(); })
    .then(function (data) {
        lastMove = null;
        renderBoard(data.board);
        deselectPiece();
        updateTurnDisplay(data.currentTurn);
        clearMessage();
        if (data.timerState) {
            syncTimerFromServer(data.timerState);
        }
        startTimer();
        var overlay = document.querySelector('.game-message-overlay');
        if (overlay) overlay.remove();
    })
    .catch(function (err) { console.error('切换模式失败:', err); });
}

/**
 * 更新模式按钮的选中状态
 */
function updateModeButtons() {
    var btnPVP = document.getElementById('btnPVP');
    var btnPVE = document.getElementById('btnPVE');
    if (gameMode === 'PVP') {
        btnPVP.className = 'mode-btn mode-btn-active';
        btnPVE.className = 'mode-btn';
    } else {
        btnPVP.className = 'mode-btn';
        btnPVE.className = 'mode-btn mode-btn-active';
    }
}

// ============================================================
//                    难度切换
// ============================================================

/**
 * 切换 AI 难度（不重置棋局）
 */
function switchDifficulty(difficulty) {
    currentDifficulty = difficulty;
    updateDifficultyButtons();
    fetch('/api/difficulty', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ difficulty: difficulty })
    })
    .then(function (res) { return res.json(); })
    .catch(function (err) { console.error('切换难度失败:', err); });
}

/**
 * 更新难度按钮的选中状态
 */
function updateDifficultyButtons() {
    document.getElementById('btnEasy').className =
        'diff-btn' + (currentDifficulty === 'EASY' ? ' diff-btn-active' : '');
    document.getElementById('btnMedium').className =
        'diff-btn' + (currentDifficulty === 'MEDIUM' ? ' diff-btn-active' : '');
    document.getElementById('btnHard').className =
        'diff-btn' + (currentDifficulty === 'HARD' ? ' diff-btn-active' : '');
}

/**
 * 根据游戏模式显示/隐藏难度选择器
 */
function updateDifficultyVisibility() {
    document.getElementById('difficultySelector').style.display =
        (gameMode === 'PVE') ? 'flex' : 'none';
}

// ============================================================
//                    回合显示与消息
// ============================================================

/**
 * 更新回合指示器显示
 */
function updateTurnDisplay(turn) {
    currentTurn = turn;
    var dot = document.getElementById('turnDot');
    var text = document.getElementById('turnText');
    if (turn === 'RED') {
        dot.className = 'turn-dot turn-dot-red';
        text.textContent = '红方走棋';
    } else {
        dot.className = 'turn-dot turn-dot-black';
        text.textContent = '黑方走棋';
    }
    updateTimerDisplay();
}

/**
 * 显示消息文字（如"将军！"、"AI 思考中..."）
 */
function showMessage(msg) {
    document.getElementById('gameMessage').textContent = msg;
}

/**
 * 清除消息文字和将军高亮
 */
function clearMessage() {
    document.getElementById('gameMessage').textContent = '';
    var checked = document.querySelectorAll('.piece-check');
    for (var i = 0; i < checked.length; i++) checked[i].classList.remove('piece-check');
}

// ============================================================
//                    游戏结束弹窗
// ============================================================

/**
 * 显示游戏结束弹窗
 * @param {string} winner - 获胜方名称（如 "红方"、"黑方"）
 * @param {boolean} isTimeout - 是否因超时导致的结束
 */
function showGameOver(winner, isTimeout) {
    stopTimer();
    var msg = isTimeout ? '超时判负！' : '将死！';
    var overlay = document.createElement('div');
    overlay.className = 'game-message-overlay';
    overlay.innerHTML =
        '<div class="game-message-modal">' +
        '  <h2>' + msg + '</h2>' +
        '  <p>' + winner + ' 获胜！</p>' +
        '  <button onclick="this.parentElement.parentElement.remove(); resetGame();">再来一局</button>' +
        '</div>';
    document.body.appendChild(overlay);
}

// ============================================================
//                    工具方法
// ============================================================

/**
 * 根据行列号获取格子 DOM 元素
 */
function getCell(row, col) {
    return document.querySelector('.cell[data-row="' + row + '"][data-col="' + col + '"]');
}

/**
 * 获取指定位置的棋子代码
 * @returns {string|null} 棋子代码（如 "r_ju"）或 null
 */
function getPieceAt(row, col) {
    var cell = getCell(row, col);
    var pieceEl = cell ? cell.querySelector('.piece') : null;
    return pieceEl ? pieceEl.getAttribute('data-piece') : null;
}

/**
 * 判断棋子是否属于当前玩家
 * PVE 模式下玩家只能操作红方
 */
function isCurrentPlayerPiece(piece) {
    if (!piece) return false;
    if (gameMode === 'PVE') return piece.charAt(0) === 'r';
    if (currentTurn === 'RED') return piece.charAt(0) === 'r';
    if (currentTurn === 'BLACK') return piece.charAt(0) === 'b';
    return false;
}

/**
 * 判断目标位置是否是当前选中棋子的合法走法
 */
function isValidMoveTarget(row, col) {
    for (var i = 0; i < validMoves.length; i++) {
        if (validMoves[i][0] === row && validMoves[i][1] === col) return true;
    }
    return false;
}
