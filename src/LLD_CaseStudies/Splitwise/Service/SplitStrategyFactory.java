package LLD_CaseStudies.Splitwise.Service;

import LLD_CaseStudies.Splitwise.Enums.SplitType;

import java.util.EnumMap;
import java.util.Map;

public class SplitStrategyFactory {
    private final Map<SplitType, SplitStrategy> strategies = new EnumMap<>(SplitType.class);

    public SplitStrategyFactory() {
        strategies.put(SplitType.EQUAL, new EqualSplitStrategy());
        strategies.put(SplitType.EXACT, new ExactSplitStrategy());
        strategies.put(SplitType.PERCENTAGE, new PercentageSplitStrategy());
    }

    public SplitStrategy get(SplitType type) { return strategies.get(type); }
}
