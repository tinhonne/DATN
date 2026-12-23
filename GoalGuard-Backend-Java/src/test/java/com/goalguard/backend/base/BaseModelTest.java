package com.goalguard.backend.base;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.goalguard.backend.base.entity.BaseEntity;
import com.goalguard.backend.base.request.BasePageRequest;
import com.goalguard.backend.base.response.BasePageResponse;
import com.goalguard.backend.base.response.BaseResponse;
import com.goalguard.backend.dto.request.content.SearchNotificationRequest;
import com.goalguard.backend.dto.request.content.SearchSentNotificationRequest;
import com.goalguard.backend.dto.response.content.NotificationListResponse;
import com.goalguard.backend.entity.auth.*;
import com.goalguard.backend.entity.booking.*;
import com.goalguard.backend.entity.content.*;
import com.goalguard.backend.entity.order.OrderEntity;
import com.goalguard.backend.exception.error.CommonError;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.validation.Validation;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class BaseModelTest {

    @Test
    void sharesPageBoundsAndRespectsExistingDefaultSizes() {
        var page = new BasePageRequest();
        var inbox = new SearchNotificationRequest();
        var sent = new SearchSentNotificationRequest();
        assertThat(page.limit()).isEqualTo(10);
        assertThat(inbox.limit()).isEqualTo(20);
        assertThat(sent.limit()).isEqualTo(10);
        assertThat(page.offset()).isZero();

        inbox.setPage(2);
        inbox.setSize(5);
        assertThat(inbox.limit()).isEqualTo(5);
        assertThat(inbox.offset()).isEqualTo(10);

        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var validator = factory.getValidator();
            assertThat(validator.validate(inbox)).isEmpty();
            sent.setPage(-1);
            sent.setSize(101);
            assertThat(validator.validate(sent)).extracting(v -> v.getPropertyPath().toString())
                .containsExactlyInAnyOrder("page", "size");
        }
    }

    @Test
    void keepsExistingResponseJsonContracts() throws Exception {
        var mapper = new ObjectMapper();
        var error = mapper.valueToTree(BaseResponse.error(CommonError.INVALID_INPUT, null));
        assertThat(error.get("code").asText()).isEqualTo("INVALID_INPUT");
        assertThat(error.get("result").isNull()).isTrue();
        assertThat(error.size()).isEqualTo(3);

        var success = mapper.valueToTree(BaseResponse.success(Map.of("id", 1)));
        assertThat(success.get("code").asText()).isEqualTo("SUCCESS");
        assertThat(success.get("result").get("id").asInt()).isEqualTo(1);

        var page = mapper.valueToTree(new BasePageResponse<>(List.of("sample"), 5));
        assertThat(page.get("items").get(0).asText()).isEqualTo("sample");
        assertThat(page.get("total").asLong()).isEqualTo(5);
        assertThat(page.size()).isEqualTo(2);

        var inbox = mapper.valueToTree(new NotificationListResponse(List.of(), 3, 2));
        assertThat(inbox.get("items").isArray()).isTrue();
        assertThat(inbox.get("total").asLong()).isEqualTo(3);
        assertThat(inbox.get("unreadCount").asLong()).isEqualTo(2);
        assertThat(inbox.size()).isEqualTo(3);
    }

    @Test
    void everyEntityHasAReadOnlyGeneratedId() throws Exception {
        var entities = List.of(EmployeeEntity.class, PasswordResetTokenEntity.class, UserEntity.class,
            AreaEntity.class, BookingEntity.class, CourtEntity.class, FieldTypeEntity.class,
            ProductEntity.class, ProductTypeEntity.class, ResidenceRuleEntity.class, ReviewEntity.class,
            NewsEntity.class, NotificationEntity.class, NotificationRecipientEntity.class,
            TournamentEntity.class, TournamentResultEntity.class, OrderEntity.class);

        for (Class<?> entity : entities) {
            assertThat(BaseEntity.class.isAssignableFrom(entity)).as(entity.getSimpleName()).isTrue();
            assertThat(entity.getMethods()).extracting(Method::getName)
                .contains("getId").doesNotContain("setId");
        }
        assertThat(BaseEntity.class.getDeclaredField("id").getAnnotation(GeneratedValue.class).strategy())
            .isEqualTo(GenerationType.IDENTITY);

        var news = new NewsEntity();
        news.setName("Test");
        assertThat(news.getName()).isEqualTo("Test");
        assertThat(news.getId()).isNull();
    }
}
