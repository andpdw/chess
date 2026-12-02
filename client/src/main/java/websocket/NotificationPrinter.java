package websocket;

import websocket.messages.Notification;

public class NotificationPrinter implements NotificationObserver {
    @Override
    public void notify(Notification notification) {
        System.out.println(notification.toJson());
    }
}
