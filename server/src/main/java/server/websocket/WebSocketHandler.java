package server.websocket;


import com.google.gson.Gson;
import io.javalin.websocket.*;
import websocket.commands.UserGameCommand;
import websocket.messages.ServerMessage;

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
        UserGameCommand userGameCommand = new Gson().fromJson(ctx.message(), UserGameCommand.class);
        var connection = new SessionConnection(ctx.session);
        if (userGameCommand.getCommandType() == UserGameCommand.CommandType.CONNECT) {
            join(connection, userGameCommand.getGameID(), userGameCommand.getMsg());
        } else if (userGameCommand.getCommandType() == UserGameCommand.CommandType.MAKE_MOVE) {
            makeMove(connection, userGameCommand.getGameID());
        } else if (userGameCommand.getCommandType() == UserGameCommand.CommandType.LEAVE) {
            leave(connection, userGameCommand.getGameID(), userGameCommand.getMsg());
        }
    }

    public void handleClose(WsCloseContext ctx) {
        System.out.println("Websocket Server Closed");
        leave(new SessionConnection(ctx.session), null, null);
    }

    private void join(Connection connection, Integer gameId, String msg) {
        connections.add(connection, gameId);
        System.out.println(msg);
        ServerMessage serverMessage = new ServerMessage(ServerMessage.ServerMessageType.NOTIFICATION, msg);
        connections.broadcastGame(gameId, serverMessage, connection);
    }

    private void leave(Connection connection, Integer gameId, String msg) {
        connections.remove(connection);
        System.out.println(msg);
        ServerMessage serverMessage = new ServerMessage(ServerMessage.ServerMessageType.NOTIFICATION, msg);
        connections.broadcastGame(gameId, serverMessage, connection);
    }

    private void makeMove(Connection connection, Integer gameId) {
        ServerMessage serverMessage = new ServerMessage(ServerMessage.ServerMessageType.LOAD_GAME, gameId);
        connections.broadcastGame(gameId, serverMessage, connection);
    }
}
