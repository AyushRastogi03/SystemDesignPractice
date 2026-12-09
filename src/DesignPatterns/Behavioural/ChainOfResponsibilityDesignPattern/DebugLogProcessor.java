package DesignPatterns.Behavioural.ChainOfResponsibilityDesignPattern;

public class DebugLogProcessor extends LogProcessor {

    public DebugLogProcessor(LogProcessor nextProcessor) {
        super(nextProcessor);
    }

    @Override
    public void log(LogLevel level, String message) {
        if (level == LogLevel.DEBUG) {
            System.out.println("DEBUG :: " + message);
        } else {
            super.log(level, message);
        }
    }
}
