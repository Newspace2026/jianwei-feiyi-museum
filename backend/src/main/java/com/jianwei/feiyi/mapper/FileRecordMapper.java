package com.jianwei.feiyi.mapper;

import com.jianwei.feiyi.entity.FileRecord;

public interface FileRecordMapper {
    int insert(FileRecord record);

    FileRecord findByStoredName(String storedName);
}
