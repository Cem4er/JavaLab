
package StorageUtil;

import StorageUtil.Migration.MigrationV1ToV2;
import StorageUtil.Migration.MigrationV2ToV3;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MigrationV1ToV3Test {

    @Test
    void migratesVersionOneRecordThroughBothSteps() {
        Map<String, Object> record = new HashMap<>();
        record.put("id", 1);
        record.put("room", 101);

        MigrationV1ToV2.migrate(record);
        MigrationV2ToV3.migrate(record);

        assertEquals("Не указана", record.get("purpose"));
        assertEquals(1, record.get("participantsCount"));
        assertEquals(3, record.get("schema_version"));
    }
}
