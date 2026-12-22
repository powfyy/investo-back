package com.github.powfyy.investo.rebalancing.internal.service;

import com.github.powfyy.investo.rebalancing.api.SearchLimitExceededException;
import com.github.powfyy.investo.rebalancing.internal.enumeration.SearchModeType;
import com.github.powfyy.investo.rebalancing.api.dto.AssetDto;
import com.github.powfyy.investo.rebalancing.api.dto.BudgetDto;
import com.github.powfyy.investo.rebalancing.api.dto.RebalancingProblemDto;
import com.github.powfyy.investo.rebalancing.api.dto.TradeDto;
import com.github.powfyy.investo.rebalancing.api.dto.InstrumentTargetDto;
import com.github.powfyy.investo.rebalancing.api.dto.PositionTargetDto;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static com.github.powfyy.investo.rebalancing.internal.enumeration.SearchModeType.*;
import static java.math.BigDecimal.*;
import static org.junit.jupiter.api.Assertions.*;

class PortfolioRebalancingServiceTest {

    private static final ValidatorFactory FACTORY = Validation.buildDefaultValidatorFactory();
    private final PortfolioRebalancingService calculator = new PortfolioRebalancingService(FACTORY.getValidator());
    private final BudgetDto a = new BudgetDto(UUID.randomUUID(), "RUB");
    private final BudgetDto b = new BudgetDto(UUID.randomUUID(), "RUB");
    private final UUID primary = UUID.randomUUID();
    private final UUID secondary = UUID.randomUUID();
    private final UUID stocks = UUID.randomUUID();
    private final UUID bonds = UUID.randomUUID();
    private final BigDecimal half = new BigDecimal("0.5");
    private final List<PositionTargetDto> equal = List.of(position(stocks, half, 1), position(bonds, half, 2));

    private PositionTargetDto position(UUID id, BigDecimal share, long... instruments) {
        return new PositionTargetDto(id, null, share, java.util.Arrays.stream(instruments)
            .mapToObj(instrument -> new InstrumentTargetDto(instrument, null)).toList());
    }

    @AfterAll
    static void close() {
        FACTORY.close();
    }

    private AssetDto asset(BudgetDto budget, long id, int quantity, int price) {
        return new AssetDto(budget, id, id, valueOf(quantity), ONE, valueOf(price), true);
    }

    @Test
    void annealingMatchesExactSearchForCombinationOfLots() {
        var assets = List.of(asset(a, 1, 0, 6), asset(a, 2, 0, 4));
        var targets = List.of(position(stocks, ONE, 1, 2));
        var cash = Map.of(a, TEN);
        var exact = calculator.calculate(new RebalancingProblemDto(
            primary, Map.of(primary, targets), cash, Map.of(), assets, false, EXACT));
        assertEquals(0, exact.deviationAfter().signum());
        assertEquals(2, exact.trades().size());
        var problem = new RebalancingProblemDto(
            primary, Map.of(primary, targets), cash, Map.of(), assets, false, ANNEALING);
        var annealed = calculator.calculate(problem);
        assertEquals(exact.remainingCash(), annealed.remainingCash());
        assertEquals(exact.deviationAfter(), annealed.deviationAfter());
        assertEquals(annealed, calculator.calculate(problem));
        assertEquals(TEN, cash.get(a));
    }

    @ParameterizedTest
    @EnumSource(SearchModeType.class)
    void saleCanFundEarlierPurchaseOnlyWhenAllowed(SearchModeType mode) {
        var assets = List.of(asset(a, 2, 0, 5), asset(a, 1, 10, 1));
        var cash = Map.of(a, ZERO);
        var blocked = calculator.calculate(new RebalancingProblemDto(
            primary, Map.of(primary, equal), cash, Map.of(), assets, false, mode));
        assertTrue(blocked.trades().isEmpty());
        var result = calculator.calculate(new RebalancingProblemDto(
            primary, Map.of(primary, equal), cash, Map.of(), assets, true, mode));
        assertEquals(List.of(new TradeDto(a, 1, 1, TradeDto.Direction.SELL, BigInteger.valueOf(5)),
            new TradeDto(a, 2, 2, TradeDto.Direction.BUY, BigInteger.ONE)), result.trades());
        assertEquals(0, result.deviationAfter().signum());
        assertEquals(cash, result.remainingCash());
    }

    @ParameterizedTest
    @EnumSource(SearchModeType.class)
    void usesGlobalTargetsAndSeparateBudgets(SearchModeType mode) {
        var usd = new BudgetDto(a.accountId(), "USD");
        var assets = List.of(asset(a, 1, 10, 1), asset(b, 2, 0, 1),
            asset(usd, 3, 0, 1));
        var cash = Map.of(a, TEN, b, ZERO, usd, ZERO);
        var targets = List.of(position(stocks, half, 1), position(bonds, half, 2, 3));
        var result = calculator.calculate(new RebalancingProblemDto(
            primary, Map.of(primary, targets), cash, Map.of("USD", TEN), assets, false, mode));
        assertTrue(result.trades().isEmpty());
        assertEquals(cash, result.remainingCash());
        assertEquals(0, new BigDecimal("0.5").compareTo(result.deviationBefore()));
    }

    @ParameterizedTest
    @EnumSource(SearchModeType.class)
    void aggregatesSameInstrumentAndValuesForeignCash(SearchModeType mode) {
        var usd = new BudgetDto(b.accountId(), "USD");
        var assets = List.of(asset(a, 1, 5, 1), asset(b, 1, 5, 1), asset(usd, 2, 0, 1));
        var cash = Map.of(a, ZERO, b, ZERO, usd, ONE);
        var result = calculator.calculate(new RebalancingProblemDto(
            primary, Map.of(primary, equal), cash, Map.of("USD", TEN), assets, false, mode));
        assertEquals(List.of(new TradeDto(usd, 2, 2, TradeDto.Direction.BUY, BigInteger.ONE)), result.trades());
        assertEquals(0, result.deviationAfter().signum());
    }

    @ParameterizedTest
    @EnumSource(SearchModeType.class)
    void sellsOnlyWholeLotsAndKeepsFrozenAssets(SearchModeType mode) {
        var assets = List.of(new AssetDto(a, 1, 3, valueOf(15), TEN, ONE, true),
            new AssetDto(b, 1, 3, TEN, TEN, ONE, false), asset(a, 2, 0, 5));
        var targets = List.of(position(stocks, ZERO, 1), position(bonds, ONE, 2));
        var result = calculator.calculate(new RebalancingProblemDto(
            primary, Map.of(primary, targets), Map.of(a, ZERO), Map.of(), assets, true, mode));
        assertEquals(List.of(new TradeDto(a, 1, 3, TradeDto.Direction.SELL, BigInteger.ONE),
            new TradeDto(a, 2, 2, TradeDto.Direction.BUY, BigInteger.TWO)), result.trades());
        assertTrue(result.deviationAfter().signum() > 0);
    }

    @Test
    void rejectsNegativeBalanceAndDuplicatePositions() {
        var asset = asset(a, 1, 1, 1);
        assertThrows(ConstraintViolationException.class, () -> calculator.calculate(
            new RebalancingProblemDto(
                primary, Map.of(primary, equal), Map.of(a, ONE.negate()), Map.of(), List.of(asset), true, EXACT)));
        assertThrows(IllegalArgumentException.class, () -> calculator.calculate(
            new RebalancingProblemDto(
                primary, Map.of(primary, equal), Map.of(a, ONE), Map.of(), List.of(asset, asset), true, EXACT)));
    }

    @Test
    void exactSearchNeverSilentlyFallsBack() {
        assertThrows(SearchLimitExceededException.class, () -> calculator.calculate(new RebalancingProblemDto(
            primary, Map.of(primary, equal), Map.of(a, valueOf(1_000_000)), Map.of(),
            List.of(asset(a, 1, 0, 1)), false, EXACT)));
    }

    @ParameterizedTest
    @EnumSource(SearchModeType.class)
    void nestedPositionSplitsOnlyExplicitTargetsAndPoolsRemainder(SearchModeType mode) {
        var folder = UUID.randomUUID();
        var finance = new PositionTargetDto(UUID.randomUUID(), folder, half, List.of(
            new InstrumentTargetDto(1, new BigDecimal("0.6")),
            new InstrumentTargetDto(2, null), new InstrumentTargetDto(3, null)));
        var sibling = new PositionTargetDto(UUID.randomUUID(), folder, half, List.of(new InstrumentTargetDto(5, null)));
        var positions = List.of(finance, sibling, position(stocks, half), position(bonds, half, 4),
            new PositionTargetDto(folder, stocks, ONE, List.of()));
        var assets = List.of(asset(a, 1, 1, 1), asset(b, 1, 1, 1), asset(a, 2, 2, 1),
            asset(a, 3, 0, 1), asset(a, 4, 10, 1), asset(a, 5, 5, 1));
        var problem = new RebalancingProblemDto(
            primary, Map.of(primary, positions), Map.of(a, ONE, b, ZERO), Map.of(), assets, false, mode);
        var result = calculator.calculate(problem);
        // 20 × 50% × 100% × 50% × 60% = 3. На двух счетах уже есть 2.
        assertEquals(0, new BigDecimal("0.05").compareTo(result.deviationBefore()));
        assertEquals(0, result.deviationAfter().signum());
        assertEquals(List.of(new TradeDto(a, 1, 1, TradeDto.Direction.BUY, BigInteger.ONE)), result.trades());
    }

    @ParameterizedTest
    @EnumSource(SearchModeType.class)
    void sameHoldingsCanHaveDifferentTargetsInDifferentCategories(SearchModeType mode) {
        var assets = List.of(asset(a, 1, 5, 1), asset(a, 2, 5, 1));
        var unrestricted = List.of(position(stocks, ONE, 1, 2));
        var restricted = List.of(new PositionTargetDto(bonds, null, ONE,
            List.of(new InstrumentTargetDto(1, ZERO), new InstrumentTargetDto(2, null))));
        var cash = Map.of(a, ZERO);
        var first = calculator.calculate(new RebalancingProblemDto(
            primary, Map.of(primary, unrestricted), cash, Map.of(), assets, true, mode));
        var second = calculator.calculate(new RebalancingProblemDto(
            primary, Map.of(primary, restricted), cash, Map.of(), assets, true, mode));
        assertTrue(first.trades().isEmpty());
        assertEquals(0, second.deviationAfter().signum());
        assertEquals(List.of(new TradeDto(a, 1, 1, TradeDto.Direction.SELL, BigInteger.valueOf(5)),
            new TradeDto(a, 2, 2, TradeDto.Direction.BUY, BigInteger.valueOf(5))), second.trades());
    }

    @Test
    void validatesFullAndPartialInstrumentTargets() {
        var first = new InstrumentTargetDto(1, half);
        var second = new InstrumentTargetDto(2, half);
        var free = new InstrumentTargetDto(3, null);
        assertDoesNotThrow(() -> calculateWithTargets(first, second));
        assertDoesNotThrow(() -> calculateWithTargets(first, second, free));
        assertThrows(IllegalArgumentException.class, () -> calculateWithTargets(first));
        assertThrows(IllegalArgumentException.class, () -> calculateWithTargets(first, new InstrumentTargetDto(2, ONE), free));
        assertThrows(IllegalArgumentException.class, () -> calculateWithTargets(first, first));
        assertThrows(ConstraintViolationException.class, () -> calculateWithTargets(new InstrumentTargetDto(1, ONE.negate())));
    }

    private void calculateWithTargets(InstrumentTargetDto... instruments) {
        var position = new PositionTargetDto(stocks, null, ONE, List.of(instruments));
        calculator.calculate(new RebalancingProblemDto(
            primary, Map.of(primary, List.of(position)), Map.of(a, TEN), Map.of(),
            List.of(asset(a, 1, 0, 1)), false, EXACT));
    }

    @Test
    void rejectsInvalidTreesAndRepeatedAssignments() {
        var root = position(stocks, ONE);
        var child = new PositionTargetDto(bonds, stocks, half, List.of());
        var cycle = new PositionTargetDto(bonds, bonds, ONE, List.of());
        var orphan = new PositionTargetDto(bonds, UUID.randomUUID(), ONE, List.of());
        assertThrows(IllegalArgumentException.class, () -> new AllocationTargets(List.of(position(stocks, half))));
        assertThrows(IllegalArgumentException.class, () -> new AllocationTargets(List.of(root, child)));
        assertThrows(IllegalArgumentException.class, () -> new AllocationTargets(List.of(root, cycle)));
        assertThrows(IllegalArgumentException.class, () -> new AllocationTargets(List.of(root, orphan)));
        assertThrows(IllegalArgumentException.class, () -> new AllocationTargets(List.of(root, root)));
        assertThrows(IllegalArgumentException.class, () -> new AllocationTargets(
            List.of(position(stocks, half, 1), position(bonds, half, 1))));
    }

    @ParameterizedTest
    @EnumSource(SearchModeType.class)
    void previewUsesOnePlanEvenWhenOtherCategoriesConflict(SearchModeType mode) {
        var assets = List.of(asset(a, 1, 10, 1), asset(a, 2, 0, 5));
        var cash = Map.of(a, ZERO);
        var baseline = calculator.calculate(new RebalancingProblemDto(primary, Map.of(primary, equal),
            cash, Map.of(), assets, true, mode));
        var opposite = List.of(position(bonds, ZERO, 2), position(stocks, ONE, 1));
        var combined = UUID.randomUUID();
        var categories = Map.of(primary, equal, secondary, opposite, combined, List.of(position(stocks, ONE, 1, 2)));
        var result = calculator.calculate(new RebalancingProblemDto(
            primary, categories, cash, Map.of(), assets, true, mode));
        assertEquals(baseline.trades(), result.trades());
        assertEquals(baseline.remainingCash(), result.remainingCash());
        assertEquals(categories.keySet(), result.categoryImpacts().keySet());
        assertEquals(0, ONE.negate().compareTo(result.categoryImpacts().get(primary).change()));
        var impact = result.categoryImpacts().get(secondary);
        assertEquals(0, impact.deviationBefore().signum());
        assertEquals(0, ONE.compareTo(impact.deviationAfter()));
        assertEquals(0, ONE.compareTo(impact.change()));
        assertEquals(0, result.categoryImpacts().get(combined).change().signum());

        var switched = calculator.calculate(new RebalancingProblemDto(
            secondary, categories, cash, Map.of(), assets, true, mode));
        assertTrue(switched.trades().isEmpty());
        assertEquals(secondary, switched.selectedCategoryId());
        assertTrue(switched.categoryImpacts().values().stream().allMatch(item -> item.change().signum() == 0));
    }

    @ParameterizedTest
    @EnumSource(SearchModeType.class)
    void previewValuesHoldingsAcrossAccountsAndCurrenciesAndReportsIncompleteClassification(SearchModeType mode) {
        var usd = new BudgetDto(b.accountId(), "USD");
        var assets = List.of(asset(a, 1, 5, 1), asset(b, 1, 5, 1), asset(usd, 2, 0, 1));
        var cash = Map.of(a, ZERO, b, ZERO, usd, ONE);
        var incomplete = UUID.randomUUID();
        var category = new PositionTargetDto(stocks, null, ONE,
            List.of(new InstrumentTargetDto(1, half), new InstrumentTargetDto(2, null)));
        var categories = Map.of(primary, equal, secondary, List.of(category), incomplete, List.of(position(stocks, ONE, 1)));
        var result = calculator.calculate(new RebalancingProblemDto(primary, categories, cash, Map.of("USD", TEN),
            assets, false, mode));
        var impact = result.categoryImpacts().get(secondary);
        assertEquals(0, half.compareTo(impact.deviationBefore()));
        assertEquals(0, impact.deviationAfter().signum());
        assertEquals(0, half.negate().compareTo(impact.change()));
        var missing = result.categoryImpacts().get(incomplete);
        assertEquals(List.of(2L), missing.missingInstrumentIds());
        assertNull(missing.change());
    }

    @Test
    void rejectsUnknownSelectionAndInvalidSecondaryTree() {
        var assets = List.of(asset(a, 1, 5, 1));
        assertThrows(IllegalArgumentException.class, () -> calculator.calculate(new RebalancingProblemDto(
            secondary, Map.of(primary, equal), Map.of(a, ONE), Map.of(), assets, false, EXACT)));
        assertThrows(IllegalArgumentException.class, () -> calculator.calculate(new RebalancingProblemDto(
            primary, Map.of(primary, equal, secondary, List.of(position(stocks, half))),
            Map.of(a, ONE), Map.of(), assets, false, EXACT)));
    }
}
