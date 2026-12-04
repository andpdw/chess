package server.websocket;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class ConnectionManager {
    private Map<Connection, Integer> connections = new ConcurrentHashMap<>();

    public void add(Connection connection, Integer gameId) {
        connections.put(connection, gameId);
    }

    public Integer remove(Connection connection) {
        return connections.remove(connection);
    }
}
