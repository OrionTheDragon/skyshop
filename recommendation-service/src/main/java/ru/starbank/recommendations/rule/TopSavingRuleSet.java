package ru.starbank.recommendations.rule;

import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import ru.starbank.recommendations.dto.RecommendationDto;
import ru.starbank.recommendations.repository.RecommendationsRepository;

import java.util.Optional;
import java.util.UUID;

import static ru.starbank.recommendations.model.ProductType.DEBIT;
import static ru.starbank.recommendations.model.ProductType.SAVING;

@Component
@Order(2)
public class TopSavingRuleSet implements RecommendationRuleSet {
    private static final long DEPOSIT_THRESHOLD = 50_000;
    private static final RecommendationDto RECOMMENDATION = new RecommendationDto(
            "Top Saving", UUID.fromString("59efc529-2fff-41af-baff-90ccd7402925"), """
            Откройте свою собственную «Копилку» с нашим банком! «Копилка» — это уникальный банковский \
            инструмент, который поможет вам легко и удобно накапливать деньги на важные цели. Больше никаких \
            забытых чеков и потерянных квитанций — всё под контролем!
            Преимущества «Копилки»:
            Накопление средств на конкретные цели. Установите лимит и срок накопления, и банк будет \
            автоматически переводить определенную сумму на ваш счет.
            Прозрачность и контроль. Отслеживайте свои доходы и расходы, контролируйте процесс накопления \
            и корректируйте стратегию при необходимости.
            Безопасность и надежность. Ваши средства находятся под защитой банка, а доступ к ним возможен \
            только через мобильное приложение или интернет-банкинг.
            Начните использовать «Копилку» уже сегодня и станьте ближе к своим финансовым целям!
            """.strip());

    private final RecommendationsRepository repository;

    public TopSavingRuleSet(RecommendationsRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<RecommendationDto> check(UUID userId) {
        if (!repository.hasProduct(userId, DEBIT)) {
            return Optional.empty();
        }

        long debitDeposits = repository.sumDeposits(userId, DEBIT);
        if ((debitDeposits >= DEPOSIT_THRESHOLD || repository.sumDeposits(userId, SAVING) >= DEPOSIT_THRESHOLD)
                && debitDeposits > repository.sumWithdrawals(userId, DEBIT)) {
            return Optional.of(RECOMMENDATION);
        }
        return Optional.empty();
    }
}
