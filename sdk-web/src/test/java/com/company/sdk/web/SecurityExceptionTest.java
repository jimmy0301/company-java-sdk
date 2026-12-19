package com.company.sdk.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Method security (for example {@code @PreAuthorize}) throws these from inside the controller call, so they reach
 * {@link GlobalExceptionHandler}. They should be 403 / 401, not an unexpected 500.
 */
class SecurityExceptionTest {

    @RestController
    static class SecuredController {
        @GetMapping("/denied")
        String denied() {
            throw new AccessDeniedException("Access Denied");
        }

        @GetMapping("/denied-subclass")
        String deniedSubclass() {
            throw new org.springframework.security.authorization.AuthorizationDeniedException(
                    "secret rule", new org.springframework.security.authorization.AuthorizationDecision(false));
        }

        @GetMapping("/unauthenticated")
        String unauthenticated() {
            throw new BadCredentialsException("bad credentials");
        }
    }

    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new SecuredController())
            .setControllerAdvice(new GlobalExceptionHandler())
            .build();

    @Test
    void accessDeniedIs403() throws Exception {
        mvc.perform(get("/denied")).andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void subclassesAreRecognisedAndDetailsAreNotLeaked() throws Exception {
        mvc.perform(get("/denied-subclass"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("Access is denied"));
    }

    @Test
    void authenticationFailureIs401() throws Exception {
        mvc.perform(get("/unauthenticated")).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
    }
}
