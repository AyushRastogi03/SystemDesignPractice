package DesignPatterns.Behavioural.ChainOfResponsibilityDesignPattern;

/*
Chain of Responsibility Design Pattern --

The Chain of Responsibility pattern is a behavioural design pattern that lets you pass a request along a chain of
handlers. Each handler decides either to process the request or to pass it to the next handler in the chain.
The sender of the request doesn't need to know which handler will finally process it.

Advantages
Decoupling:
Sender is decoupled from the receivers; it only knows the first handler in the chain.
Flexibility:
Handlers can be added, removed or reordered at runtime without touching the client code.
Single Responsibility:
Each handler focuses on one kind of request.

Disadvantages
No guarantee of handling:
A request can reach the end of the chain without being handled.
Debugging:
Harder to trace which handler processed a request in a long chain.

Real-World Use Cases
Logging frameworks (INFO -> DEBUG -> ERROR loggers)
Servlet filters / middleware pipelines (authentication -> validation -> rate limiting)
Support escalation (L1 -> L2 -> L3 -> Manager)
ATM cash dispenser (2000 -> 500 -> 100 notes)
Approval workflows (Team lead -> Manager -> Director)
*/
public class ChainOfResponsibilityMain {
    public static void main(String[] args) {
        // Build the chain: Info -> Debug -> Error
        LogProcessor logProcessor = new InfoLogProcessor(new DebugLogProcessor(new ErrorLogProcessor(null)));

        logProcessor.log(LogLevel.INFO, "Application started");
        logProcessor.log(LogLevel.DEBUG, "Loading configuration from file");
        logProcessor.log(LogLevel.ERROR, "Unable to connect to the database");
    }
}
