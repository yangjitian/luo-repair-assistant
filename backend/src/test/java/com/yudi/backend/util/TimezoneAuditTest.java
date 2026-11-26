package com.yudi.backend.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.TimeZone;

/**
 * 验证系统时区规范：
 * 业务服务层代码不得调用不带时区的裸 LocalDate.now() / LocalDateTime.now()，
 * 必须使用 TimeUtils 或显式指定 ZoneId.of("Asia/Shanghai")。
 */
class TimezoneAuditTest {

    @Test
    @DisplayName("TimeUtils 必须严格使用 Asia/Shanghai，不受 JVM 默认时区影响")
    void timeUtils_mustStrictlyUseAsiaShanghaiZone() {
        TimeZone original = TimeZone.getDefault();
        try {
            // 模拟将 JVM 时区切换为 UTC
            TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
            LocalDate shanghaiToday = LocalDate.now(ZoneId.of("Asia/Shanghai"));
            assertEquals(shanghaiToday, TimeUtils.today(), "TimeUtils.today() 必须固定在 Asia/Shanghai 时区");
        } finally {
            TimeZone.setDefault(original);
        }
    }

    @Test
    @DisplayName("生产服务代码不应直接调用不带时区参数的 LocalDate.now() 或 LocalDateTime.now()")
    void audit_noBareNowCallsInServices() throws IOException {
        Path serviceDir = Path.of("src/main/java/com/yudi/backend/service/impl");
        if (!Files.exists(serviceDir)) {
            serviceDir = Path.of("backend/src/main/java/com/yudi/backend/service/impl");
        }
        assertTrue(Files.exists(serviceDir), "Service impl 目录必须存在");

        List<String> violations = new ArrayList<>();
        try (Stream<Path> paths = Files.walk(serviceDir)) {
            paths.filter(p -> p.toString().endsWith(".java")).forEach(path -> {
                try {
                    List<String> lines = Files.readAllLines(path);
                    for (int i = 0; i < lines.size(); i++) {
                        String line = lines.get(i).trim();
                        // 忽略注释
                        if (line.startsWith("//") || line.startsWith("*") || line.startsWith("/*")) {
                            continue;
                        }
                        if (line.contains("LocalDate.now()") || line.contains("LocalDateTime.now()")) {
                            violations.add(path.getFileName() + ":" + (i + 1) + ": " + line);
                        }
                    }
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            });
        }

        assertTrue(violations.isEmpty(),
                "发现服务层代码中直接调用裸 LocalDate.now() / LocalDateTime.now()，必须使用 TimeUtils 或显式指定 Asia/Shanghai 时区：\n"
                        + String.join("\n", violations));
    }
}
