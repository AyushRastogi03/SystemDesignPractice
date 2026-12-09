package DesignPatterns.Behavioural.ChainOfResponsibilityDesignPattern;

/*
 * Handler - declares how a request is processed and holds a reference to the next handler in the chain.
 * If a concrete handler can't process the request, it forwards it to the next one.
 */
public abstract class LogProcessor {
    private final LogProcessor nextProcessor;

    public LogProcessor(LogProcessor nextProcessor) {
        this.nextProcessor = nextProcessor;
    }

    public void log(LogLevel level, String message) {
        if (nextProcessor != null) {
            nextProcessor.log(level, message);
        }
    }
}
