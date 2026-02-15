package com.checkers3d;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class CheckersBoardView extends View {
    private static final int BOARD_SIZE = 8;
    
    private Paint darkPaint = new Paint();
    private Paint lightPaint = new Paint();
    private Paint redPiecePaint = new Paint();
    private Paint blackPiecePaint = new Paint();
    private Paint highlightPaint = new Paint();
    private Paint borderPaint = new Paint();
    
    private int[][] board = new int[BOARD_SIZE][BOARD_SIZE];
    private int selectedRow = -1;
    private int selectedCol = -1;
    private boolean isRedTurn = true;
    private List<int[]> validMoves = new ArrayList<>();
    private boolean gameOver = false;
    private String winner = null;
    private TurnChangeListener turnChangeListener;
    private Random random = new Random();
    
    private boolean mustJump = false;
    private List<int[]> forcedJumps = new ArrayList<>();
    private boolean isMultiJump = false;
    
    public enum Difficulty { EASY, MEDIUM, HARD }
    private Difficulty difficulty = Difficulty.MEDIUM;
    
    public interface TurnChangeListener { void onTurnChanged(); }
    
    public CheckersBoardView(Context context) { super(context); init(); }
    public CheckersBoardView(Context context, AttributeSet attrs) { super(context, attrs); init(); }
    
    public void setOnTurnChangeListener(TurnChangeListener listener) { this.turnChangeListener = listener; }
    public void setDifficulty(Difficulty diff) { this.difficulty = diff; }
    public Difficulty getDifficulty() { return difficulty; }
    
    private void init() {
        darkPaint.setColor(Color.rgb(139, 69, 19));
        darkPaint.setStyle(Paint.Style.FILL);
        lightPaint.setColor(Color.rgb(245, 222, 179));
        lightPaint.setStyle(Paint.Style.FILL);
        redPiecePaint.setColor(Color.rgb(200, 50, 50));
        redPiecePaint.setStyle(Paint.Style.FILL);
        blackPiecePaint.setColor(Color.rgb(50, 50, 50));
        blackPiecePaint.setStyle(Paint.Style.FILL);
        highlightPaint.setColor(Color.rgb(255, 255, 0));
        highlightPaint.setStyle(Paint.Style.STROKE);
        highlightPaint.setStrokeWidth(4f);
        borderPaint.setColor(Color.rgb(80, 40, 10));
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(8f);
        initBoard();
    }
    
    private void initBoard() {
        for (int r = 0; r < BOARD_SIZE; r++) {
            for (int c = 0; c < BOARD_SIZE; c++) {
                if ((r + c) % 2 == 1) {
                    if (r < 3) board[r][c] = 2;
                    else if (r > 4) board[r][c] = 1;
                    else board[r][c] = 0;
                } else board[r][c] = 0;
            }
        }
        isMultiJump = false;
        checkForcedJumps();
    }
    
    public boolean isRedTurn() { return isRedTurn; }
    public boolean isGameOver() { return gameOver; }
    public String getWinner() { return winner; }
    
    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        setMeasuredDimension(MeasureSpec.getSize(widthMeasureSpec), MeasureSpec.getSize(widthMeasureSpec));
    }
    
    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float cellSize = Math.min(60, Math.max(35, (getWidth() - 80) / BOARD_SIZE));
        float pieceRadius = cellSize * 0.4f;
        float offsetX = (getWidth() - BOARD_SIZE * cellSize) / 2;
        float offsetY = 40f;
        
        for (int r = 0; r < BOARD_SIZE; r++) {
            for (int c = 0; c < BOARD_SIZE; c++) {
                float left = offsetX + c * cellSize;
                float top = offsetY + r * cellSize;
                Paint paint = ((r + c) % 2 == 0) ? lightPaint : darkPaint;
                canvas.drawRect(left, top, left + cellSize, top + cellSize, paint);
                
                int piece = board[r][c];
                if (piece > 0) {
                    float cx = left + cellSize / 2;
                    float cy = top + cellSize / 2;
                    Paint piecePaint = isRedPiece(piece) ? redPiecePaint : blackPiecePaint;
                    Paint shadow = new Paint(piecePaint);
                    shadow.setColor(Color.argb(100, 0, 0, 0));
                    canvas.drawCircle(cx + 2, cy + 2, pieceRadius, shadow);
                    canvas.drawCircle(cx, cy, pieceRadius, piecePaint);
                    Paint hl = new Paint();
                    hl.setColor(Color.argb(80, 255, 255, 255));
                    canvas.drawCircle(cx - pieceRadius/3, cy - pieceRadius/3, pieceRadius/4, hl);
                    if (isKing(piece)) {
                        Paint crown = new Paint();
                        crown.setColor(Color.YELLOW);
                        crown.setTextSize(pieceRadius * 0.8f);
                        crown.setTextAlign(Paint.Align.CENTER);
                        canvas.drawText("K", cx, cy + pieceRadius/3, crown);
                    }
                }
                
                if (r == selectedRow && c == selectedCol) {
                    canvas.drawRect(left, top, left + cellSize, top + cellSize, highlightPaint);
                }
                
                for (int[] jump : forcedJumps) {
                    if (jump[0] == r && jump[1] == c) {
                        Paint fp = new Paint();
                        fp.setColor(Color.argb(150, 255, 100, 0));
                        fp.setStyle(Paint.Style.STROKE);
                        fp.setStrokeWidth(4f);
                        canvas.drawRect(left + 2, top + 2, left + cellSize - 2, top + cellSize - 2, fp);
                    }
                }
                
                for (int[] move : validMoves) {
                    if (move[0] == r && move[1] == c) {
                        Paint mp = new Paint();
                        mp.setColor(Color.argb(100, 0, 255, 0));
                        canvas.drawCircle(left + cellSize/2, top + cellSize/2, pieceRadius/2, mp);
                    }
                }
            }
        }
        canvas.drawRect(offsetX - 4, offsetY - 4, offsetX + BOARD_SIZE * cellSize + 4, offsetY + BOARD_SIZE * cellSize + 4, borderPaint);
    }
    
    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getAction() == MotionEvent.ACTION_DOWN && !gameOver && isRedTurn) {
            float cellSize = Math.min(60, Math.max(35, (getWidth() - 80) / BOARD_SIZE));
            float offsetX = (getWidth() - BOARD_SIZE * cellSize) / 2;
            float offsetY = 40f;
            int c = (int)((event.getX() - offsetX) / cellSize);
            int r = (int)((event.getY() - offsetY) / cellSize);
            
            if (r >= 0 && r < BOARD_SIZE && c >= 0 && c < BOARD_SIZE) {
                int piece = board[r][c];
                
                if (selectedRow == -1) {
                    // Select a piece
                    if (isRedPiece(piece) && (!mustJump || canPieceJump(r, c, piece))) {
                        selectedRow = r; selectedCol = c;
                        calcMoves(r, c, mustJump || isMultiJump);
                    }
                } else {
                    // Try to move
                    for (int[] move : validMoves) {
                        if (move[0] == r && move[1] == c) {
                            doMove(selectedRow, selectedCol, r, c);
                            if (!isMultiJump) {
                                selectedRow = -1; selectedCol = -1; validMoves.clear();
                            }
                            invalidate();
                            notifyChange();
                            return true;
                        }
                    }
                    
                    // Change selection or deselect
                    if (isRedPiece(piece) && (!mustJump || canPieceJump(r, c, piece))) {
                        selectedRow = r; selectedCol = c;
                        calcMoves(r, c, mustJump || isMultiJump);
                    } else {
                        selectedRow = -1; selectedCol = -1;
                        validMoves.clear();
                    }
                }
                invalidate();
            }
        }
        return true;
    }
    
    private boolean isRedPiece(int piece) { return piece == 1 || piece == 5; }
    private boolean isBlackPiece(int piece) { return piece == 2 || piece == 6; }
    private boolean isKing(int piece) { return (piece & 4) != 0; }
    
    private void notifyChange() { if (turnChangeListener != null) turnChangeListener.onTurnChanged(); }
    
    private void checkForcedJumps() {
        forcedJumps.clear();
        if (isMultiJump) return;
        
        int playerPiece = isRedTurn ? 1 : 2;
        for (int r = 0; r < BOARD_SIZE; r++) {
            for (int c = 0; c < BOARD_SIZE; c++) {
                int piece = board[r][c];
                if ((isRedTurn && isRedPiece(piece)) || (!isRedTurn && isBlackPiece(piece))) {
                    if (canPieceJump(r, c, piece)) {
                        forcedJumps.add(new int[]{r, c});
                    }
                }
            }
        }
        mustJump = !forcedJumps.isEmpty();
    }
    
    private boolean canPieceJump(int r, int c, int piece) {
        boolean isRed = isRedPiece(piece);
        boolean king = isKing(piece);
        int dir = isRed ? -1 : 1;
        
        for (int dc : new int[]{-1, 1}) {
            // Regular direction
            int jr = r + dir * 2, jc = c + dc * 2;
            int mr = r + dir, mc = c + dc;
            if (isValid(jr, jc) && board[jr][jc] == 0 && isValid(mr, mc)) {
                int midPiece = board[mr][mc];
                if (midPiece != 0 && ((isRed && isBlackPiece(midPiece)) || (!isRed && isRedPiece(midPiece)))) {
                    return true;
                }
            }
            // King opposite direction
            if (king) {
                int kjr = r - dir * 2, kjc = c + dc * 2;
                int kmr = r - dir, kmc = c + dc;
                if (isValid(kjr, kjc) && board[kjr][kjc] == 0 && isValid(kmr, kmc)) {
                    int midPiece = board[kmr][kmc];
                    if (midPiece != 0 && ((isRed && isBlackPiece(midPiece)) || (!isRed && isRedPiece(midPiece)))) {
                        return true;
                    }
                }
            }
        }
        return false;
    }
    
    private boolean isValid(int r, int c) { return r >= 0 && r < BOARD_SIZE && c >= 0 && c < BOARD_SIZE; }
    
    private void calcMoves(int r, int c, boolean jumpsOnly) {
        validMoves.clear();
        int piece = board[r][c];
        boolean isRed = isRedPiece(piece);
        boolean king = isKing(piece);
        int dir = isRed ? -1 : 1;
        
        // Check global jumps if not already in multi-jump
        if (!jumpsOnly && !isMultiJump) {
            int playerPiece = isRed ? 1 : 2;
            boolean hasGlobalJump = false;
            for (int i = 0; i < BOARD_SIZE && !hasGlobalJump; i++) {
                for (int j = 0; j < BOARD_SIZE && !hasGlobalJump; j++) {
                    int p = board[i][j];
                    if ((isRed && isRedPiece(p)) || (!isRed && isBlackPiece(p))) {
                        if (canPieceJump(i, j, p)) hasGlobalJump = true;
                    }
                }
            }
            if (hasGlobalJump) jumpsOnly = true;
        }
        
        if (!jumpsOnly) {
            for (int dc : new int[]{-1, 1}) {
                int nr = r + dir, nc = c + dc;
                if (isValid(nr, nc) && board[nr][nc] == 0) validMoves.add(new int[]{nr, nc});
                if (king) {
                    int knr = r - dir, knc = c + dc;
                    if (isValid(knr, knc) && board[knr][knc] == 0) validMoves.add(new int[]{knr, knc});
                }
            }
        }
        
        // Jump moves
        for (int dc : new int[]{-1, 1}) {
            // Regular direction
            int jr = r + dir * 2, jc = c + dc * 2;
            int mr = r + dir, mc = c + dc;
            if (isValid(jr, jc) && board[jr][jc] == 0 && isValid(mr, mc)) {
                int midPiece = board[mr][mc];
                if (midPiece != 0 && ((isRed && isBlackPiece(midPiece)) || (!isRed && isRedPiece(midPiece)))) {
                    validMoves.add(new int[]{jr, jc});
                }
            }
            // King opposite direction
            if (king) {
                int kjr = r - dir * 2, kjc = c + dc * 2;
                int kmr = r - dir, kmc = c + dc;
                if (isValid(kjr, kjc) && board[kjr][kjc] == 0 && isValid(kmr, kmc)) {
                    int midPiece = board[kmr][kmc];
                    if (midPiece != 0 && ((isRed && isBlackPiece(midPiece)) || (!isRed && isRedPiece(midPiece)))) {
                        validMoves.add(new int[]{kjr, kjc});
                    }
                }
            }
        }
    }
    
    private void doMove(int fr, int fc, int tr, int tc) {
        int piece = board[fr][fc];
        
        // Check if this is a jump
        boolean isJump = Math.abs(tr - fr) == 2;
        
        // Move the piece
        board[tr][tc] = piece;
        board[fr][fc] = 0;
        
        // Capture if jump
        if (isJump) {
            int mr = (fr + tr) / 2, mc = (fc + tc) / 2;
            board[mr][mc] = 0;
        }
        
        // King promotion
        if ((piece == 1 && tr == 0) || (piece == 2 && tr == BOARD_SIZE - 1)) {
            piece = piece | 4;
            board[tr][tc] = piece;
        }
        
        // Multi-jump: if this was a jump and can jump again
        if (isJump && canPieceJump(tr, tc, piece)) {
            isMultiJump = true;
            isRedTurn = true; // Same player continues
            selectedRow = tr;
            selectedCol = tc;
            calcMoves(tr, tc, true);
            mustJump = true;
            forcedJumps.clear();
            forcedJumps.add(new int[]{tr, tc});
            invalidate();
            notifyChange();
            return;
        }
        
        // End turn
        isMultiJump = false;
        isRedTurn = !isRedTurn;
        checkForcedJumps();
        checkWin();
    }
    
    // AI
    public void makeAIMove() {
        List<int[]> jumps = new ArrayList<>(), regular = new ArrayList<>();
        
        for (int r = 0; r < BOARD_SIZE; r++) {
            for (int c = 0; c < BOARD_SIZE; c++) {
                int piece = board[r][c];
                if (isBlackPiece(piece)) {
                    boolean king = isKing(piece);
                    int dir = 1;
                    
                    for (int dc : new int[]{-1, 1}) {
                        // Jump
                        int jr = r + dir * 2, jc = c + dc * 2, mr = r + dir, mc = c + dc;
                        if (isValid(jr, jc) && board[jr][jc] == 0 && isValid(mr, mc) && 
                            isRedPiece(board[mr][mc])) {
                            jumps.add(new int[]{r, c, jr, jc});
                        }
                        // Regular
                        int nr = r + dir, nc = c + dc;
                        if (isValid(nr, nc) && board[nr][nc] == 0) regular.add(new int[]{r, c, nr, nc});
                        
                        // King
                        if (king) {
                            int kjr = r - dir * 2, kjc = c + dc * 2, kmr = r - dir, kmc = c + dc;
                            if (isValid(kjr, kjc) && board[kjr][kjc] == 0 && isValid(kmr, kmc) && 
                                isRedPiece(board[kmr][kmc])) {
                                jumps.add(new int[]{r, c, kjr, kjc});
                            }
                            int knr = r - dir, knc = c + dc;
                            if (isValid(knr, knc) && board[knr][knc] == 0) regular.add(new int[]{r, c, knr, knc});
                        }
                    }
                }
            }
        }
        
        if (jumps.isEmpty() && regular.isEmpty()) return;
        
        int[] move;
        if (!jumps.isEmpty()) {
            if (difficulty == Difficulty.HARD) {
                int best = -100, idx = 0;
                for (int i = 0; i < jumps.size(); i++) {
                    int sc = (jumps.get(i)[2] - jumps.get(i)[0]) * 3;
                    if (jumps.get(i)[3] == 0 || jumps.get(i)[3] == 7) sc += 2;
                    sc += random.nextInt(3);
                    if (sc > best) { best = sc; idx = i; }
                }
                move = jumps.get(idx);
            } else if (difficulty == Difficulty.EASY && random.nextFloat() < 0.3f && !regular.isEmpty()) {
                move = regular.get(random.nextInt(regular.size()));
            } else {
                move = jumps.get(random.nextInt(jumps.size()));
            }
        } else {
            if (difficulty == Difficulty.HARD) {
                int best = -100, idx = 0;
                for (int i = 0; i < regular.size(); i++) {
                    int sc = (regular.get(i)[2] - regular.get(i)[0]) * 2;
                    if (regular.get(i)[3] == 0 || regular.get(i)[3] == 7) sc += 1;
                    sc += random.nextInt(3);
                    if (sc > best) { best = sc; idx = i; }
                }
                move = regular.get(idx);
            } else if (difficulty == Difficulty.EASY && random.nextFloat() < 0.3f) {
                move = regular.get(random.nextInt(regular.size()));
            } else {
                move = regular.get(random.nextInt(regular.size()));
            }
        }
        
        doMove(move[0], move[1], move[2], move[3]);
        
        // AI multi-jump
        while (isMultiJump && !gameOver) {
            int piece = board[selectedRow][selectedCol];
            List<int[]> moreJumps = new ArrayList<>();
            boolean king = isKing(piece);
            int dir = 1;
            
            for (int dc : new int[]{-1, 1}) {
                int jr = selectedRow + dir * 2, jc = selectedCol + dc * 2;
                int mr = selectedRow + dir, mc = selectedCol + dc;
                if (isValid(jr, jc) && board[jr][jc] == 0 && isValid(mr, mc) && isRedPiece(board[mr][mc])) {
                    moreJumps.add(new int[]{selectedRow, selectedCol, jr, jc});
                }
                if (king) {
                    int kjr = selectedRow - dir * 2, kjc = selectedCol + dc * 2;
                    int kmr = selectedRow - dir, kmc = selectedCol + dc;
                    if (isValid(kjr, kjc) && board[kjr][kjc] == 0 && isValid(kmr, kmc) && isRedPiece(board[kmr][kmc])) {
                        moreJumps.add(new int[]{selectedRow, selectedCol, kjr, kjc});
                    }
                }
            }
            
            if (!moreJumps.isEmpty()) {
                move = moreJumps.get(random.nextInt(moreJumps.size()));
                doMove(move[0], move[1], move[2], move[3]);
            } else {
                break;
            }
        }
        
        invalidate();
        notifyChange();
    }
    
    private void checkWin() {
        int red = 0, black = 0;
        for (int r = 0; r < BOARD_SIZE; r++) {
            for (int c = 0; c < BOARD_SIZE; c++) {
                if (isRedPiece(board[r][c])) red++;
                if (isBlackPiece(board[r][c])) black++;
            }
        }
        if (red == 0) { winner = "Black"; gameOver = true; }
        else if (black == 0) { winner = "Red"; gameOver = true; }
        
        if (!gameOver) {
            boolean hasMove = false;
            int playerPiece = isRedTurn ? 1 : 2;
            for (int r = 0; r < BOARD_SIZE && !hasMove; r++) {
                for (int c = 0; c < BOARD_SIZE && !hasMove; c++) {
                    int p = board[r][c];
                    if ((isRedTurn && isRedPiece(p)) || (!isRedTurn && isBlackPiece(p))) {
                        if (canPieceJump(r, c, p)) { hasMove = true; break; }
                        // Check regular moves
                        int dir = isRedTurn ? -1 : 1;
                        for (int dc : new int[]{-1, 1}) {
                            int nr = r + dir, nc = c + dc;
                            if (isValid(nr, nc) && board[nr][nc] == 0) { hasMove = true; break; }
                            if (isKing(p)) {
                                int knr = r - dir, knc = c + dc;
                                if (isValid(knr, knc) && board[knr][knc] == 0) { hasMove = true; break; }
                            }
                        }
                    }
                }
            }
            if (!hasMove) { winner = isRedTurn ? "Black" : "Red"; gameOver = true; }
        }
    }
    
    public void reset() {
        isRedTurn = true;
        initBoard();
        selectedRow = -1; selectedCol = -1;
        validMoves.clear();
        gameOver = false; winner = null;
        isMultiJump = false;
        invalidate();
    }
}
