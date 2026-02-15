package com.checkers3d;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {
    private CheckersBoardView boardView;
    private TextView statusText;
    private final Handler handler = new Handler(Looper.getMainLooper());
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        
        boardView = findViewById(R.id.boardView);
        statusText = findViewById(R.id.statusText);
        
        // Difficulty buttons
        Button easyBtn = findViewById(R.id.easyButton);
        Button mediumBtn = findViewById(R.id.mediumButton);
        Button hardBtn = findViewById(R.id.hardButton);
        
        easyBtn.setOnClickListener(v -> {
            boardView.setDifficulty(CheckersBoardView.Difficulty.EASY);
            boardView.reset();
            updateDifficultyButtons();
            updateStatus();
            if (!boardView.isRedTurn()) {
                handler.postDelayed(() -> boardView.makeAIMove(), 500);
            }
        });
        
        mediumBtn.setOnClickListener(v -> {
            boardView.setDifficulty(CheckersBoardView.Difficulty.MEDIUM);
            boardView.reset();
            updateDifficultyButtons();
            updateStatus();
            if (!boardView.isRedTurn()) {
                handler.postDelayed(() -> boardView.makeAIMove(), 500);
            }
        });
        
        hardBtn.setOnClickListener(v -> {
            boardView.setDifficulty(CheckersBoardView.Difficulty.HARD);
            boardView.reset();
            updateDifficultyButtons();
            updateStatus();
            if (!boardView.isRedTurn()) {
                handler.postDelayed(() -> boardView.makeAIMove(), 500);
            }
        });
        
        // Reset button
        Button resetBtn = findViewById(R.id.resetButton);
        resetBtn.setOnClickListener(v -> {
            boardView.reset();
            updateStatus();
            if (!boardView.isRedTurn()) {
                handler.postDelayed(() -> boardView.makeAIMove(), 500);
            }
        });
        
        // AI moves automatically after player moves
        boardView.setOnTurnChangeListener(() -> {
            updateStatus();
            if (!boardView.isRedTurn() && !boardView.isGameOver()) {
                handler.postDelayed(() -> boardView.makeAIMove(), 400);
            }
        });
        
        updateDifficultyButtons();
    }
    
    private void updateDifficultyButtons() {
        Button easyBtn = findViewById(R.id.easyButton);
        Button mediumBtn = findViewById(R.id.mediumButton);
        Button hardBtn = findViewById(R.id.hardButton);
        
        CheckersBoardView.Difficulty diff = boardView.getDifficulty();
        easyBtn.setBackgroundColor(diff == CheckersBoardView.Difficulty.EASY ? 0xFF00FF00 : 0xFFCCCCCC);
        mediumBtn.setBackgroundColor(diff == CheckersBoardView.Difficulty.MEDIUM ? 0xFF00FF00 : 0xFFCCCCCC);
        hardBtn.setBackgroundColor(diff == CheckersBoardView.Difficulty.HARD ? 0xFF00FF00 : 0xFFCCCCCC);
    }
    
    private void updateStatus() {
        if (boardView.isGameOver()) {
            String winner = boardView.getWinner();
            statusText.setText(winner != null ? winner + " Wins!" : "Game Over");
        } else {
            String diff = boardView.getDifficulty().name();
            String turn = boardView.isRedTurn() ? "Your Turn" : "AI Thinking...";
            statusText.setText(turn + " (" + diff + ")");
        }
    }
}
