package pe.greenminds.ecomind.gamification.interfaces.rest.resources;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;

public record UserProgressResource(
        Long userId,
        long totalEcopoints,
        int currentStreak,
        int longestStreak,
        LocalDate lastActivityDate,
        LocalDate lastProtectedDate,
        @JsonInclude(JsonInclude.Include.ALWAYS)
        @Schema(nullable = true, description = "Null while a missed streak day is awaiting resolution")
                NextWeeklyBonusResource nextWeeklyBonus) {

    @Schema(description = "Next automatic weekly streak award, based on the recorded streak")
    public record NextWeeklyBonusResource(
            @Schema(description = "Streak milestone for the next bonus", example = "7")
                    long requiredStreakDays,
            @Schema(description = "Additional active days required", example = "2")
                    int activityDaysRemaining,
            @Schema(description = "EcoPoints awarded at the milestone", example = "7")
                    long ecopoints) {}
}
