
package com.example.wakecheck;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

public class MathChallengeActivity extends AppCompatActivity {

    private TextView tvProgress;
    private TextView tvQuestion;
    private TextView tvScore;
    private RadioGroup rgAnswers;
    private RadioButton rbOption1;
    private RadioButton rbOption2;
    private RadioButton rbOption3;
    private RadioButton rbOption4;
    private Button btnSubmit;

    private final Random random = new Random();

    private int currentQuestion = 0;
    private int correctAnswers = 0;

    private static final int TOTAL_QUESTIONS = 3;
    private static final int PASS_SCORE = 2;

    private int correctAnswer;

    private static class Question {
        String text;
        int answer;

        Question(String text, int answer) {
            this.text = text;
            this.answer = answer;
        }
    }

    private final List<Question> questions = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_math_challenge);

        tvProgress = findViewById(R.id.tvMathProgress);
        tvQuestion = findViewById(R.id.tvMathQuestion);
        tvScore = findViewById(R.id.tvMathScore);

        rgAnswers = findViewById(R.id.rgMathAnswers);

        rbOption1 = findViewById(R.id.rbMathOption1);
        rbOption2 = findViewById(R.id.rbMathOption2);
        rbOption3 = findViewById(R.id.rbMathOption3);
        rbOption4 = findViewById(R.id.rbMathOption4);

        btnSubmit = findViewById(R.id.btnMathSubmit);

        generateQuestions();
        showQuestion();

        btnSubmit.setOnClickListener(v -> checkAnswer());
    }

    private void generateQuestions() {

        questions.clear();

        for (int i = 0; i < TOTAL_QUESTIONS; i++) {

            int type = random.nextInt(4);

            int a;
            int b;
            int answer;
            String question;

            switch (type) {

                case 0:
                    a = random.nextInt(30) + 15;
                    b = random.nextInt(20) + 10;
                    answer = a * b;

                    question = a + " x " + b + " = ?";
                    break;

                case 1:
                    a = random.nextInt(100) + 50;
                    b = random.nextInt(40) + 10;

                    if (b > a) {
                        int temp = a;
                        a = b;
                        b = temp;
                    }

                    answer = a - b;
                    question = a + " - " + b + " = ?";
                    break;

                case 2:
                    a = (random.nextInt(10) + 2) * 5;
                    b = random.nextInt(8) + 2;

                    answer = a * b;

                    question = "Jika " + a +
                            " dikalikan " + b +
                            ", berapa hasilnya?";
                    break;

                default:
                    a = random.nextInt(8) + 2;
                    b = random.nextInt(8) + 2;

                    answer = (a + b) * 2;

                    question = "Jika a = " + a +
                            " dan b = " + b +
                            ", berapa nilai 2(a + b)?";
                    break;
            }

            questions.add(new Question(question, answer));
        }
    }

    private void showQuestion() {

        if (currentQuestion >= TOTAL_QUESTIONS) {
            showFinalResult();
            return;
        }

        Question question = questions.get(currentQuestion);

        correctAnswer = question.answer;

        tvProgress.setText(
                "QUESTION " + (currentQuestion + 1) +
                        " / " + TOTAL_QUESTIONS
        );

        tvQuestion.setText(question.text);

        tvScore.setText(
                "Jawaban benar: " + correctAnswers
        );

        rgAnswers.clearCheck();

        List<Integer> options = generateOptions(correctAnswer);

        rbOption1.setText(String.valueOf(options.get(0)));
        rbOption2.setText(String.valueOf(options.get(1)));
        rbOption3.setText(String.valueOf(options.get(2)));
        rbOption4.setText(String.valueOf(options.get(3)));

        btnSubmit.setText("SUBMIT ANSWER");
    }

    private List<Integer> generateOptions(int answer) {

        List<Integer> options = new ArrayList<>();

        options.add(answer);

        while (options.size() < 4) {

            int difference = random.nextInt(21) + 5;
            int wrongAnswer;

            if (random.nextBoolean()) {
                wrongAnswer = answer + difference;
            } else {
                wrongAnswer = Math.max(0, answer - difference);
            }

            if (!options.contains(wrongAnswer)) {
                options.add(wrongAnswer);
            }
        }

        Collections.shuffle(options);

        return options;
    }

    private void checkAnswer() {

        int selectedId = rgAnswers.getCheckedRadioButtonId();

        if (selectedId == -1) {

            Toast.makeText(
                    this,
                    "Pilih salah satu jawaban terlebih dahulu!",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        RadioButton selectedOption = findViewById(selectedId);

        int selectedAnswer = Integer.parseInt(
                selectedOption.getText().toString()
        );

        if (selectedAnswer == correctAnswer) {
            correctAnswers++;

            Toast.makeText(
                    this,
                    "Jawaban benar!",
                    Toast.LENGTH_SHORT
            ).show();

        } else {

            Toast.makeText(
                    this,
                    "Jawaban belum tepat.",
                    Toast.LENGTH_SHORT
            ).show();
        }

        currentQuestion++;

        rgAnswers.postDelayed(() -> {
            showQuestion();
        }, 500);
    }

    private void showFinalResult() {

        if (correctAnswers >= PASS_SCORE) {

            tvProgress.setText("CHALLENGE COMPLETED");

            tvQuestion.setText(
                    "HEBAT!\n\n" +
                            "Kamu berhasil menyelesaikan Math Challenge.\n\n" +
                            "Skor: " + correctAnswers + "/" +
                            TOTAL_QUESTIONS
            );

            tvScore.setText("Misi berikutnya menanti!");

            rgAnswers.setVisibility(View.GONE);

            btnSubmit.setText("CONTINUE");
            btnSubmit.setOnClickListener(v -> {
                setResult(RESULT_OK);
                finish();
            });

        } else {

            tvProgress.setText("CHALLENGE FAILED");

            tvQuestion.setText(
                    "Belum berhasil!\n\n" +
                            "Skor kamu: " + correctAnswers + "/" +
                            TOTAL_QUESTIONS +
                            "\n\nKamu membutuhkan minimal 2 jawaban benar."
            );

            tvScore.setText("Jangan menyerah!");

            rgAnswers.setVisibility(View.GONE);

            btnSubmit.setText("TRY AGAIN");

            btnSubmit.setOnClickListener(v -> {

                currentQuestion = 0;
                correctAnswers = 0;

                rgAnswers.setVisibility(View.VISIBLE);

                generateQuestions();
                showQuestion();

                btnSubmit.setOnClickListener(
                        view -> checkAnswer()
                );
            });
        }
    }
}
