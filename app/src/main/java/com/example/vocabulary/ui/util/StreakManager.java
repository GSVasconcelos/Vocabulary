package com.example.vocabulary.ui.util;

import android.content.Context;
import android.content.SharedPreferences;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

/**
 * Gerencia a ofensiva diária (Daily Streak) estilo Duolingo.
 * Meta diária: 30 palavras corretas somadas dentre quaisquer listas.
 * Perder 1 dia sem atingir a meta zera a contagem da ofensiva.
 */
public class StreakManager {

    public static final int DAILY_GOAL = 30;

    private static final String PREFS_NAME = "vocabulary_streak_prefs";
    private static final String KEY_STREAK_DAYS = "streak_days";
    private static final String KEY_TODAY_DATE = "today_date";
    private static final String KEY_TODAY_CORRECT = "today_correct";
    private static final String KEY_LAST_COMPLETED_DATE = "last_completed_date";

    public static class StreakStatus {
        public final int streakDays;
        public final int todayCorrect;
        public final int dailyGoal;
        public final boolean completedToday;
        public final boolean goalJustCompleted;

        public StreakStatus(int streakDays, int todayCorrect, int dailyGoal, boolean completedToday, boolean goalJustCompleted) {
            this.streakDays = streakDays;
            this.todayCorrect = todayCorrect;
            this.dailyGoal = dailyGoal;
            this.completedToday = completedToday;
            this.goalJustCompleted = goalJustCompleted;
        }
    }

    public static synchronized StreakStatus getStatus(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String today = getDateKey(0);
        String yesterday = getDateKey(-1);

        boolean changed = syncRollover(prefs, today, yesterday);
        if (changed) {
            // já persistido dentro de syncRollover
        }

        int streakDays = prefs.getInt(KEY_STREAK_DAYS, 0);
        int todayCorrect = prefs.getInt(KEY_TODAY_CORRECT, 0);
        String lastCompleted = prefs.getString(KEY_LAST_COMPLETED_DATE, "");
        boolean completedToday = today.equals(lastCompleted);

        return new StreakStatus(streakDays, todayCorrect, DAILY_GOAL, completedToday, false);
    }

    public static synchronized StreakStatus recordCorrectWord(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String today = getDateKey(0);
        String yesterday = getDateKey(-1);

        syncRollover(prefs, today, yesterday);

        int streakDays = prefs.getInt(KEY_STREAK_DAYS, 0);
        int todayCorrect = prefs.getInt(KEY_TODAY_CORRECT, 0) + 1;
        String lastCompleted = prefs.getString(KEY_LAST_COMPLETED_DATE, "");

        boolean goalJustCompleted = false;
        if (todayCorrect >= DAILY_GOAL && !today.equals(lastCompleted)) {
            if (yesterday.equals(lastCompleted)) {
                streakDays = streakDays + 1;
            } else {
                streakDays = 1;
            }
            lastCompleted = today;
            goalJustCompleted = true;
        }

        prefs.edit()
                .putString(KEY_TODAY_DATE, today)
                .putInt(KEY_TODAY_CORRECT, todayCorrect)
                .putInt(KEY_STREAK_DAYS, streakDays)
                .putString(KEY_LAST_COMPLETED_DATE, lastCompleted)
                .apply();

        boolean completedToday = today.equals(lastCompleted);
        return new StreakStatus(streakDays, todayCorrect, DAILY_GOAL, completedToday, goalJustCompleted);
    }

    private static boolean syncRollover(SharedPreferences prefs, String today, String yesterday) {
        String savedToday = prefs.getString(KEY_TODAY_DATE, "");
        int streakDays = prefs.getInt(KEY_STREAK_DAYS, 0);
        int todayCorrect = prefs.getInt(KEY_TODAY_CORRECT, 0);
        String lastCompleted = prefs.getString(KEY_LAST_COMPLETED_DATE, "");

        boolean changed = false;
        SharedPreferences.Editor editor = prefs.edit();

        if (!today.equals(savedToday)) {
            editor.putString(KEY_TODAY_DATE, today);
            editor.putInt(KEY_TODAY_CORRECT, 0);
            todayCorrect = 0;
            changed = true;
        }

        // Se o usuário já tinha ofensiva (> 0) mas não completou nem hoje nem ontem, perdeu o streak
        if (streakDays > 0 && !today.equals(lastCompleted) && !yesterday.equals(lastCompleted)) {
            editor.putInt(KEY_STREAK_DAYS, 0);
            changed = true;
        }

        if (changed) {
            editor.apply();
        }
        return changed;
    }

    private static String getDateKey(int dayOffset) {
        Calendar calendar = Calendar.getInstance();
        if (dayOffset != 0) {
            calendar.add(Calendar.DAY_OF_YEAR, dayOffset);
        }
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        return sdf.format(calendar.getTime());
    }
}
