package pe.greenminds.ecomind.gamification.interfaces.rest;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import pe.greenminds.ecomind.gamification.application.commandservices.RewardCommandService;
import pe.greenminds.ecomind.gamification.domain.model.commands.GrantQuestRewardCommand;
import pe.greenminds.ecomind.gamification.domain.model.valueobjects.Reward;
import pe.greenminds.ecomind.gamification.domain.model.valueobjects.UserId;
import pe.greenminds.ecomind.iam.application.outboundservices.TokenService;
import pe.greenminds.ecomind.iam.domain.model.valueobjects.AccountId;
import pe.greenminds.ecomind.iam.domain.model.valueobjects.AuthenticatedUser;
import pe.greenminds.ecomind.iam.domain.model.valueobjects.EmailAddress;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;

@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class GamificationControllerTests {
    @Autowired private MockMvc mockMvc;
    @Autowired private TokenService tokens;
    @Autowired private RewardCommandService rewards;

    @Test
    void progressRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/api/v1/gamification/me/progress"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void rewardsAndProgressAreScopedToTheJwtSubject() throws Exception {
        long rewardedUser = 901L;
        long otherUser = 902L;
        rewards.handle(
                new GrantQuestRewardCommand(
                        UUID.randomUUID(),
                        new UserId(rewardedUser),
                        Instant.now(),
                        LocalDate.of(2026, 10, 5),
                        true,
                        new Reward(20, 0)));

        mockMvc.perform(
                        get("/api/v1/gamification/me/progress")
                                .header(HttpHeaders.AUTHORIZATION, bearer(otherUser)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(otherUser))
                .andExpect(jsonPath("$.totalEcopoints").value(0));
        mockMvc.perform(
                        get("/api/v1/gamification/me/rewards")
                                .header(HttpHeaders.AUTHORIZATION, bearer(otherUser)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
        mockMvc.perform(
                        get("/api/v1/gamification/me/progress")
                                .header(HttpHeaders.AUTHORIZATION, bearer(rewardedUser)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalEcopoints").value(20));
        mockMvc.perform(
                        get("/api/v1/gamification/me/rewards")
                                .header(HttpHeaders.AUTHORIZATION, bearer(rewardedUser)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].beneficiaryId").value(rewardedUser));
    }

    @Test
    void previewsTheNextStreakBonusAndAdvancesAfterItIsGranted() throws Exception {
        long accountId = 903L;
        var zone = ZoneId.of("America/Lima");
        var dayOne = LocalDate.now(zone).minusDays(6);
        var firstActivity = dayOne.atStartOfDay(zone).toInstant();

        mockMvc.perform(
                        get("/api/v1/gamification/me/progress")
                                .header(HttpHeaders.AUTHORIZATION, bearer(accountId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nextWeeklyBonus.requiredStreakDays").value(7))
                .andExpect(jsonPath("$.nextWeeklyBonus.activityDaysRemaining").value(7))
                .andExpect(jsonPath("$.nextWeeklyBonus.ecopoints").value(7));

        for (int day = 0; day < 6; day++) {
            grantStreakDay(accountId, dayOne.plusDays(day), firstActivity.plusSeconds(day * 86400));
        }

        mockMvc.perform(
                        get("/api/v1/gamification/me/progress")
                                .header(HttpHeaders.AUTHORIZATION, bearer(accountId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentStreak").value(6))
                .andExpect(jsonPath("$.totalEcopoints").value(18))
                .andExpect(jsonPath("$.nextWeeklyBonus.requiredStreakDays").value(7))
                .andExpect(jsonPath("$.nextWeeklyBonus.activityDaysRemaining").value(1))
                .andExpect(jsonPath("$.nextWeeklyBonus.ecopoints").value(7));

        grantStreakDay(accountId, dayOne.plusDays(6), firstActivity.plusSeconds(6 * 86400));

        mockMvc.perform(
                        get("/api/v1/gamification/me/progress")
                                .header(HttpHeaders.AUTHORIZATION, bearer(accountId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentStreak").value(7))
                .andExpect(jsonPath("$.totalEcopoints").value(28))
                .andExpect(jsonPath("$.nextWeeklyBonus.requiredStreakDays").value(14))
                .andExpect(jsonPath("$.nextWeeklyBonus.activityDaysRemaining").value(7))
                .andExpect(jsonPath("$.nextWeeklyBonus.ecopoints").value(28));
        mockMvc.perform(
                        get("/api/v1/gamification/me/rewards")
                                .header(HttpHeaders.AUTHORIZATION, bearer(accountId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.sourceType == 'STREAK_BONUS')].ecopoints",
                        org.hamcrest.Matchers.contains(7)));
    }

    @Test
    void doesNotPredictBonusBeforeAMissedDayIsResolved() throws Exception {
        long accountId = 904L;
        var zone = ZoneId.of("America/Lima");
        var priorDay = LocalDate.now(zone).minusDays(2);
        grantStreakDay(accountId, priorDay, priorDay.atStartOfDay(zone).toInstant());

        mockMvc.perform(
                        get("/api/v1/gamification/me/progress")
                                .header(HttpHeaders.AUTHORIZATION, bearer(accountId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentStreak").value(1))
                .andExpect(jsonPath("$.nextWeeklyBonus").hasJsonPath())
                .andExpect(jsonPath("$.nextWeeklyBonus").value(org.hamcrest.Matchers.nullValue()));
    }

    private void grantStreakDay(long accountId, LocalDate date, Instant occurredAt) {
        rewards.handle(
                new GrantQuestRewardCommand(
                        UUID.randomUUID(),
                        new UserId(accountId),
                        occurredAt,
                        date,
                        true,
                        new Reward(3, 0)));
    }

    private String bearer(long accountId) {
        var user =
                new AuthenticatedUser(
                        new AccountId(accountId), new EmailAddress(accountId + "@example.com"));
        return "Bearer " + tokens.issueAccessToken(user).value();
    }
}
