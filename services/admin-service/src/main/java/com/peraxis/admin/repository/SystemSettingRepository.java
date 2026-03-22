package com.peraxis.admin.repository;

import com.peraxis.admin.document.SystemSetting;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SystemSettingRepository extends MongoRepository<SystemSetting, String> {
    Optional<SystemSetting> findBySettingKey(String key);
    List<SystemSetting> findByCategory(String category);
    List<SystemSetting> findByIsPublicTrue();
}
