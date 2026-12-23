package com.goalguard.backend.exception;

import com.goalguard.backend.mapper.ValidationErrorMapper;
import org.junit.jupiter.api.Test;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class GlobalExceptionHandlerTest {
    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new TestController())
        .setControllerAdvice(new GlobalExceptionHandler(new ValidationErrorMapper())).build();

    @Test
    void doesNotExposeInternalDetails() throws Exception {
        mvc.perform(get("/error-test"))
            .andExpect(status().isInternalServerError())
            .andExpect(jsonPath("$.code").value("INTERNAL_SERVER_ERROR"))
            .andExpect(jsonPath("$.message").value("Lỗi hệ thống, vui lòng thử lại sau"))
            .andExpect(jsonPath("$.result").isEmpty());
    }

    @Test
    void concurrentChangesAreConflicts() throws Exception {
        mvc.perform(get("/conflict-test"))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.code").value("CONCURRENT_MODIFICATION"));
    }

    @RestController
    static class TestController {
        @GetMapping("/error-test")
        void unexpected() {
            throw new IllegalStateException("Internal details");
        }

        @GetMapping("/conflict-test")
        void conflict() {
            throw new OptimisticLockingFailureException("Stale record");
        }
    }
}
