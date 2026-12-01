package com.carrental.notifications.domain.port.outbound;

import com.carrental.notifications.domain.Notification;

public interface NotificationSender {

    void send(Notification notification);
}
