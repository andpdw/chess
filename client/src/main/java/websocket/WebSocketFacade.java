package websocket;

import com.google.gson.Gson;
import jakarta.websocket.*;
import websocket.messages.Action;
import websocket.messages.Notification;

import java.net.URI;

public class WebSocketFacade extends Endpoint {

    Session session;
    NotificationObserver notificationObserver;

    public WebSocketFacade(String url, NotificationObserver notificationObserver) {
        try {
            url = url.replace("http", "ws");
            URI socketURI = new URI(url + "/ws");
            this.notificationObserver = notificationObserver;

            WebSocketContainer container = ContainerProvider.getWebSocketContainer();
            this.session = container.connectToServer(this, socketURI);

            this.session.addMessageHandler(String.class, message -> {
                Notification notification = new Gson().fromJson(message, Notification.class);
                notificationObserver.notify(notification);
            });
        } catch (Exception e) {
            System.out.println("Error in connecting to websocket");
        }
    }

    @Override
    public void onOpen(Session session, EndpointConfig endpointConfig) {
        System.out.println("WS was connected");
    }

    public void connect(String username) {
        try {
            var action = new Action(Action.Type.ENTER, username);
            this.session.getBasicRemote().sendText(new Gson().toJson(action));
        } catch (Exception e) {
            System.out.println(e.getMessage());
        }
    }
}
