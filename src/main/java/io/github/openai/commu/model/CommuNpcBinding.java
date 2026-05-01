package io.github.openai.commu.model;

import java.util.ArrayList;
import java.util.List;

public final class CommuNpcBinding {
    private final String key;
    private int citizensId;
    private String displayName;
    private String defaultPage;
    private boolean dynamicNameplate;
    private final List<PrefixVariant> overheadNameModes = new ArrayList<>();
    private final List<AssignmentRef> assignments = new ArrayList<>();

    public CommuNpcBinding(String key) {
        this.key = key;
    }

    public String key() { return key; }
    public int citizensId() { return citizensId; }
    public void citizensId(int citizensId) { this.citizensId = citizensId; }
    public String displayName() { return displayName; }
    public void displayName(String displayName) { this.displayName = displayName; }
    public String defaultPage() { return defaultPage; }
    public void defaultPage(String defaultPage) { this.defaultPage = defaultPage; }
    public boolean dynamicNameplate() { return dynamicNameplate; }
    public void dynamicNameplate(boolean dynamicNameplate) { this.dynamicNameplate = dynamicNameplate; }
    public List<PrefixVariant> overheadNameModes() { return overheadNameModes; }
    public List<AssignmentRef> assignments() { return assignments; }
}
