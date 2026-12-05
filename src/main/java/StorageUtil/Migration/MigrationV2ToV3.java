
package StorageUtil.Migration;

import java.util.Map;

public final class MigrationV2ToV3 {
    public static final int TARGET_VERSION = 3;
    public static final int DEFAULT_PARTICIPANTS_COUNT = 1;

    private MigrationV2ToV3() {
    }

    public static Map<String, Object> migrate(Map<String, Object> record) {
        if (record == null) {
            throw new IllegalArgumentException("Запись для миграции не может быть null");
        }

        Object value = record.get("participantsCount");

        if (!(value instanceof Number number) || number.intValue() <= 0) {
            record.put("participantsCount", DEFAULT_PARTICIPANTS_COUNT);
        } else {
            record.put("participantsCount", number.intValue());
        }

        record.put("schema_version", TARGET_VERSION);

        return record;
    }
}
