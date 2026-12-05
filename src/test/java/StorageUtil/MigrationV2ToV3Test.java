
package StorageUtil;

import StorageUtil.Migration.MigrationV2ToV3;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MigrationV2ToV3Test {

    @Test
    void addsDefaultParticipantsCountAndUpdatesSchemaVersion() {
        Map<String, Object> record = new HashMap<>();
        record.put("id", 1);

        Map<String, Object> migrated = MigrationV2ToV3.migrate(record);

        assertEquals(1, migrated.get("participantsCount"));
        assertEquals(3, migrated.get("schema_version"));
    }

    @Test
    void preservesExistingPositiveParticipantsCount() {
        Map<String, Object> record = new HashMap<>();
        record.put("participantsCount", 12);

        MigrationV2ToV3.migrate(record);

        assertEquals(12, record.get("participantsCount"));
    }

    @Test
    void replacesInvalidParticipantsCountWithDefault() {
        Map<String, Object> record = new HashMap<>();
        record.put("participantsCount", -5);

        MigrationV2ToV3.migrate(record);

        assertEquals(1, record.get("participantsCount"));
    }

    @Test
    void rejectsNullRecord() {
        assertThrows(
                IllegalArgumentException.class,
                () -> MigrationV2ToV3.migrate(null)
        );
    }
}
