package ru.starbank.recommendations;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "application.recommendations-db.url=" + RecommendationApiTest.TEST_DATABASE_URL)
@AutoConfigureMockMvc
class RecommendationApiTest {
    static final String TEST_DATABASE_URL = "jdbc:h2:mem:recommendation-api-test;DB_CLOSE_DELAY=-1";
    private static final UUID USER = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID OTHER_USER = UUID.fromString("00000000-0000-0000-0000-000000000002");
    private static final String INVEST_500_ID = "147f6a0f-3b91-413b-ab99-87f081d60d5a";
    private static final String TOP_SAVING_ID = "59efc529-2fff-41af-baff-90ccd7402925";
    private static final String SIMPLE_CREDIT_ID = "ab138afb-f3ba-4a93-b74f-0fcee86d447f";
    private static final JdbcTemplate FIXTURES = new JdbcTemplate(new DriverManagerDataSource(TEST_DATABASE_URL));

    @Autowired
    private MockMvc mvc;

    @BeforeAll
    static void createSchema() {
        FIXTURES.execute("CREATE TABLE users (id UUID PRIMARY KEY)");
        FIXTURES.execute("CREATE TABLE products (id UUID PRIMARY KEY, type VARCHAR(20) NOT NULL)");
        FIXTURES.execute("""
                CREATE TABLE transactions (
                    id UUID PRIMARY KEY,
                    user_id UUID NOT NULL REFERENCES users (id),
                    product_id UUID NOT NULL REFERENCES products (id),
                    type VARCHAR(20) NOT NULL,
                    amount INTEGER NOT NULL
                )
                """);
        FIXTURES.update("INSERT INTO users (id) VALUES (?), (?)", USER, OTHER_USER);
    }

    @BeforeEach
    void clearTransactionsAndProducts() {
        FIXTURES.update("DELETE FROM transactions");
        FIXTURES.update("DELETE FROM products");
    }

    @Test
    void unknownUserReceivesEmptyList() throws Exception {
        UUID unknownUser = UUID.fromString("00000000-0000-0000-0000-000000000003");
        transaction(USER, product("DEBIT"), "DEPOSIT", 130_000);

        mvc.perform(get("/recommendation/{user_id}", unknownUser))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        {"user_id": "00000000-0000-0000-0000-000000000003", "recommendations": []}
                        """, true));
    }

    @Test
    void malformedUuidIsRejected() throws Exception {
        mvc.perform(get("/recommendation/{user_id}", "not-a-uuid"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void combinesMatchingRulesAcrossProductsForTheRequestedUser() throws Exception {
        UUID firstDebit = product("DEBIT");
        UUID secondDebit = product("DEBIT");
        transaction(USER, firstDebit, "DEPOSIT", 90_000);
        transaction(USER, secondDebit, "DEPOSIT", 80_000);
        transaction(USER, firstDebit, "WITHDRAW", 55_000);
        transaction(USER, secondDebit, "WITHDRAW", 60_000);
        transaction(USER, product("SAVING"), "DEPOSIT", 1_500);
        transaction(OTHER_USER, product("CREDIT"), "DEPOSIT", 50);
        transaction(OTHER_USER, product("INVEST"), "WITHDRAW", 50);

        mvc.perform(get("/recommendation/{user_id}", USER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user_id").value(USER.toString()))
                .andExpect(jsonPath("$.recommendations[*].id")
                        .value(contains(INVEST_500_ID, TOP_SAVING_ID, SIMPLE_CREDIT_ID)))
                .andExpect(jsonPath("$.recommendations[*].name")
                        .value(contains("Invest 500", "Top Saving", "Простой кредит")))
                .andExpect(jsonPath("$.recommendations[0].text").isNotEmpty())
                .andExpect(jsonPath("$.recommendations[1].text").isNotEmpty())
                .andExpect(jsonPath("$.recommendations[2].text").isNotEmpty());
    }

    @Test
    void investRequiresSavingDepositsStrictlyAboveThresholdAndNoInvestActivity() throws Exception {
        UUID saving = product("SAVING");
        transaction(USER, product("DEBIT"), "WITHDRAW", 1);
        transaction(USER, saving, "DEPOSIT", 1_000);
        transaction(USER, saving, "WITHDRAW", 5_000);
        expectRecommendations();

        transaction(USER, saving, "DEPOSIT", 1);
        expectRecommendations(INVEST_500_ID);

        transaction(USER, product("INVEST"), "WITHDRAW", 1);
        expectRecommendations();
    }

    @Test
    void topSavingIncludesTheDebitDepositThreshold() throws Exception {
        UUID debit = product("DEBIT");
        transaction(USER, debit, "DEPOSIT", 49_999);
        expectRecommendations();

        transaction(USER, debit, "DEPOSIT", 1);
        expectRecommendations(TOP_SAVING_ID);
    }

    @Test
    void topSavingIncludesTheSavingDepositThresholdWhenDebitCashFlowIsPositive() throws Exception {
        UUID debit = product("DEBIT");
        UUID saving = product("SAVING");
        transaction(USER, debit, "DEPOSIT", 10_000);
        transaction(USER, saving, "DEPOSIT", 49_999);
        expectRecommendations(INVEST_500_ID);

        transaction(USER, saving, "DEPOSIT", 1);
        expectRecommendations(INVEST_500_ID, TOP_SAVING_ID);

        transaction(USER, debit, "WITHDRAW", 10_000);
        expectRecommendations(INVEST_500_ID);
    }

    @Test
    void simpleCreditRequiresStrictWithdrawalThresholdPositiveDebitCashFlowAndNoCreditActivity()
            throws Exception {
        UUID debit = product("DEBIT");
        transaction(USER, debit, "DEPOSIT", 120_000);
        transaction(USER, debit, "WITHDRAW", 100_000);
        expectRecommendations(TOP_SAVING_ID);

        transaction(USER, debit, "WITHDRAW", 1);
        expectRecommendations(TOP_SAVING_ID, SIMPLE_CREDIT_ID);

        transaction(USER, debit, "WITHDRAW", 19_999);
        expectRecommendations();

        transaction(USER, debit, "DEPOSIT", 1);
        transaction(USER, product("CREDIT"), "WITHDRAW", 1);
        expectRecommendations(TOP_SAVING_ID);
    }

    private void expectRecommendations(String... ids) throws Exception {
        mvc.perform(get("/recommendation/{user_id}", USER))
                .andExpect(status().isOk())
                .andExpect(ids.length == 0
                        ? jsonPath("$.recommendations").isEmpty()
                        : jsonPath("$.recommendations[*].id").value(contains(ids)));
    }

    private static UUID product(String type) {
        UUID id = UUID.randomUUID();
        FIXTURES.update("INSERT INTO products (id, type) VALUES (?, ?)", id, type);
        return id;
    }

    private static void transaction(UUID userId, UUID productId, String type, int amount) {
        FIXTURES.update("""
                INSERT INTO transactions (id, user_id, product_id, type, amount)
                VALUES (?, ?, ?, ?, ?)
                """, UUID.randomUUID(), userId, productId, type, amount);
    }
}
