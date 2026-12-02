package pe.greenminds.ecomind.gamification.domain.services;

import pe.greenminds.ecomind.gamification.domain.model.valueobjects.Streak;

import java.time.LocalDate;

public class StreakService {
    private static final int WEEKLY_MILESTONE_DAYS = 7;

    public long weeklyBonus(long streakDays) {
        if (streakDays <= 0 || streakDays % WEEKLY_MILESTONE_DAYS != 0) return 0;
        return Math.multiplyExact(streakDays, Math.min(streakDays / WEEKLY_MILESTONE_DAYS, 3));
    }

    public NextWeeklyBonus nextWeeklyBonus(int currentStreak) {
        if (currentStreak < 0) throw new IllegalArgumentException("Streak must be non-negative");
        int activityDaysRemaining = WEEKLY_MILESTONE_DAYS - currentStreak % WEEKLY_MILESTONE_DAYS;
        long requiredStreakDays = (long) currentStreak + activityDaysRemaining;
        return new NextWeeklyBonus(
                requiredStreakDays, activityDaysRemaining, weeklyBonus(requiredStreakDays));
    }

    public record NextWeeklyBonus(long requiredStreakDays, int activityDaysRemaining, long ecopoints) {}

    public Streak registerDailyActivity(Streak streak, LocalDate date) {
        return streak.recordDailyActivity(date);
    }

    public Streak confirmProtection(Streak streak, LocalDate date) {
        return streak.protect(date);
    }

    public Streak confirmUnavailable(Streak streak, LocalDate date) {
        return streak.resetForMissedDay(date);
    }
}
