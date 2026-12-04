package ru.starbank.recommendations.rule;

import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import ru.starbank.recommendations.dto.RecommendationDto;
import ru.starbank.recommendations.repository.RecommendationsRepository;

import java.util.Optional;
import java.util.UUID;

import static ru.starbank.recommendations.model.ProductType.DEBIT;
import static ru.starbank.recommendations.model.ProductType.INVEST;
import static ru.starbank.recommendations.model.ProductType.SAVING;

@Component
@Order(1)
public class Invest500RuleSet implements RecommendationRuleSet {
    private static final long SAVING_DEPOSIT_THRESHOLD = 1_000;
    private static final RecommendationDto RECOMMENDATION = new RecommendationDto(
            "Invest 500", UUID.fromString("147f6a0f-3b91-413b-ab99-87f081d60d5a"), """
            Откройте свой путь к успеху с индивидуальным инвестиционным счетом (ИИС) от нашего банка!
            Воспользуйтесь налоговыми льготами и начните инвестировать с умом. Пополните счет до конца года \
            и получите выгоду в виде вычета на взнос в следующем налоговом периоде.
            Не упустите возможность разнообразить свой портфель, снизить риски и следить за актуальными \
            рыночными тенденциями.
            Откройте ИИС сегодня и станьте ближе к финансовой независимости!
            """.strip());

    private final RecommendationsRepository repository;

    public Invest500RuleSet(RecommendationsRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<RecommendationDto> check(UUID userId) {
        if (repository.hasProduct(userId, DEBIT)
                && !repository.hasProduct(userId, INVEST)
                && repository.sumDeposits(userId, SAVING) > SAVING_DEPOSIT_THRESHOLD) {
            return Optional.of(RECOMMENDATION);
        }
        return Optional.empty();
    }
}
