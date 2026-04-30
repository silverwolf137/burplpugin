package com.security.trafficfilter;

import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

public class FilterRule {

    public enum Target {
        REQUEST, RESPONSE, BOTH
    }

    public enum Action {
        DROP, HIGHLIGHT
    }

    private String name;
    private String patternStr;
    private boolean enabled;
    private Target target;
    private Action action;
    private Pattern compiled;

    public FilterRule(String name, String patternStr, boolean enabled, Target target, Action action) {
        this.name = name;
        this.patternStr = patternStr;
        this.enabled = enabled;
        this.target = target;
        this.action = action;
        compile();
    }

    private void compile() {
        try {
            this.compiled = Pattern.compile(patternStr, Pattern.DOTALL | Pattern.CASE_INSENSITIVE);
        } catch (PatternSyntaxException e) {
            this.compiled = null;
        }
    }

    public boolean matches(String content) {
        if (!enabled || compiled == null || content == null) return false;
        return compiled.matcher(content).find();
    }

    public boolean isValid() {
        return compiled != null;
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getPatternStr() { return patternStr; }
    public void setPatternStr(String patternStr) {
        this.patternStr = patternStr;
        compile();
    }

    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }

    public Target getTarget() { return target; }
    public void setTarget(Target target) { this.target = target; }

    public Action getAction() { return action; }
    public void setAction(Action action) { this.action = action; }
}
