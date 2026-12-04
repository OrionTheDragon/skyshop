package ru.starbank.recommendations.repository;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import ru.starbank.recommendations.model.ProductType;

import java.util.UUID;

@Repository
public class RecommendationsRepository {
    private final JdbcTemplate jdbcTemplate;

    public RecommendationsRepository(@Qualifier("recommendationsJdbcTemplate") JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public boolean hasProduct(UUID userId, ProductType productType) {
        return jdbcTemplate.queryForObject("""
                SELECT EXISTS (
                    SELECT 1
                    FROM transactions t
                    JOIN products p ON p.id = t.product_id
                    WHERE t.user_id = ? AND p.type = ?
                )
                """, Boolean.class, userId, productType.name());
    }

    public long sumDeposits(UUID userId, ProductType productType) {
        return sumTransactions(userId, productType, "DEPOSIT");
    }

    public long sumWithdrawals(UUID userId, ProductType productType) {
        return sumTransactions(userId, productType, "WITHDRAW");
    }

    private long sumTransactions(UUID userId, ProductType productType, String transactionType) {
        return jdbcTemplate.queryForObject("""
                SELECT COALESCE(SUM(t.amount), 0)
                FROM transactions t
                JOIN products p ON p.id = t.product_id
                WHERE t.user_id = ? AND p.type = ? AND t.type = ?
                """, Long.class, userId, productType.name(), transactionType);
    }
}
