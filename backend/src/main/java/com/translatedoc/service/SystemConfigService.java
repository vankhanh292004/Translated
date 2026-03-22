package com.translatedoc.service;

import com.translatedoc.entity.SystemConfig;
import com.translatedoc.repository.SystemConfigRepository;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class SystemConfigService {

    private static final Logger log = LoggerFactory.getLogger(SystemConfigService.class);

    private final SystemConfigRepository configRepository;

    public SystemConfigService(SystemConfigRepository configRepository) {
        this.configRepository = configRepository;
    }

    @PostConstruct
    public void initDefaults() {
        createIfNotExists("max_files_per_day_user", "10", "Số file tối đa mỗi người dùng đăng nhập được dịch mỗi ngày");
        createIfNotExists("max_files_per_day_guest", "3", "Số file tối đa cho khách (không đăng nhập) mỗi ngày");
        createIfNotExists("file_expiry_hours", "48", "Thời gian (giờ) trước khi file được tự động xóa");
        createIfNotExists("max_file_size_mb", "20", "Kích thước file tối đa (MB)");
    }

    private void createIfNotExists(String key, String value, String description) {
        if (configRepository.findByConfigKey(key).isEmpty()) {
            configRepository.save(new SystemConfig(key, value, description));
            log.info("Created default config: {} = {}", key, value);
        }
    }

    public int getInt(String key, int defaultValue) {
        return configRepository.findByConfigKey(key)
                .map(c -> {
                    try { return Integer.parseInt(c.getConfigValue()); }
                    catch (NumberFormatException e) { return defaultValue; }
                })
                .orElse(defaultValue);
    }

    public String get(String key, String defaultValue) {
        return configRepository.findByConfigKey(key)
                .map(SystemConfig::getConfigValue)
                .orElse(defaultValue);
    }

    public void set(String key, String value) {
        SystemConfig config = configRepository.findByConfigKey(key)
                .orElse(new SystemConfig(key, value, null));
        config.setConfigValue(value);
        configRepository.save(config);
    }
}
