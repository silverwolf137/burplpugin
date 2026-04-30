package com.security.trafficfilter;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class FilterRuleManager {

    private final List<FilterRule> rules = new ArrayList<>();
    private volatile boolean globalEnabled = true;

    public synchronized void addRule(FilterRule rule) {
        rules.add(rule);
    }

    public synchronized void removeRule(int index) {
        if (index >= 0 && index < rules.size()) {
            rules.remove(index);
        }
    }

    public synchronized FilterRule getRule(int index) {
        return rules.get(index);
    }

    public synchronized int size() {
        return rules.size();
    }

    public synchronized List<FilterRule> getRules() {
        return Collections.unmodifiableList(new ArrayList<>(rules));
    }

    public boolean isGlobalEnabled() {
        return globalEnabled;
    }

    public void setGlobalEnabled(boolean enabled) {
        this.globalEnabled = enabled;
    }

    public MatchResult checkRequest(String requestContent) {
        if (!globalEnabled) return MatchResult.NO_MATCH;
        for (FilterRule rule : getRules()) {
            if (!rule.isEnabled()) continue;
            if (rule.getTarget() == FilterRule.Target.RESPONSE) continue;
            if (rule.matches(requestContent)) {
                return new MatchResult(true, rule);
            }
        }
        return MatchResult.NO_MATCH;
    }

    public MatchResult checkResponse(String responseContent) {
        if (!globalEnabled) return MatchResult.NO_MATCH;
        for (FilterRule rule : getRules()) {
            if (!rule.isEnabled()) continue;
            if (rule.getTarget() == FilterRule.Target.REQUEST) continue;
            if (rule.matches(responseContent)) {
                return new MatchResult(true, rule);
            }
        }
        return MatchResult.NO_MATCH;
    }

    public static class MatchResult {
        public static final MatchResult NO_MATCH = new MatchResult(false, null);

        public final boolean matched;
        public final FilterRule rule;

        public MatchResult(boolean matched, FilterRule rule) {
            this.matched = matched;
            this.rule = rule;
        }
    }
}
