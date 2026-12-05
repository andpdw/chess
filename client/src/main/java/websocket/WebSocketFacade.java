package websocket;

import chess.ChessMove;
import client.ChessClient;
import com.google.gson.Gson;
import jakarta.websocket.*;
import websocket.commands.UserGameCommand;
import websocket.messages.ServerMessage;

import java.net.URI;

public class WebSocketFacade extends Endpoint {

    Session session;
    NotificationReceiver notificationReceiver;
    ChessClient chessClient;

    public WebSocketFacade(String url, NotificationReceiver notificationReceiver, ChessClient chessClient) {
        try {
            url = url.replace("http", "ws");
            URI socketURI = new URI(url + "/ws");
            this.notificationReceiver = notificationReceiver;

            WebSocketContainer container = ContainerProvider.getWebSocketContainer();
            this.session = container.connectToServer(this, socketURI);

            this.session.addMessageHandler(String.class, message -> {
                ServerMessage serverMessage = new Gson().fromJson(message, ServerMessage.class);
                notificationReceiver.notify(serverMessage);
            });

            this.chessClient = chessClient;
        } catch (Exception e) {
            System.out.println("Error in connecting to websocket");
        }
    }

    @Override
    public void onOpen(Session session, EndpointConfig endpointConfig) {
        System.out.println("WS was connected");
    }

    public void connect(String authToken, Integer gameId, String username) {
        try {
            String msg = username + " joined gameId: " + gameId;
            var command = new UserGameCommand(UserGameCommand.CommandType.CONNECT, authToken, chessClient.convertId(gameId), username, msg);
            this.session.getBasicRemote().sendText(new Gson().toJson(command));
        } catch (Exception e) {
            System.out.println(e.getMessage());
        }
    }

    public void observe(String authToken, Integer gameId, String username) {
        try {
            String msg = username + " is observing gameId: " + gameId;
            var command = new UserGameCommand(UserGameCommand.CommandType.OBSERVE, authToken, chessClient.convertId(gameId), username, msg);
            this.session.getBasicRemote().sendText(new Gson().toJson(command));
        } catch (Exception e) {
            System.out.println(e.getMessage());
        }
    }

    public void move(Integer gameId, String authToken, ChessMove chessMove) {
        try {
            var command = new UserGameCommand(UserGameCommand.CommandType.MAKE_MOVE, authToken, gameId, new Gson().toJson(chessMove));
            this.session.getBasicRemote().sendText(new Gson().toJson(command));
        } catch (Exception e) {
            System.out.println(e.getMessage());
        }
    }

    public void leave(String authToken, Integer gameId, String username) {
        try {
            String msg = username + " has left the game";
            var command = new UserGameCommand(UserGameCommand.CommandType.LEAVE, authToken, gameId, username, msg);
            this.session.getBasicRemote().sendText(new Gson().toJson(command));
        } catch (Exception e) {
            System.out.println(e.getMessage());
        }
    }

    public void resign(String authToken, Integer gameId, String username) {
        try {
            String msg = username + " has resigned from the game";
            var command = new UserGameCommand(UserGameCommand.CommandType.RESIGN, authToken, gameId, username, msg);
            this.session.getBasicRemote().sendText(new Gson().toJson(command));
        } catch (Exception e) {
            System.out.println(e.getMessage());
        }
    }
}
