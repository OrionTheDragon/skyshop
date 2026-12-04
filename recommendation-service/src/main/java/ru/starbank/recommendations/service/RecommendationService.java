package ru.starbank.recommendations.service;

import org.springframework.stereotype.Service;
import ru.starbank.recommendations.dto.RecommendationDto;
import ru.starbank.recommendations.rule.RecommendationRuleSet;

import java.util.List;
import java.util.UUID;

@Service
public class RecommendationService {
    private final List<RecommendationRuleSet> ruleSets;

    public RecommendationService(List<RecommendationRuleSet> ruleSets) {
        this.ruleSets = List.copyOf(ruleSets);
    }

    public List<RecommendationDto> getRecommendations(UUID userId) {
        return ruleSets.stream()
                .flatMap(ruleSet -> ruleSet.check(userId).stream())
                .toList();
    }
}
