package pe.greenminds.ecomind.gamification.interfaces.rest.transform;

import pe.greenminds.ecomind.gamification.domain.model.aggregates.UserProgress;
import pe.greenminds.ecomind.gamification.domain.services.StreakService.NextWeeklyBonus;
import pe.greenminds.ecomind.gamification.interfaces.rest.resources.UserProgressResource;
import pe.greenminds.ecomind.gamification.interfaces.rest.resources.UserProgressResource.NextWeeklyBonusResource;

import java.util.Optional;

public final class UserProgressResourceFromEntityAssembler {
    private UserProgressResourceFromEntityAssembler() {}

    public static UserProgressResource toResourceFromEntity(
            UserProgress entity, Optional<NextWeeklyBonus> nextBonus) {
        return new UserProgressResource(
                entity.getUserId().value(),
                entity.getTotalEcopoints(),
                entity.getCurrentStreak(),
                entity.getLongestStreak(),
                entity.getLastActivityDate(),
                entity.getLastProtectedDate(),
                nextBonus.map(bonus -> new NextWeeklyBonusResource(
                                bonus.requiredStreakDays(), bonus.activityDaysRemaining(), bonus.ecopoints()))
                        .orElse(null));
    }
}
