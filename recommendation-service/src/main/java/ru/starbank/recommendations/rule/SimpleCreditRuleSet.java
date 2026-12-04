package ru.starbank.recommendations.rule;

import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import ru.starbank.recommendations.dto.RecommendationDto;
import ru.starbank.recommendations.repository.RecommendationsRepository;

import java.util.Optional;
import java.util.UUID;

import static ru.starbank.recommendations.model.ProductType.CREDIT;
import static ru.starbank.recommendations.model.ProductType.DEBIT;

@Component
@Order(3)
public class SimpleCreditRuleSet implements RecommendationRuleSet {
    private static final long DEBIT_WITHDRAWAL_THRESHOLD = 100_000;
    private static final RecommendationDto RECOMMENDATION = new RecommendationDto(
            "Простой кредит", UUID.fromString("ab138afb-f3ba-4a93-b74f-0fcee86d447f"), """
            Откройте мир выгодных кредитов с нами!
            Ищете способ быстро и без лишних хлопот получить нужную сумму? Тогда наш выгодный кредит — \
            именно то, что вам нужно! Мы предлагаем низкие процентные ставки, гибкие условия \
            и индивидуальный подход к каждому клиенту.
            Почему выбирают нас:
            Быстрое рассмотрение заявки. Мы ценим ваше время, поэтому процесс рассмотрения заявки \
            занимает всего несколько часов.
            Удобное оформление. Подать заявку на кредит можно онлайн на нашем сайте или в мобильном \
            приложении.
            Широкий выбор кредитных продуктов. Мы предлагаем кредиты на различные цели: покупку \
            недвижимости, автомобиля, образование, лечение и многое другое.
            Не упустите возможность воспользоваться выгодными условиями кредитования от нашей компании!
            """.strip());

    private final RecommendationsRepository repository;

    public SimpleCreditRuleSet(RecommendationsRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<RecommendationDto> check(UUID userId) {
        if (repository.hasProduct(userId, CREDIT)) {
            return Optional.empty();
        }

        long debitWithdrawals = repository.sumWithdrawals(userId, DEBIT);
        if (debitWithdrawals > DEBIT_WITHDRAWAL_THRESHOLD
                && repository.sumDeposits(userId, DEBIT) > debitWithdrawals) {
            return Optional.of(RECOMMENDATION);
        }
        return Optional.empty();
    }
}
