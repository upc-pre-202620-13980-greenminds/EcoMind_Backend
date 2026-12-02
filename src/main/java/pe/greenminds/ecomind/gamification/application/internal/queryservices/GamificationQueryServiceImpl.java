package pe.greenminds.ecomind.gamification.application.internal.queryservices;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import pe.greenminds.ecomind.gamification.application.queryservices.GamificationQueryService;
import pe.greenminds.ecomind.gamification.domain.model.aggregates.RewardTransaction;
import pe.greenminds.ecomind.gamification.domain.model.aggregates.UserProgress;
import pe.greenminds.ecomind.gamification.domain.model.valueobjects.UserId;
import pe.greenminds.ecomind.gamification.domain.repositories.RewardTransactionRepository;
import pe.greenminds.ecomind.gamification.domain.repositories.UserProgressRepository;

import pe.greenminds.ecomind.gamification.domain.repositories.StreakProtectionRequestRepository;
import pe.greenminds.ecomind.gamification.domain.services.StreakService.NextWeeklyBonus;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

@Service
@Transactional(readOnly = true)
public class GamificationQueryServiceImpl implements GamificationQueryService {
    private final UserProgressRepository progressRepository;
    private final RewardTransactionRepository rewardRepository;
    private final StreakProtectionRequestRepository protection;
    private final ZoneId activityZone;

    public GamificationQueryServiceImpl(
            UserProgressRepository progressRepository,
            RewardTransactionRepository rewardRepository,
            StreakProtectionRequestRepository protection,
            @Value("${gamification.activity-zone:America/Lima}") String activityZone) {
        this.progressRepository = progressRepository;
        this.rewardRepository = rewardRepository;
        this.protection = protection;
        this.activityZone = ZoneId.of(activityZone);
    }

    @Override
    public UserProgress getUserProgress(UserId userId) {
        return progressRepository.findByUserId(userId).orElseGet(() -> UserProgress.empty(userId));
    }

    @Override
    public Optional<NextWeeklyBonus> nextWeeklyBonus(UserProgress progress) {
        var today = LocalDate.now(activityZone);
        var lastCoveredDay = progress.getLastContinuityDate();
        if (progress.getCurrentStreak() > 0
                && (lastCoveredDay == null || lastCoveredDay.isBefore(today.minusDays(1)))) {
            return Optional.empty();
        }
        if (protection.hasPendingBefore(progress.getUserId(), today)) {
            return Optional.empty();
        }
        return Optional.of(progress.getNextWeeklyBonus());
    }

    @Override
    public List<RewardTransaction> getRecentRewards(UserId userId) {
        return rewardRepository.findRecentByUser(userId);
    }
}
