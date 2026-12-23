package com.goalguard.backend.service.upload;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.goalguard.backend.config.ApiRoutes;
import com.goalguard.backend.config.UploadProperties;
import com.goalguard.backend.controller.UploadController;
import com.goalguard.backend.exception.GlobalExceptionHandler;
import com.goalguard.backend.mapper.ValidationErrorMapper;
import com.goalguard.backend.integration.firebase.FirebaseStorageClient;
import com.goalguard.backend.validator.ImageValidator;
import com.sun.net.httpserver.HttpServer;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.util.unit.DataSize;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class UploadServiceTest {
    private HttpServer server;
    private final AtomicInteger requests = new AtomicInteger();
    private final AtomicReference<byte[]> storedBytes = new AtomicReference<>();
    private final AtomicReference<String> contentType = new AtomicReference<>();
    private final AtomicReference<String> auth = new AtomicReference<>();
    private final AtomicReference<String> query = new AtomicReference<>();
    private int status;
    private String response;
    private long delay;

    @BeforeEach
    void startStorage() throws Exception {
        status = 200;
        response = "{\"downloadTokens\":\"test-token\"}";
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/v0/b/demo-test.appspot.com/o", exchange -> {
            requests.incrementAndGet();
            storedBytes.set(exchange.getRequestBody().readAllBytes());
            contentType.set(exchange.getRequestHeaders().getFirst("Content-Type"));
            auth.set(exchange.getRequestHeaders().getFirst("Authorization"));
            query.set(exchange.getRequestURI().getRawQuery());
            try {
                if (delay > 0) Thread.sleep(delay);
                byte[] body = response.getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(status, body.length);
                exchange.getResponseBody().write(body);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                exchange.close();
            }
        });
        server.start();
    }

    @AfterEach
    void stopStorage() {
        server.stop(0);
    }

    @ParameterizedTest
    @CsvSource({"png,PNG,image/png", "jpg,JPEG,image/jpeg", "jpeg,JPEG,image/jpeg", "gif,GIF,image/gif"})
    void validatesAndForwardsRealImages(String extension, String format, String mime) throws Exception {
        byte[] image = image(format);
        mvc(30000, DataSize.ofMegabytes(10))
            .perform(multipart(ApiRoutes.UPLOAD_IMAGE).file(file("image." + extension, mime, image)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.result.url").value(org.hamcrest.Matchers.endsWith("?alt=media&token=test-token")));
        assertThat(storedBytes.get()).isEqualTo(image);
        assertThat(contentType.get()).isEqualTo(mime);
        assertThat(auth.get()).isEqualTo("Bearer owner");
        assertThat(query.get()).startsWith("name=uploads%2F").endsWith("." + mime.substring(6));
    }

    @Test
    void validatesWebpContainerAndRejectsTruncatedData() throws Exception {
        byte[] webp = Base64.getDecoder().decode("UklGRjgAAABXRUJQVlA4ICwAAADQAQCdASoCAAIAAUAmJaACdLoB+AADsAD+7HDf/JTX+NuWr/5SrwWN2bAAAA==");
        var mvc = mvc(30000, DataSize.ofMegabytes(10));
        mvc.perform(multipart(ApiRoutes.UPLOAD_IMAGE).file(file("valid.webp", "image/webp", webp)))
            .andExpect(status().isOk());
        mvc.perform(multipart(ApiRoutes.UPLOAD_IMAGE).file(file("broken.webp", "image/webp",
            java.util.Arrays.copyOf(webp, webp.length - 1))))
            .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("UPLOAD_INVALID_IMAGE"));
        assertThat(requests.get()).isEqualTo(1);
    }

    @Test
    void rejectsMissingEmptySpoofedCorruptAndOversizedFilesWithoutCallingFirebase() throws Exception {
        var mvc = mvc(30000, DataSize.ofBytes(100));
        mvc.perform(multipart(ApiRoutes.UPLOAD_IMAGE))
            .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("UPLOAD_FILE_REQUIRED"));
        mvc.perform(multipart(ApiRoutes.UPLOAD_IMAGE).file(file("empty.png", "image/png", new byte[0])))
            .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("UPLOAD_FILE_REQUIRED"));
        mvc.perform(multipart(ApiRoutes.UPLOAD_IMAGE).file(file("fake.jpeg", "image/jpeg", image("PNG"))))
            .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("UPLOAD_INVALID_IMAGE"));
        mvc.perform(multipart(ApiRoutes.UPLOAD_IMAGE).file(file("broken.png", "image/png", new byte[]{(byte)137,80,78,71,13,10,26,10})))
            .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("UPLOAD_INVALID_IMAGE"));
        mvc.perform(multipart(ApiRoutes.UPLOAD_IMAGE).file(file("vector.svg", "image/svg+xml", "<svg/>".getBytes())))
            .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("UPLOAD_INVALID_IMAGE"));
        mvc.perform(multipart(ApiRoutes.UPLOAD_IMAGE).file(file("large.png", "image/png", new byte[101])))
            .andExpect(status().isPayloadTooLarge()).andExpect(jsonPath("$.code").value("UPLOAD_FILE_TOO_LARGE"));
        assertThat(requests.get()).isZero();
    }

    @Test
    void storageFailuresAreTranslatedToTheSharedErrorFormat() throws Exception {
        status = 503;
        mvc(30000, DataSize.ofMegabytes(10))
            .perform(multipart(ApiRoutes.UPLOAD_IMAGE).file(file("image.png", "image/png", image("PNG"))))
            .andExpect(status().isBadGateway())
            .andExpect(jsonPath("$.code").value("UPLOAD_STORAGE_UNAVAILABLE"));
    }

    @Test
    void missingDownloadTokenIsNotReportedAsSuccess() throws Exception {
        response = "{}";
        mvc(30000, DataSize.ofMegabytes(10))
            .perform(multipart(ApiRoutes.UPLOAD_IMAGE).file(file("image.png", "image/png", image("PNG"))))
            .andExpect(status().isBadGateway())
            .andExpect(jsonPath("$.code").value("UPLOAD_STORAGE_UNAVAILABLE"));
    }

    @Test
    void cancelsSlowStorageAndReturnsGatewayTimeout() throws Exception {
        delay = 3000;
        var mvc = mvc(500, DataSize.ofMegabytes(10));
        byte[] png = image("PNG");
        long start = System.nanoTime();
        mvc.perform(multipart(ApiRoutes.UPLOAD_IMAGE).file(file("image.png", "image/png", png)))
            .andExpect(status().isGatewayTimeout())
            .andExpect(jsonPath("$.code").value("UPLOAD_TIMEOUT"));
        assertThat((System.nanoTime() - start) / 1_000_000).isLessThan(2500);
    }

    @Test
    void refusesToSendEmulatorCredentialToCloud() {
        var props = new UploadProperties(30000, DataSize.ofMegabytes(10),
            "https://firebasestorage.googleapis.com", "demo-test.appspot.com");
        assertThatThrownBy(() -> new FirebaseStorageClient(props, new ObjectMapper()))
            .isInstanceOf(IllegalArgumentException.class);
    }

    private MockMvc mvc(int timeout, DataSize size) {
        var properties = new UploadProperties(timeout, size,
            "http://127.0.0.1:" + server.getAddress().getPort(), "demo-test.appspot.com");
        var service = new UploadServiceImpl(properties, new ImageValidator(),
            new FirebaseStorageClient(properties, new ObjectMapper()));
        return MockMvcBuilders.standaloneSetup(new UploadController(service))
            .setControllerAdvice(new GlobalExceptionHandler(new ValidationErrorMapper())).build();
    }

    private static MockMultipartFile file(String name, String mime, byte[] bytes) {
        return new MockMultipartFile("file", name, mime, bytes);
    }

    private static byte[] image(String format) throws Exception {
        var output = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB), format, output);
        return output.toByteArray();
    }
}
