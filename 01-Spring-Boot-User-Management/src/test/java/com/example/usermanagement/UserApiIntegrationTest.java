package com.example.usermanagement;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.TestPropertySource;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/** Exercises the REST API over HTTP using an isolated in-memory database. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:usermanagement;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class UserApiIntegrationTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void exercisesUserCrudAndValidationOverHttp() {
        Map<String, String> createRequest = Map.of(
                "name", "Karthik",
                "email", "karthik@gmail.com",
                "phone", "9876543210");

        ResponseEntity<Map> created = restTemplate.postForEntity("/users", createRequest, Map.class);
        assertEquals(HttpStatus.CREATED, created.getStatusCode());
        assertNotNull(created.getBody());
        Long userId = ((Number) created.getBody().get("id")).longValue();
        assertEquals("Karthik", created.getBody().get("name"));
        assertEquals("karthik@gmail.com", created.getBody().get("email"));
        assertEquals("9876543210", created.getBody().get("phoneNumber"));

        ResponseEntity<List<Map<String, Object>>> allUsers = restTemplate.exchange(
                "/users", HttpMethod.GET, null,
                new ParameterizedTypeReference<>() { });
        assertEquals(HttpStatus.OK, allUsers.getStatusCode());
        assertNotNull(allUsers.getBody());
        assertFalse(allUsers.getBody().isEmpty());

        ResponseEntity<Map> oneUser = restTemplate.getForEntity("/users/{id}", Map.class, userId);
        assertEquals(HttpStatus.OK, oneUser.getStatusCode());
        assertEquals(userId.intValue(), ((Number) oneUser.getBody().get("id")).intValue());

        Map<String, String> updateRequest = Map.of(
                "name", "Karthik Updated",
                "email", "karthik@gmail.com",
                "phoneNumber", "9123456780");
        ResponseEntity<Map> updated = restTemplate.exchange(
                "/users/{id}", HttpMethod.PUT, new HttpEntity<>(updateRequest), Map.class, userId);
        assertEquals(HttpStatus.OK, updated.getStatusCode());
        assertEquals("Karthik Updated", updated.getBody().get("name"));
        assertEquals("9123456780", updated.getBody().get("phoneNumber"));

        ResponseEntity<Map> duplicateEmail = restTemplate.postForEntity("/users", createRequest, Map.class);
        assertEquals(HttpStatus.CONFLICT, duplicateEmail.getStatusCode());

        Map<String, String> invalidEmailRequest = Map.of(
                "name", "Invalid Email", "email", "not-an-email", "phone", "9876543210");
        ResponseEntity<Map> invalidEmail = restTemplate.postForEntity("/users", invalidEmailRequest, Map.class);
        assertEquals(HttpStatus.BAD_REQUEST, invalidEmail.getStatusCode());

        Map<String, String> invalidPhoneRequest = Map.of(
                "name", "Invalid Phone", "email", "phone-test@example.com", "phone", "12345");
        ResponseEntity<Map> invalidPhone = restTemplate.postForEntity("/users", invalidPhoneRequest, Map.class);
        assertEquals(HttpStatus.BAD_REQUEST, invalidPhone.getStatusCode());

        ResponseEntity<Map> missingUser = restTemplate.getForEntity("/users/{id}", Map.class, 999999L);
        assertEquals(HttpStatus.NOT_FOUND, missingUser.getStatusCode());

        ResponseEntity<Map> missingUpdate = restTemplate.exchange(
                "/users/{id}", HttpMethod.PUT, new HttpEntity<>(updateRequest), Map.class, 999999L);
        assertEquals(HttpStatus.NOT_FOUND, missingUpdate.getStatusCode());

        ResponseEntity<Void> deleted = restTemplate.exchange(
                "/users/{id}", HttpMethod.DELETE, null, Void.class, userId);
        assertEquals(HttpStatus.NO_CONTENT, deleted.getStatusCode());

        ResponseEntity<Map> missingAfterDelete = restTemplate.getForEntity("/users/{id}", Map.class, userId);
        assertEquals(HttpStatus.NOT_FOUND, missingAfterDelete.getStatusCode());

        ResponseEntity<Void> missingDelete = restTemplate.exchange(
                "/users/{id}", HttpMethod.DELETE, null, Void.class, 999999L);
        assertEquals(HttpStatus.NOT_FOUND, missingDelete.getStatusCode());
    }
}
