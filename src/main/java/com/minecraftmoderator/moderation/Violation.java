package com.minecraftmoderator.moderation;

public class Violation {
    
    private final ViolationType type;
    private final String reason;
    private final Severity severity;
    private final String matchedText;
    
    public Violation(ViolationType type, String reason, Severity severity, String matchedText) {
        this.type = type;
        this.reason = reason;
        this.severity = severity;
        this.matchedText = matchedText;
    }
    
    public ViolationType getType() {
        return type;
    }
    
    public String getReason() {
        return reason;
    }
    
    public Severity getSeverity() {
        return severity;
    }
    
    public String getMatchedText() {
        return matchedText;
    }
    
    @Override
    public String toString() {
        return "Violation{" +
                "type=" + type +
                ", reason='" + reason + '\'' +
                ", severity=" + severity +
                ", matchedText='" + matchedText + '\'' +
                '}';
    }
}
