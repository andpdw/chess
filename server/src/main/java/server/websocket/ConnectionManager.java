package server.websocket;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class ConnectionManager {
    private Map<Connection, String> connections = new ConcurrentHashMap<>();

    public void add(Connection connection, String userName) {
        connections.put(connection, userName);
    }

    public String remove(Connection connection) {
        return connections.remove(connection);
    }
}
