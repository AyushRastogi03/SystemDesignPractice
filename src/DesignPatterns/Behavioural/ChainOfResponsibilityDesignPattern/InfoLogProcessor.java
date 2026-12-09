package DesignPatterns.Behavioural.ChainOfResponsibilityDesignPattern;

public class InfoLogProcessor extends LogProcessor {

    public InfoLogProcessor(LogProcessor nextProcessor) {
        super(nextProcessor);
    }

    @Override
    public void log(LogLevel level, String message) {
        if (level == LogLevel.INFO) {
            System.out.println("INFO :: " + message);
        } else {
            super.log(level, message);
        }
    }
}
