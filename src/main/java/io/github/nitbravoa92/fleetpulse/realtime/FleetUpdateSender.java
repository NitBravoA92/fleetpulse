package io.github.nitbravoa92.fleetpulse.realtime;

import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
class FleetUpdateSender {

    private final SimpMessagingTemplate messagingTemplate;

    FleetUpdateSender(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void sendFleetUpdate(PingBroadcast broadcast) {
        messagingTemplate.convertAndSend("/topic/fleet", broadcast);
    }
}
