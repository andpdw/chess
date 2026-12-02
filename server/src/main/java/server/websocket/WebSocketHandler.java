package server.websocket;


import com.google.gson.Gson;
import io.javalin.websocket.*;
import websocket.messages.Action;

public class WebSocketHandler implements WsConnectHandler, WsMessageHandler, WsCloseHandler {

    private ConnectionManager connections;

    public WebSocketHandler(ConnectionManager connections) {
        this.connections = connections;
    }

    public void handleConnect(WsConnectContext ctx) {
        System.out.println("Websocket connected");
        ctx.enableAutomaticPings();
    }

    public void handleMessage(WsMessageContext ctx) {
        Action action = new Gson().fromJson(ctx.message(), Action.class);
        var connection = new SessionConnection(ctx.session);
        if (action.type() == Action.Type.ENTER) {
            enter(action.username(), connection);
        } else if (action.type() == Action.Type.EXIT) {
            leave(connection);
        }
    }

    public void handleClose(WsCloseContext ctx) {
        System.out.println("Websocket closed");
        leave(new SessionConnection(ctx.session));
    }

    private void enter(String username, Connection connection) {
        connections.add(connection, username);
        System.out.println(username + " is connected");
    }

    private void leave(Connection connection) {
        String username = connections.remove(connection);
        if (username != null) {
            System.out.println(username + " has disconnected");
        }
    }
}
