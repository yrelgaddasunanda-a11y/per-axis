package com.peraxis.user.kafka;

import com.peraxis.user.entity.User;
import com.peraxis.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Slf4j
public class UserEventConsumer {

    private final UserRepository userRepository;

    /**
     * Listen for new user registrations from auth-service.
     * Creates a shadow user record in user-service DB.
     */
    @KafkaListener(
        topics = "${app.kafka.topics.user-registered}",
        groupId = "${spring.kafka.consumer.group-id}",
        containerFactory = "kafkaListenerContainerFactory"
    )
    @Transactional
    public void handleUserRegistered(ConsumerRecord<String, UserRegisteredEvent> record) {
        UserRegisteredEvent event = record.value();
        log.info("Kafka [user.registered] userId={} email={}", event.getUserId(), event.getEmail());

        if (userRepository.existsById(event.getUserId())) {
            log.warn("User already exists in user-service DB: {}", event.getUserId());
            return;
        }

        User user = User.builder()
            .id(event.getUserId())
            .email(event.getEmail())
            .name(event.getName() != null ? event.getName() : "")
            .emailVerified(false)
            .active(true)
            .build();

        userRepository.save(user);
        log.info("Created user record for userId={}", user.getId());
    }

    /**
     * Listen for email verification events from auth-service.
     * Updates emailVerified flag.
     */
    @KafkaListener(
        topics = "${app.kafka.topics.user-verified}",
        groupId = "${spring.kafka.consumer.group-id}",
        containerFactory = "kafkaListenerContainerFactory"
    )
    @Transactional
    public void handleUserVerified(ConsumerRecord<String, UserVerifiedEvent> record) {
        UserVerifiedEvent event = record.value();
        log.info("Kafka [user.verified] userId={}", event.getUserId());

        userRepository.findById(event.getUserId()).ifPresent(user -> {
            user.setEmailVerified(true);
            userRepository.save(user);
            log.info("Marked emailVerified=true for userId={}", user.getId());
        });
    }
}
