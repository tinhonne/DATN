package com.goalguard.backend.auth;

import com.goalguard.backend.config.ApiRoutes;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AppPermissionTest {
    @Test
    void imageUploadRequiresAnAuthenticatedRole() {
        assertThat(AppPermission.resolve("POST", ApiRoutes.UPLOAD_IMAGE)).contains(AppPermission.UPLOAD_IMAGE);
        assertThat(AppPermission.resolve("GET", ApiRoutes.UPLOAD_IMAGE)).isEmpty();
        for (AppRole role : AppRole.values()) {
            assertThat(role.hasPermission(AppPermission.UPLOAD_IMAGE)).isTrue();
        }
    }

    @Test
    void groupsRoutesByActionAndRejectsUnmappedMethods() {
        assertThat(AppPermission.resolve("POST", ApiRoutes.USER_LIST_USERS)).contains(AppPermission.USER_VIEW);
        assertThat(AppPermission.resolve("GET", ApiRoutes.USER_SEARCH_BY_EMAIL)).contains(AppPermission.USER_VIEW);
        assertThat(AppPermission.resolve("GET", ApiRoutes.USER_LIST_USERS)).isEmpty();
        assertThat(AppPermission.resolve("GET", "/api/unmapped")).isEmpty();
        assertThat(AppRole.ADMIN.hasPermission(AppPermission.USER_VIEW)).isTrue();
        assertThat(AppRole.SELLER.hasPermission(AppPermission.USER_VIEW)).isFalse();
        assertThat(AppRole.CLIENT.hasPermission(AppPermission.SELF_PASSWORD_UPDATE)).isTrue();
    }
}
