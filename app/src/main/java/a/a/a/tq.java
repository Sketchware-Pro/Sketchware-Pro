package a.a.a;

import android.content.Context;

import com.besome.sketch.beans.QuizBean;

import java.util.ArrayList;

import pro.sketchware.R;
import pro.sketchware.SketchApplication;

public class tq {
    public static ArrayList<QuizBean> a;

    private static final int[] QUIZ_OX_ANSWERS = {
            QuizBean.QUIZ_FALSE, QuizBean.QUIZ_FALSE, QuizBean.QUIZ_FALSE, QuizBean.QUIZ_FALSE, QuizBean.QUIZ_FALSE, QuizBean.QUIZ_FALSE, QuizBean.QUIZ_FALSE, QuizBean.QUIZ_FALSE,
            QuizBean.QUIZ_FALSE, QuizBean.QUIZ_FALSE, QuizBean.QUIZ_FALSE, QuizBean.QUIZ_FALSE, QuizBean.QUIZ_FALSE, QuizBean.QUIZ_FALSE, QuizBean.QUIZ_FALSE, QuizBean.QUIZ_FALSE,
            QuizBean.QUIZ_FALSE, QuizBean.QUIZ_FALSE, QuizBean.QUIZ_FALSE, QuizBean.QUIZ_FALSE, QuizBean.QUIZ_FALSE, QuizBean.QUIZ_FALSE, QuizBean.QUIZ_FALSE, QuizBean.QUIZ_FALSE,
            QuizBean.QUIZ_FALSE, QuizBean.QUIZ_FALSE, QuizBean.QUIZ_FALSE, QuizBean.QUIZ_FALSE, QuizBean.QUIZ_FALSE, QuizBean.QUIZ_FALSE, QuizBean.QUIZ_FALSE, QuizBean.QUIZ_FALSE,
            QuizBean.QUIZ_FALSE, QuizBean.QUIZ_FALSE, QuizBean.QUIZ_FALSE, QuizBean.QUIZ_FALSE, QuizBean.QUIZ_FALSE, QuizBean.QUIZ_FALSE, QuizBean.QUIZ_FALSE, QuizBean.QUIZ_FALSE,
            QuizBean.QUIZ_FALSE, QuizBean.QUIZ_FALSE, QuizBean.QUIZ_FALSE, QuizBean.QUIZ_FALSE, QuizBean.QUIZ_FALSE, QuizBean.QUIZ_FALSE, QuizBean.QUIZ_FALSE, QuizBean.QUIZ_FALSE,
            QuizBean.QUIZ_FALSE, QuizBean.QUIZ_FALSE, QuizBean.QUIZ_FALSE, QuizBean.QUIZ_TRUE, QuizBean.QUIZ_TRUE, QuizBean.QUIZ_TRUE, QuizBean.QUIZ_TRUE, QuizBean.QUIZ_TRUE,
            QuizBean.QUIZ_TRUE, QuizBean.QUIZ_TRUE, QuizBean.QUIZ_TRUE, QuizBean.QUIZ_TRUE, QuizBean.QUIZ_TRUE, QuizBean.QUIZ_TRUE, QuizBean.QUIZ_TRUE, QuizBean.QUIZ_TRUE,
            QuizBean.QUIZ_TRUE, QuizBean.QUIZ_TRUE, QuizBean.QUIZ_TRUE, QuizBean.QUIZ_TRUE, QuizBean.QUIZ_TRUE, QuizBean.QUIZ_TRUE, QuizBean.QUIZ_TRUE, QuizBean.QUIZ_TRUE,
            QuizBean.QUIZ_TRUE, QuizBean.QUIZ_TRUE, QuizBean.QUIZ_TRUE, QuizBean.QUIZ_TRUE, QuizBean.QUIZ_TRUE, QuizBean.QUIZ_TRUE, QuizBean.QUIZ_TRUE, QuizBean.QUIZ_TRUE,
            QuizBean.QUIZ_TRUE, QuizBean.QUIZ_TRUE, QuizBean.QUIZ_TRUE, QuizBean.QUIZ_TRUE, QuizBean.QUIZ_TRUE, QuizBean.QUIZ_TRUE, QuizBean.QUIZ_TRUE, QuizBean.QUIZ_TRUE,
            QuizBean.QUIZ_TRUE, QuizBean.QUIZ_TRUE, QuizBean.QUIZ_TRUE, QuizBean.QUIZ_TRUE, QuizBean.QUIZ_TRUE, QuizBean.QUIZ_TRUE, QuizBean.QUIZ_TRUE, QuizBean.QUIZ_TRUE,
            QuizBean.QUIZ_TRUE, QuizBean.QUIZ_TRUE, QuizBean.QUIZ_TRUE, QuizBean.QUIZ_TRUE, QuizBean.QUIZ_TRUE, QuizBean.QUIZ_TRUE, QuizBean.QUIZ_TRUE, QuizBean.QUIZ_TRUE,
            QuizBean.QUIZ_TRUE, QuizBean.QUIZ_TRUE, QuizBean.QUIZ_TRUE, QuizBean.QUIZ_TRUE, QuizBean.QUIZ_TRUE, QuizBean.QUIZ_TRUE, QuizBean.QUIZ_TRUE, QuizBean.QUIZ_TRUE,
            QuizBean.QUIZ_TRUE, QuizBean.QUIZ_TRUE, QuizBean.QUIZ_TRUE, QuizBean.QUIZ_TRUE, QuizBean.QUIZ_TRUE, QuizBean.QUIZ_TRUE, QuizBean.QUIZ_TRUE, QuizBean.QUIZ_TRUE,
            QuizBean.QUIZ_TRUE, QuizBean.QUIZ_TRUE, QuizBean.QUIZ_TRUE, QuizBean.QUIZ_TRUE, QuizBean.QUIZ_TRUE
    };

    private static final int[] QUIZ_CHOICE_ANSWERS = {
            QuizBean.QUIZ_ANSWER_B, QuizBean.QUIZ_ANSWER_B, QuizBean.QUIZ_ANSWER_B,
            QuizBean.QUIZ_ANSWER_A, QuizBean.QUIZ_ANSWER_B, QuizBean.QUIZ_ANSWER_A,
            QuizBean.QUIZ_ANSWER_A, QuizBean.QUIZ_ANSWER_A, QuizBean.QUIZ_ANSWER_A
    };

    private static final String[][] QUIZ_CHOICE_OPTIONS = {
            {"MediaPlayer", "ObjectAnimator"},
            {"SoundPool", "MediaPlayer"},
            {"WRAP_CONTENT", "MATCH_PARENT"},
            {"layout gravity", "gravity"},
            {"padding", "margin"},
            {"alpha", "background color"},
            {"ime", "numberDecimal"},
            {"onResume", "onStop"},
            {"singleLine", "lines=3"}
    };

    public static ArrayList<QuizBean> a() {
        if (a == null) {
            a = new ArrayList<>();
        } else if (!a.isEmpty()) {
            return a;
        }
        Context context = SketchApplication.getContext();
        String[] questions = context.getResources().getStringArray(R.array.quiz_questions);
        String[] choiceQuestions = context.getResources().getStringArray(R.array.quiz_choice_questions);

        for (int i = 0; i < questions.length && i < QUIZ_OX_ANSWERS.length; i++) {
            a.add(new QuizBean(questions[i], QUIZ_OX_ANSWERS[i]));
        }
        for (int i = 0; i < choiceQuestions.length
                && i < QUIZ_CHOICE_ANSWERS.length
                && i < QUIZ_CHOICE_OPTIONS.length; i++) {
            String[] options = QUIZ_CHOICE_OPTIONS[i];
            a.add(new QuizBean(choiceQuestions[i], QUIZ_CHOICE_ANSWERS[i], options[0], options[1]));
        }
        return a;
    }
}
