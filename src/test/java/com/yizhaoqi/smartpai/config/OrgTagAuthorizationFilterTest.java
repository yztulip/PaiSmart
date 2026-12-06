package com.yizhaoqi.smartpai.config;

import com.yizhaoqi.smartpai.model.FileUpload;
import com.yizhaoqi.smartpai.repository.FileUploadRepository;
import com.yizhaoqi.smartpai.utils.JwtUtils;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class OrgTagAuthorizationFilterTest {

    @ParameterizedTest
    @CsvSource({
            "DEFAULT, default, 200",
            "default, DEFAULT, 200",
            "TEAM_A, DEFAULT, 403",
            "TEAM_A, default, 403",
            "TEAM_A, team_a, 403"
    })
    void protectedFileRequiresMatchingOrganization(String userTag, String fileTag, int expectedStatus)
            throws Exception {
        var repository = mock(FileUploadRepository.class);
        var jwt = mock(JwtUtils.class);
        var file = new FileUpload();
        file.setUserId("owner");
        file.setOrgTag(fileTag);
        when(repository.findFirstByFileMd5OrderByCreatedAtDesc("test-md5")).thenReturn(Optional.of(file));
        when(jwt.extractUsernameFromToken("test-token")).thenReturn("member");
        when(jwt.extractRoleFromToken("test-token")).thenReturn("USER");
        when(jwt.extractOrgTagsFromToken("test-token")).thenReturn(userTag);

        var filter = new OrgTagAuthorizationFilter();
        ReflectionTestUtils.setField(filter, "fileUploadRepository", repository);
        ReflectionTestUtils.setField(filter, "jwtUtils", jwt);
        var request = new MockHttpServletRequest("GET", "/api/v1/files/test-md5");
        request.addHeader("Authorization", "Bearer test-token");
        var response = new MockHttpServletResponse();
        filter.doFilter(request, response, new MockFilterChain());

        assertEquals(expectedStatus, response.getStatus());
    }
}
