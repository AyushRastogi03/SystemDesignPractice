package DesignPatterns.Behavioural.ChainOfResponsibilityDesignPattern;

public class ErrorLogProcessor extends LogProcessor {

    public ErrorLogProcessor(LogProcessor nextProcessor) {
        super(nextProcessor);
    }

    @Override
    public void log(LogLevel level, String message) {
        if (level == LogLevel.ERROR) {
            System.out.println("ERROR :: " + message);
        } else {
            super.log(level, message);
        }
    }
}
