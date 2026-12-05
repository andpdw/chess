package websocket.messages;

import com.google.gson.Gson;
import model.GameData;

import java.util.Objects;

/**
 * Represents a Message the server can send through a WebSocket
 * <p>
 * Note: You can add to this class, but you should not alter the existing
 * methods.
 */
public class ServerMessage {
    private static Gson GSON = new Gson();
    ServerMessageType serverMessageType;
    String msgData;
    Integer game;

    public enum ServerMessageType {
        LOAD_GAME,
        ERROR,
        NOTIFICATION
    }

    public ServerMessage(ServerMessageType type) {
        this.serverMessageType = type;
    }

    public ServerMessage(ServerMessageType type, String msgData) {
        this.serverMessageType = type;
        this.msgData = msgData;
    }

    public ServerMessage(ServerMessageType type, Integer game) {
        this.serverMessageType = type;
        this.game = game;
    }

    public ServerMessage(ServerMessageType type, Integer game, String msg) {
        this.serverMessageType = type;
        this.game = game;
        this.msgData = msg;
    }

    public ServerMessageType getServerMessageType() {
        return this.serverMessageType;
    }

    public String getMsgData() {
        return msgData;
    }

    public Integer getGame() {
        return game;
    }

    @Override
    public String toString() {
        return GSON.toJson(this);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof ServerMessage that)) {
            return false;
        }
        return getServerMessageType() == that.getServerMessageType();
    }

    @Override
    public int hashCode() {
        return Objects.hash(getServerMessageType());
    }
}
