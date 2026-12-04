package ru.starbank.recommendations.configuration;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

import javax.sql.DataSource;

@Configuration(proxyBeanMethods = false)
public class RecommendationsDataSourceConfiguration {
    @Bean("recommendationsDataSource")
    public HikariDataSource recommendationsDataSource(
            @Value("${application.recommendations-db.url}") String recommendationsUrl) {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(recommendationsUrl);
        config.setDriverClassName("org.h2.Driver");
        config.setReadOnly(true);
        return new HikariDataSource(config);
    }

    @Bean("recommendationsJdbcTemplate")
    public JdbcTemplate recommendationsJdbcTemplate(
            @Qualifier("recommendationsDataSource") DataSource dataSource) {
        return new JdbcTemplate(dataSource);
    }
}
