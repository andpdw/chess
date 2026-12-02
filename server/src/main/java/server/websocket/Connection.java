package server.websocket;

public interface Connection {
    boolean isOpen();

    void send(String message);
}
