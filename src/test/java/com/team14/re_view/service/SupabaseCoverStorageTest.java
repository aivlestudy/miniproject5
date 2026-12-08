package com.team14.re_view.service;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import com.team14.re_view.exception.ErrorCode;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.client.RestClient;
import com.team14.re_view.exception.BusinessException;

import java.util.Base64;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class SupabaseCoverStorageTest {
    static final String BASE = "https://storage.example.test/storage/v1/object";
    static final String BUCKET = "book-covers";
    static final String PUBLIC = BASE + "/public/" + BUCKET + "/";
    static final String PIXEL = "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAIAAACQd1PeAAAADElEQVR4nGNwzHwIAAJ6AYyVbL89AAAAAElFTkSuQmCC";
    static final String DATA_URL = "data:image/png;base64," + PIXEL;

    RestClient.Builder builder = RestClient.builder();
    MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    SupabaseCoverStorage storage = new SupabaseCoverStorage("https://storage.example.test/", "test-secret", BUCKET, builder);

    @BeforeEach
    void begin() {
        TransactionSynchronizationManager.initSynchronization();
    }

    @AfterEach
    void end() {
        TransactionSynchronizationManager.clearSynchronization();
        server.verify();
    }

    void expectUpload() {
        server.expect(request -> assertThat(request.getURI().toString()).startsWith(BASE + "/" + BUCKET + "/10/"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("apikey", "test-secret"))
                .andExpect(content().contentType(MediaType.IMAGE_PNG))
                .andExpect(content().bytes(Base64.getDecoder().decode(PIXEL)))
                .andRespond(withSuccess());
    }

    @Test
    void uploadsPngAndRemovesPreviousCoverOnlyOnCommit() {
        String oldKey = "10/8a0777da-a913-43f1-98bb-b87a86449186.png";
        expectUpload();
        server.expect(requestTo(BASE + "/" + BUCKET)).andExpect(method(HttpMethod.DELETE))
                .andExpect(content().json("{\"prefixes\":[\"" + oldKey + "\"]}")).andRespond(withSuccess());

        String url = storage.upload("10", DATA_URL, PUBLIC + oldKey);
        assertThat(url).startsWith(PUBLIC + "10/").endsWith(".png");
        TransactionSynchronizationManager.getSynchronizations().get(0).afterCompletion(TransactionSynchronization.STATUS_COMMITTED);
    }

    @Test
    void onRollbackRemovesOnlyTheNewUpload() {
        expectUpload();
        String[] uploaded = new String[1];
        server.expect(requestTo(BASE + "/" + BUCKET)).andExpect(method(HttpMethod.DELETE))
                .andExpect(request -> content().json("{\"prefixes\":[\"" + uploaded[0] + "\"]}").match(request))
                .andRespond(withSuccess());
        String url = storage.upload("10", DATA_URL, null);
        uploaded[0] = url.substring(PUBLIC.length());
        TransactionSynchronizationManager.getSynchronizations().get(0).afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK);
    }

    @Test
    void calendarImagesGoToTheirOwnFolderAndDeleteOnlyOwnedFiles() {
        String oldKey = "calendars/5/8a0777da-a913-43f1-98bb-b87a86449186.png";
        server.expect(request -> assertThat(request.getURI().toString()).startsWith(BASE + "/" + BUCKET + "/calendars/5/"))
                .andExpect(method(HttpMethod.POST)).andRespond(withSuccess());
        server.expect(requestTo(BASE + "/" + BUCKET)).andExpect(method(HttpMethod.DELETE))
                .andExpect(content().json("{\"prefixes\":[\"" + oldKey + "\"]}")).andRespond(withSuccess());

        String url = storage.upload("calendars/5", DATA_URL, PUBLIC + oldKey);
        assertThat(url).startsWith(PUBLIC + "calendars/5/").endsWith(".png");
        TransactionSynchronizationManager.getSynchronizations().get(0).afterCompletion(TransactionSynchronization.STATUS_COMMITTED);

        // 다른 폴더(표지 10/)의 파일은 기록 삭제로 지우지 않음
        storage.deleteAfterCommit("calendars/5", PUBLIC + "10/8a0777da-a913-43f1-98bb-b87a86449186.png");
        TransactionSynchronizationManager.getSynchronizations().get(1).afterCommit();
    }

    @Test
    void invalidPngDoesNotReachStorage() {
        for (String invalid : List.of("https://example.test/image", "data:image/png;base64,@@@@",
                "data:image/png;base64,aGVsbG8=")) {
            assertThatThrownBy(() -> storage.upload("10", invalid, null))
                    .isInstanceOfSatisfying(BusinessException.class,
                            e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.INVALID_INPUT));
        }
    }

    @Test
    void storageFailureReturnsBadGateway() {
        server.expect(method(HttpMethod.POST)).andRespond(withServerError());
        assertThatThrownBy(() -> storage.upload("10", DATA_URL, null))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.COVER_UPLOAD_FAILED));
    }
}
