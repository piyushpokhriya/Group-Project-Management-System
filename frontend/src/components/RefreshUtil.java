package components;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.Objects;

// Provides reusable refresh messages and data comparison
public class RefreshUtil {

    private static final DateTimeFormatter TIME_FORMAT =
            DateTimeFormatter.ofPattern("hh:mm:ss a");

    // Prevents unnecessary object creation
    private RefreshUtil() {
    }

    // Compares previous and refreshed records
    public static String getRefreshMessage(
            Map<Integer, String> oldData,
            Map<Integer, String> newData) {

        int added = 0;
        int updated = 0;
        int removed = 0;

        for (Integer id : newData.keySet()) {

            if (!oldData.containsKey(id)) {

                added++;

            } else if (!Objects.equals(
                    oldData.get(id), newData.get(id))) {

                updated++;
            }
        }

        for (Integer id : oldData.keySet()) {

            if (!newData.containsKey(id)) {

                removed++;
            }
        }

        String message;

        if (added == 0 && updated == 0 && removed == 0) {

            message = "No changes found.";

        } else {

            message = added + " added, "
                    + updated + " updated, "
                    + removed + " removed.";
        }

        return "Refreshed successfully. "
                + message
                + " | " + getRefreshTime();
    }

    // Returns the current refresh time
    public static String getRefreshTime() {

        return LocalTime.now().format(TIME_FORMAT);
    }

    // Returns a common refresh failure message
    public static String getErrorMessage() {

        return "Refresh failed. Unable to load data.";
    }
}