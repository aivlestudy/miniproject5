package com.team14.re_view.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpMethod;
import com.team14.re_view.exception.ErrorCode;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import com.team14.re_view.exception.BusinessException;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;

// 표지(6.6)와 독서 기록 이미지(7.8) 공용. 폴더: 표지 {userBookId}/, 기록 calendars/{calendarId}/
@Slf4j
@Service
public class SupabaseCoverStorage {
    private final RestClient client;
    private final String bucket;
    private final String publicBase;
    private final boolean configured;

    @Autowired
    public SupabaseCoverStorage(@Value("${SUPABASE_URL:}") String projectUrl,
                                @Value("${SUPABASE_SECRET_KEY:}") String secret,
                                @Value("${SUPABASE_STORAGE_BUCKET:book-covers}") String bucket) {
        this(projectUrl, secret, bucket, clientBuilder());
    }

    SupabaseCoverStorage(String projectUrl, String secret, String bucket, RestClient.Builder builder) {
        String storageUrl = projectUrl.replaceFirst("/+$", "") + "/storage/v1/object";
        this.bucket = bucket;
        this.publicBase = storageUrl + "/public/" + bucket + "/";
        this.client = builder.baseUrl(storageUrl).defaultHeader("apikey", secret).build();
        this.configured = !projectUrl.isBlank() && !secret.isBlank() && !bucket.isBlank();
    }

    private static RestClient.Builder clientBuilder() {
        HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
        var factory = new JdkClientHttpRequestFactory(http);
        factory.setReadTimeout(Duration.ofSeconds(20));
        return RestClient.builder().requestFactory(factory);
    }

    // 6.6·7.8 이미지 저장: 폴더에 새 파일 이름을 발급하고 업로드한 PNG의 공개 주소를 반환한다.
    public String upload(String dir, String dataUrl, String oldUrl) {
        byte[] png = CoverPng.decode(dataUrl);
        if (!configured) {
            throw new BusinessException(ErrorCode.COVER_STORAGE_NOT_CONFIGURED);
        }

        String filename = UUID.randomUUID() + ".png";
        String key = dir + "/" + filename;
        String url = publicBase + key;
        // 6.6 표지 교체: DB 커밋 후 이전 파일을, 롤백 후 이번 업로드 파일을 정리한다.
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status == STATUS_ROLLED_BACK) {
                    remove(key);
                } else if (status == STATUS_COMMITTED) {
                    removeOwned(dir, oldUrl);
                }
            }
        });
        try {
            // Storage 업로드: PNG 바이트를 버킷의 {dir}/{UUID}.png 경로로 보낸다. dir의 '/'는 경로 구분자로 남김
            client.post().uri("/{bucket}/" + dir + "/{name}", bucket, filename)
                    .contentType(MediaType.IMAGE_PNG).body(png).retrieve().toBodilessEntity();
        } catch (RestClientException e) {
            throw new BusinessException(ErrorCode.COVER_UPLOAD_FAILED);
        }
        return url;
    }

    // 6.5·7.7 삭제: DB 삭제가 커밋된 뒤 그 폴더의 이미지 파일을 정리한다.
    public void deleteAfterCommit(String dir, String url) {
        if (url == null) return;
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                removeOwned(dir, url);
            }
        });
    }

    // 우리가 그 폴더에 올린 {UUID}.png만 지움 (다른 경로의 파일은 건드리지 않음)
    private void removeOwned(String dir, String url) {
        String prefix = publicBase + dir + "/";
        if (configured && url != null && url.startsWith(prefix)
                && url.substring(prefix.length()).matches("[a-f0-9-]{36}\\.png")) {
            remove(url.substring(publicBase.length()));
        }
    }

    private void remove(String key) {
        try {
            client.method(HttpMethod.DELETE).uri("/{bucket}", bucket)
                    .contentType(MediaType.APPLICATION_JSON).body(Map.of("prefixes", List.of(key)))
                    .retrieve().toBodilessEntity();
        } catch (RestClientException e) {
            log.warn("표지 파일 정리 실패 (bucket={}, key={})", bucket, key);
        }
    }
}
