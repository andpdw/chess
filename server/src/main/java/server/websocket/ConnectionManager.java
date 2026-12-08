package server.websocket;

import websocket.messages.ServerMessage;

import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

public class ConnectionManager {
    private Map<Connection, Integer> connections = new ConcurrentHashMap<>();

    public void add(Connection connection, Integer gameId) {
        connections.put(connection, gameId);
    }

    public void remove(Connection connection) {
        connections.remove(connection);
    }

    public void broadcastGame(Integer gameId, ServerMessage serverMessage) {
        broadcastGame(gameId, serverMessage, null);
    }

    public void broadcastGame(Integer gameId, ServerMessage serverMessage, Connection excludeConnection) {
        for (Connection connection : connections.keySet()) {
            if (!connection.isOpen()) {
                connections.remove(connection);
            } else if (Objects.equals(connections.get(connection), gameId) && !connection.equals(excludeConnection)) {
                connection.send(serverMessage.toString());
            }
        }
    }

    public void sendToConnection(Connection connection, ServerMessage serverMessage) {
        connection.send(serverMessage.toString());
    }

    public Integer connectionInGame(Connection connection) {
        return connections.get(connection);
    }
}
