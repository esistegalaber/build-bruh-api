package com.egalaber.buildbruh.core.repository;

import com.egalaber.buildbruh.core.domain.Setting;
import org.springframework.data.repository.CrudRepository;

public interface SettingRepository extends CrudRepository<Setting, String> {
}
