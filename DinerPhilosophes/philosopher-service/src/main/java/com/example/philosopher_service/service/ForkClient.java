
package com.example.philosopher_service.service;

import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

@Component
public class ForkClient {

    private final RestTemplate restTemplate;

    private final String supervisorUrl =
            "http://localhost:8091/forks";

    public ForkClient() {
        this.restTemplate = new RestTemplate();
    }

    // Check whether one fork is available
    public boolean isAvailable(int forkId) {

        try {
            Boolean result = restTemplate.getForObject(
                    supervisorUrl + "/" + forkId + "/available",
                    Boolean.class
            );

            return Boolean.TRUE.equals(result);

        } catch (RestClientException e) {
            System.out.println("Cannot contact Supervisor");
            return false;
        }
    }

    // Acquire one fork (kept for the previous version)
    public boolean acquire(int forkId) {

        try {
            restTemplate.postForObject(
                    supervisorUrl + "/" + forkId + "/acquire",
                    null,
                    String.class
            );

            return true;

        } catch (RestClientException e) {
            return false;
        }
    }

    // Release one fork (kept for the previous version)
    public void release(int forkId) {

        try {
            restTemplate.postForObject(
                    supervisorUrl + "/" + forkId + "/release",
                    null,
                    String.class
            );

        } catch (RestClientException e) {
            System.out.println("Cannot release fork " + forkId);
        }
    }

    // Acquire two forks atomically
    public boolean acquirePair(int firstForkId, int secondForkId) {

        try {
            restTemplate.postForObject(
                    supervisorUrl + "/" + firstForkId
                            + "/" + secondForkId + "/acquire",
                    null,
                    String.class
            );

            return true;

        } catch (RestClientException e) {
            return false;
        }
    }

    // Release two forks together
    public void releasePair(int firstForkId, int secondForkId) {

        try {
            restTemplate.postForObject(
                    supervisorUrl + "/" + firstForkId
                            + "/" + secondForkId + "/release",
                    null,
                    String.class
            );

        } catch (RestClientException e) {
            System.out.println(
                    "Cannot release forks "
                    + firstForkId + " and " + secondForkId
            );
        }
    }
}
