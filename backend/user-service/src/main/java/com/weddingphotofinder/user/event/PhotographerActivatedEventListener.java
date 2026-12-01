
package com.weddingphotofinder.user.event;

import com.weddingphotofinder.user.config.RabbitMQConfig;
import com.weddingphotofinder.user.entity.UserProfile;
import com.weddingphotofinder.user.repository.UserProfileRepository;

import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class PhotographerActivatedEventListener {

    private final UserProfileRepository userProfileRepository;

    public PhotographerActivatedEventListener(
            UserProfileRepository userProfileRepository) {
        this.userProfileRepository = userProfileRepository;
    }

    @RabbitListener(
            queues = RabbitMQConfig.PHOTOGRAPHER_ACTIVATED_QUEUE
    )
    @Transactional
    public void handlePhotographerActivated(
            PhotographerActivatedEvent event) {

        // Prevent duplicate profile creation
        if (userProfileRepository.existsByAuthUserId(event.userId())) {
            return;
        }

        UserProfile profile = new UserProfile();

        profile.setAuthUserId(event.userId());
        profile.setFullName(event.fullName());
        profile.setEmail(event.email());
        profile.setPhone(event.phone());

        userProfileRepository.save(profile);

        System.out.println(
                "Photographer profile created for: " + event.email()
        );
    }
}
