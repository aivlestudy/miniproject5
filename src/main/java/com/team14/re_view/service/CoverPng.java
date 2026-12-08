package com.team14.re_view.service;

import com.team14.re_view.exception.ErrorCode;
import com.team14.re_view.exception.BusinessException;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.MemoryCacheImageInputStream;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Arrays;
import java.util.Base64;

final class CoverPng {
    private static final String PREFIX = "data:image/png;base64,";
    private static final int MAX_BYTES = 6 * 1024 * 1024;
    private static final int MAX_PIXELS = 2048 * 2048; // 실제 표지는 1024×1536, 디코딩 메모리를 최대 약 16MB로 제한
    private static final byte[] PNG_END = {0, 0, 0, 0, 73, 69, 78, 68, (byte) 174, 66, 96, (byte) 130};

    private CoverPng() {}

    // 6.6 표지 입력 검증: 원본 6 MiB와 총 픽셀 수 상한을 검사하고 PNG를 읽어 확인한다.
    static byte[] decode(String dataUrl) {
        if (!dataUrl.startsWith(PREFIX)) throw invalid();
        if (dataUrl.length() - PREFIX.length() > 4 * (MAX_BYTES / 3)) {
            throw new BusinessException(ErrorCode.COVER_TOO_LARGE);
        }
        byte[] data;
        try {
            // 6.6 PNG 복원: Data URL의 접두어를 떼고 Base64를 원래 파일 바이트로 디코딩한다.
            data = Base64.getDecoder().decode(dataUrl.substring(PREFIX.length()));
        } catch (IllegalArgumentException e) {
            throw invalid();
        }
        if (data.length < PNG_END.length ||
                !Arrays.equals(data, data.length - PNG_END.length, data.length, PNG_END, 0, PNG_END.length)) {
            throw invalid();
        }

        // MIME 문자열과 확장자만 맞춘 파일이나 손상된 이미지를 공개 버킷에 저장하지 않는다.
        ImageReader reader = ImageIO.getImageReadersByFormatName("PNG").next();
        try (var input = new MemoryCacheImageInputStream(new ByteArrayInputStream(data))) {
            reader.setInput(input, true, true);
            int width = reader.getWidth(0);
            int height = reader.getHeight(0);
            if (width <= 0 || height <= 0 || (long) width * height > MAX_PIXELS) throw invalid();
            reader.read(0);
        } catch (IOException | IllegalArgumentException e) {
            throw invalid();
        } finally {
            reader.dispose();
        }
        return data;
    }

    private static BusinessException invalid() {
        return new BusinessException(ErrorCode.INVALID_INPUT, "올바른 PNG 표지 이미지를 보내 주세요.");
    }
}
